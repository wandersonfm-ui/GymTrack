import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { defineSecret } from "firebase-functions/params";
import { setGlobalOptions } from "firebase-functions/v2";
import { onDocumentWritten } from "firebase-functions/v2/firestore";
import { type CallableRequest, HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { alertMissed, type Channels, needsReminderSync, sendOkIfNeeded, tapOrAlertChanged } from "./alerts.js";
import { whatsappSender } from "./notify.js";
import * as pairing from "./pairing.js";
import { msToMidnight } from "./rules.js";

initializeApp();
const db = getFirestore();
setGlobalOptions({ region: "southamerica-east1", maxInstances: 5 });

// Vem de functions/.env. Sem ele a chave nem é declarada: se fosse, a publicação a exigiria.
const phoneId = process.env.WHATSAPP_PHONE_ID ?? "";
const token = phoneId ? defineSecret("WHATSAPP_TOKEN") : undefined;
const secrets = token ? [token] : [];

async function push(uid: string, message: { text?: string; ttl?: number; data?: Record<string, string> }) {
  const target = (await db.doc(`tokens/${uid}`).get()).get("token");
  if (!target) throw new Error(`Sem celular registrado para ${uid}`);
  await getMessaging().send({
    token: target,
    data: message.data,
    notification: message.text ? { title: "Tô bem", body: message.text } : undefined,
    android: {
      priority: "high",
      ttl: message.ttl,
      // Mostra a hora em que foi enviada, caso o celular só receba depois.
      notification: message.text ? { channelId: "avisos", sound: "default", eventTimestamp: new Date() } : undefined,
    },
  });
}

const channels = (): Channels => ({
  // "Está bem" vale só para hoje: não pode chegar amanhã como se fosse notícia nova.
  push: (kind, p) => (uid, text) => push(uid, { text, ttl: kind === "ok" ? msToMidnight(new Date(), p.timezone) : undefined }),
  whatsapp: token
    ? (kind, name) => whatsappSender({ phoneId, token: token.value() }, kind, name)
    : undefined,
});

function uidOf(req: CallableRequest): string {
  if (!req.auth) throw new HttpsError("unauthenticated", "Entre no aplicativo de novo.");
  return req.auth.uid;
}

export const createCode = onCall((req) =>
  pairing.createCode(db, { personId: String(req.data?.personId ?? ""), uid: uidOf(req) }, new Date()));

export const redeemCode = onCall((req) =>
  pairing.redeemCode(db, { code: String(req.data?.code ?? ""), uid: uidOf(req), ip: req.rawRequest.ip ?? "?" }, new Date()));

export const checkMissed = onSchedule({ schedule: "every 5 minutes", secrets, timeoutSeconds: 120 }, () =>
  alertMissed(db, new Date(), channels()));

export const onDayWritten = onDocumentWritten(
  { document: "people/{id}/days/{day}", secrets, retry: true },
  async (e) => {
    if (!tapOrAlertChanged(e.data?.before.data(), e.data?.after.data())) return;
    await sendOkIfNeeded(db, e.params.id, e.params.day, new Date(), channels());
  });

/** Quando o filho muda horário, fuso, pausa ou nome, o celular do idoso refaz os lembretes. */
export const onPersonWritten = onDocumentWritten("people/{id}", async (e) => {
  const before = e.data?.before.data(), after = e.data?.after.data();
  if (!after || !needsReminderSync(before, after)) return;
  await push(after.elderUid, { data: { type: "sync" } }).catch((err) => console.warn("Sem sincronizar lembretes:", err));
});
