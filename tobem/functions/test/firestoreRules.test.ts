import { readFileSync } from "node:fs";
import { assertFails, assertSucceeds, initializeTestEnvironment, type RulesTestEnvironment } from "@firebase/rules-unit-testing";
import { deleteField, doc, getDoc, collection, getDocs, query, where, serverTimestamp, setDoc, updateDoc } from "firebase/firestore";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import { maria, PROJECT, sp } from "./helpers";

let env: RulesTestEnvironment;
const as = (uid: string, provider = "google.com") =>
  env.authenticatedContext(uid, { firebase: { sign_in_provider: provider } } as never).firestore();
const owner = () => as("filho");
const elder = () => as("maria", "anonymous");
const { elderUid: _e, pairedAt: _p, ...fresh } = maria;
const P = "people/p1", D = "people/p1/days/2026-03-10";

beforeAll(async () => {
  env = await initializeTestEnvironment({ projectId: PROJECT, firestore: { rules: readFileSync("../firestore.rules", "utf8") } });
});
beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (c) => { await setDoc(doc(c.firestore(), P), maria); });
});
afterAll(() => env.cleanup());

describe("filho", () => {
  it("cria, lê, lista e edita", async () => {
    await assertSucceeds(setDoc(doc(owner(), "people/p2"), fresh));
    await assertSucceeds(getDoc(doc(owner(), P)));
    await assertSucceeds(getDocs(query(collection(owner(), "people"), where("ownerUid", "==", "filho"))));
    await assertSucceeds(getDocs(collection(owner(), `${P}/days`)));
    await assertSucceeds(updateDoc(doc(owner(), P), { name: "Mãe" }));
    await assertSucceeds(updateDoc(doc(owner(), P), { deadlineMin: 660, scheduleChangedAt: serverTimestamp() }));
    await assertSucceeds(updateDoc(doc(owner(), P), { pausedUntil: "2026-03-20", scheduleChangedAt: serverTimestamp() }));
    await assertSucceeds(updateDoc(doc(owner(), P), { pausedUntil: deleteField(), scheduleChangedAt: serverTimestamp() }));
  });
  it("não mexe no pareamento, no dono nem nos dias", async () => {
    await assertFails(updateDoc(doc(owner(), P), { elderUid: "x" }));
    await assertFails(updateDoc(doc(owner(), P), { pairedAt: sp("10:00") }));
    await assertFails(updateDoc(doc(owner(), P), { ownerUid: "x" }));
    await assertFails(setDoc(doc(owner(), "people/p3"), maria));
    await assertFails(setDoc(doc(owner(), "people/p3"), { ...fresh, ownerUid: "x" }));
    await assertFails(setDoc(doc(owner(), D), { checkedInAt: sp("08:00") }));
  });
  it("mudar horário ou pausa exige registrar a hora da mudança", async () => {
    await assertFails(updateDoc(doc(owner(), P), { deadlineMin: 660 }));
    await assertFails(updateDoc(doc(owner(), P), { pausedUntil: "2026-03-20" }));
  });
  it("recusa dados fora do limite", async () => {
    const bad = (x: object) => assertFails(setDoc(doc(owner(), "people/p4"), { ...fresh, ...x }));
    await bad({ deadlineMin: 1321 });
    await bad({ deadlineMin: 359 });
    await bad({ name: "" });
    await bad({ ownerName: "" });
    await bad({ timezone: "GMT-03:00" });
    await bad({ ownerPhone: "123" });
    await bad({ contacts: [1, 2, 3, 4].map((i) => ({ name: "A", phone: `+551199999000${i}`, consent: true })) });
    await bad({ contacts: [{ name: "A", phone: "999", consent: true }] });
    await bad({ extra: 1 });
  });
  it("conta anônima não cadastra pessoas", () =>
    assertFails(setDoc(doc(as("filho", "anonymous"), "people/p5"), fresh)));
});

describe("idoso", () => {
  it("lê o cadastro e registra o toque uma vez", async () => {
    await assertSucceeds(getDocs(query(collection(elder(), "people"), where("elderUid", "==", "maria"))));
    await assertSucceeds(getDoc(doc(elder(), D)));
    await assertSucceeds(setDoc(doc(elder(), D), { checkedInAt: sp("08:00") }, { merge: true }));
    await assertFails(setDoc(doc(elder(), D), { checkedInAt: sp("09:00") }, { merge: true }));
  });
  it("registra o toque depois do aviso", async () => {
    await env.withSecurityRulesDisabled(async (c) => { await setDoc(doc(c.firestore(), D), { alertedAt: sp("11:00") }); });
    await assertSucceeds(setDoc(doc(elder(), D), { checkedInAt: sp("11:30") }, { merge: true }));
  });
  it("não grava mais nada", async () => {
    await assertFails(setDoc(doc(elder(), D), { checkedInAt: sp("08:00"), alertedAt: sp("08:00") }));
    await assertFails(setDoc(doc(elder(), D), { checkedInAt: "ontem" }));
    await assertFails(setDoc(doc(elder(), `${P}/days/qualquer`), { checkedInAt: sp("08:00") }));
    await assertFails(updateDoc(doc(elder(), P), { name: "X" }));
  });
});

describe("outros", () => {
  it("estranho não lê nada", async () => {
    await assertFails(getDoc(doc(as("estranho"), P)));
    await assertFails(getDoc(doc(as("estranho"), D)));
    await assertFails(getDocs(collection(as("estranho"), "people")));
    await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), P)));
  });
  it("códigos e tentativas são só do servidor", async () => {
    for (const c of ["codes/123456", "attempts/filho"]) {
      await assertFails(getDoc(doc(owner(), c)));
      await assertFails(setDoc(doc(owner(), c), { count: 0 }));
    }
  });
  it("cada conta grava só o próprio endereço de notificação", async () => {
    await assertSucceeds(setDoc(doc(owner(), "tokens/filho"), { token: "abc" }));
    await assertFails(setDoc(doc(owner(), "tokens/maria"), { token: "abc" }));
    await assertFails(getDoc(doc(owner(), "tokens/maria")));
  });
});
