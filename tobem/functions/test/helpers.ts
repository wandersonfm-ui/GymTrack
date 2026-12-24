import { deleteApp, getApps, initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";

/** Um banco por processo de teste, para os arquivos rodarem em paralelo. */
export const PROJECT = `demo-tobem-${process.env.VITEST_POOL_ID ?? 0}`;
export const app = getApps()[0] ?? initializeApp({ projectId: PROJECT });
export const db = getFirestore(app);

export async function clearDb() {
  const host = process.env.FIRESTORE_EMULATOR_HOST;
  if (!host) throw new Error("Rode com: npm test (precisa do emulador)");
  await fetch(`http://${host}/emulator/v1/projects/${PROJECT}/databases/(default)/documents`, { method: "DELETE" });
}
export const closeApp = () => deleteApp(app);

export const maria = {
  name: "Maria", ownerUid: "filho", elderUid: "maria", ownerName: "Ana", ownerPhone: "+5511999990000",
  timezone: "America/Sao_Paulo", deadlineMin: 600, pairedAt: new Date("2026-01-01T12:00:00Z"),
  contacts: [
    { name: "Ana", phone: "+5511999990001", consent: true },
    { name: "Beto", phone: "+5511999990002", consent: true },
    { name: "Caio", phone: "+5511999990003", consent: false },
  ],
};
/** Hora de São Paulo em 10/03/2026. */
export const sp = (h: string, day = "2026-03-10") => new Date(`${day}T${h}:00-03:00`);
