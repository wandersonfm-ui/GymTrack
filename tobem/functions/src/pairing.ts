import { randomInt } from "node:crypto";
import { type DocumentReference, type DocumentSnapshot, FieldValue, type Firestore, type Transaction } from "firebase-admin/firestore";
import { HttpsError } from "firebase-functions/v2/https";

const HOUR = 3_600_000;
const CODE_TTL = 24 * HOUR;
/** Erros por hora. O limite por rede é maior porque operadoras dividem o mesmo IP entre clientes. */
const MAX_PER_DEVICE = 5;
const MAX_PER_IP = 30;

const invalid = () => new HttpsError("not-found", "Código inválido. Peça um novo.");
const blocked = () => new HttpsError("resource-exhausted", "Muitas tentativas. Tente de novo em 1 hora.");

export async function createCode(db: Firestore, { personId, uid }: { personId: string; uid: string }, now: Date) {
  if (!/^[\w-]{1,64}$/.test(personId)) throw new HttpsError("invalid-argument", "Cadastro inválido.");
  return db.runTransaction(async (tx) => {
    const person = await tx.get(db.doc(`people/${personId}`));
    if (person.get("ownerUid") !== uid) throw new HttpsError("permission-denied", "Você não pode conectar esta pessoa.");
    const old = await tx.get(db.collection("codes").where("personId", "==", personId));
    let ref: DocumentReference, snap: DocumentSnapshot;
    do {
      ref = db.doc(`codes/${String(randomInt(1_000_000)).padStart(6, "0")}`);
      snap = await tx.get(ref);
    } while (snap.exists && snap.get("expiresAt").toMillis() > now.getTime());
    old.docs.forEach((d) => tx.delete(d.ref));
    tx.set(ref, { personId, expiresAt: new Date(now.getTime() + CODE_TTL) });
    return { code: ref.id };
  });
}

/** Lê os erros recentes de um aparelho ou rede e devolve como registrar mais um. */
async function attempts(tx: Transaction, ref: DocumentReference, max: number, now: Date) {
  const snap = await tx.get(ref);
  const active = snap.exists && now.getTime() - snap.get("windowStart").toMillis() < HOUR;
  const count: number = active ? snap.get("count") : 0;
  return {
    full: count >= max,
    addError: () => tx.set(ref, active ? { count: count + 1 } : { count: 1, windowStart: now }, { merge: true }),
  };
}

export async function redeemCode(db: Firestore, { code, uid, ip }: { code: string; uid: string; ip: string }, now: Date) {
  const result = await db.runTransaction(async (tx) => {
    const device = await attempts(tx, db.doc(`attempts/${uid}`), MAX_PER_DEVICE, now);
    const network = await attempts(tx, db.doc(`attempts/ip-${encodeURIComponent(ip)}`), MAX_PER_IP, now);
    if (device.full || network.full) return "blocked" as const;

    const codeRef = db.doc(`codes/${/^\d{6}$/.test(code) ? code : "invalido"}`);
    const snap = await tx.get(codeRef);
    const personRef = snap.exists ? db.doc(`people/${snap.get("personId")}`) : undefined;
    const ok = personRef && snap.get("expiresAt").toMillis() > now.getTime() && (await tx.get(personRef)).exists;
    if (!ok) {
      device.addError();
      network.addError();
      // Devolve em vez de lançar: um erro aqui desfaria a contagem.
      return "invalid" as const;
    }
    const previous = await tx.get(db.collection("people").where("elderUid", "==", uid));
    for (const p of previous.docs) {
      if (p.id !== personRef.id) tx.update(p.ref, { elderUid: FieldValue.delete(), pairedAt: FieldValue.delete() });
    }
    tx.update(personRef, { elderUid: uid, pairedAt: now });
    tx.delete(codeRef);
    return { personId: personRef.id };
  });
  if (result === "blocked") throw blocked();
  if (result === "invalid") throw invalid();
  return result;
}
