import { type DocumentData, type DocumentReference, FieldValue, type Firestore, Timestamp } from "firebase-admin/firestore";
import { type Kind, notifyAll, type Sender } from "./notify.js";
import { alertText, type Day, localDay, okText, type Person, shouldAlert } from "./rules.js";

export interface Channels {
  push: (kind: Kind, p: Person) => Sender;
  /** Ausente enquanto o WhatsApp não estiver configurado. */
  whatsapp?: (kind: Kind, personName: string) => Sender;
}

/** Reserva do envio. Menor que o intervalo de 5 min, para a próxima rodada poder tentar de novo. */
const CLAIM_MS = 4 * 60_000;

/** Converte os Timestamps do Firestore em Date. */
function withDates<T>(data: DocumentData | undefined): T {
  return Object.fromEntries(
    Object.entries(data ?? {}).map(([k, v]) => [k, v instanceof Timestamp ? v.toDate() : v])) as T;
}

/**
 * Reserva o envio em transação, envia e só então marca como feito. Assim duas execuções não avisam
 * em dobro, e uma queda no meio do caminho não faz o aviso se perder.
 */
async function sendOnce(
  ref: DocumentReference, claim: "alertClaimedAt" | "okClaimedAt", done: "alertedAt" | "okSentAt",
  now: Date, wanted: (d: Day) => boolean, send: () => Promise<{ sent: number }>,
): Promise<"sent" | "skipped" | "busy" | "failed"> {
  const state = await ref.firestore.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (!wanted(withDates<Day>(snap.data()))) return "skipped" as const;
    const claimed: Timestamp | undefined = snap.get(claim);
    if (claimed && now.getTime() - claimed.toMillis() < CLAIM_MS) return "busy" as const;
    tx.set(ref, { [claim]: now }, { merge: true });
    return "claimed" as const;
  });
  if (state !== "claimed") return state;
  const { sent } = await send();
  await ref.set(sent > 0 ? { [done]: now } : { [claim]: FieldValue.delete() }, { merge: true });
  return sent > 0 ? "sent" : "failed";
}

async function alertPerson(ref: DocumentReference, p: Person, now: Date, ch: Channels) {
  // Evita ler o dia de quem ainda está no prazo.
  if (!shouldAlert(p, undefined, now)) return;
  const day = ref.collection("days").doc(localDay(now, p.timezone).day);
  await sendOnce(day, "alertClaimedAt", "alertedAt", now, (d) => shouldAlert(p, d, now),
    () => notifyAll(p, alertText(p.name), ch.push("alert", p), ch.whatsapp?.("alert", p.name)));
}

/** Roda a cada 5 minutos: avisa a família de quem passou do prazo. */
export async function alertMissed(db: Firestore, now: Date, ch: Channels) {
  const people = await db.collection("people").where("elderUid", "!=", null).get();
  const results = await Promise.allSettled(
    people.docs.map(async (s) => alertPerson(s.ref, withDates<Person>(s.data()), now, ch)));
  results.forEach((r, i) => {
    if (r.status === "rejected") console.error(`Falha ao conferir ${people.docs[i].id}:`, r.reason);
  });
}

/** Depois de um aviso, conta à família que a pessoa tocou. Lança erro se for preciso repetir. */
export async function sendOkIfNeeded(db: Firestore, personId: string, day: string, now: Date, ch: Channels) {
  const ref = db.doc(`people/${personId}`);
  const snap = await ref.get();
  if (!snap.exists) return;
  const p = withDates<Person>(snap.data());
  // Um toque antigo que só chegou hoje não diz nada sobre hoje.
  if (localDay(now, p.timezone).day !== day) return;
  const result = await sendOnce(ref.collection("days").doc(day), "okClaimedAt", "okSentAt", now,
    (d) => !!d.checkedInAt && !!d.alertedAt && !d.okSentAt,
    () => notifyAll(p, okText(p.name), ch.push("ok", p), ch.whatsapp?.("ok", p.name)));
  if (result === "failed" || result === "busy") throw new Error(`"Está bem" pendente (${result})`);
}

/**
 * O gatilho também dispara com as marcações que nós mesmos gravamos (okClaimedAt...). Sem este
 * filtro, cada falha de envio criaria novos eventos e se repetiria até a meia-noite.
 */
export const tapOrAlertChanged = (before: DocumentData | undefined, after: DocumentData | undefined) =>
  ["checkedInAt", "alertedAt"].some((k) => !!before?.[k] !== !!after?.[k]);

/** O que muda os lembretes agendados no celular do idoso. */
export const needsReminderSync = (before: DocumentData | undefined, after: DocumentData | undefined) =>
  !!after?.elderUid &&
  ["name", "deadlineMin", "timezone", "pausedUntil", "elderUid"].some((k) => before?.[k] !== after[k]);
