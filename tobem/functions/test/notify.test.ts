import { afterAll, beforeEach, describe, expect, it } from "vitest";
import { alertMissed, needsReminderSync, sendOkIfNeeded, tapOrAlertChanged, type Channels } from "../src/alerts";
import { notifyAll, whatsappSender, type Sender } from "../src/notify";
import { clearDb, closeApp, db, maria, sp } from "./helpers";

function recorder(fail: string[] = []) {
  const sent: string[] = [];
  const sender = (channel: string): Sender => async (to, text) => {
    if (fail.includes(to)) throw new Error("falhou");
    sent.push(`${channel}:${to}:${text}`);
  };
  const channels: Channels = { push: () => sender("push"), whatsapp: (kind) => sender(`wa-${kind}`) };
  return { sent, sender, channels };
}
const day = () => db.doc("people/p1/days/2026-03-10");
const ALERT = "Maria ainda não tocou no Tô bem hoje. Ligue para Maria.";

beforeEach(clearDb);
afterAll(closeApp);

describe("notifyAll", () => {
  it("uma falha não impede os outros avisos", async () => {
    const r = recorder(["+5511999990001"]);
    expect(await notifyAll(maria, "oi", r.sender("push"), r.sender("wa"))).toEqual({ sent: 2, failed: 1 });
    expect(r.sent.sort()).toEqual(["push:filho:oi", "wa:+5511999990002:oi"]);
  });
  it("sem WhatsApp configurado, envia só a notificação", async () => {
    const r = recorder();
    expect(await notifyAll(maria, "oi", r.sender("push"))).toEqual({ sent: 1, failed: 0 });
  });
});

describe("whatsappSender", () => {
  it("envia o modelo aprovado com o nome", async () => {
    let url = "", init: RequestInit = {};
    const fake = (async (u: string, i: RequestInit) => { url = u; init = i; return new Response("{}"); }) as typeof fetch;
    await whatsappSender({ phoneId: "123", token: "segredo" }, "alert", "Maria", fake)("+5511999990001", "");
    expect(url).toContain("/123/messages");
    expect((init.headers as Record<string, string>).Authorization).toBe("Bearer segredo");
    expect(JSON.parse(init.body as string)).toEqual({
      messaging_product: "whatsapp", to: "5511999990001", type: "template",
      template: {
        name: "aviso_sem_toque", language: { code: "pt_BR" },
        components: [{ type: "body", parameters: [{ type: "text", text: "Maria" }, { type: "text", text: "Maria" }] }],
      },
    });
  });
  it("trata resposta de erro como falha", async () => {
    const fake = (async () => new Response("não", { status: 400 })) as unknown as typeof fetch;
    await expect(whatsappSender({ phoneId: "1", token: "t" }, "ok", "Maria", fake)("+55", "")).rejects.toThrow("400");
  });
});

describe("alertMissed", () => {
  it("avisa o filho e só os contatos que aceitaram", async () => {
    await db.doc("people/p1").set(maria);
    const r = recorder();
    await alertMissed(db, sp("11:00"), r.channels);
    expect(r.sent.sort()).toEqual([
      `push:filho:${ALERT}`, `wa-alert:+5511999990001:${ALERT}`, `wa-alert:+5511999990002:${ALERT}`]);
  });
  it("execuções simultâneas e seguidas geram um só aviso", async () => {
    await db.doc("people/p1").set({ ...maria, contacts: [] });
    const r = recorder();
    await Promise.all([alertMissed(db, sp("11:00"), r.channels), alertMissed(db, sp("11:00"), r.channels)]);
    await alertMissed(db, sp("11:05"), r.channels);
    expect(r.sent).toHaveLength(1);
  });
  it("tenta de novo em 5 minutos se nada foi enviado", async () => {
    await db.doc("people/p1").set({ ...maria, contacts: [] });
    await alertMissed(db, sp("11:00"), recorder(["filho"]).channels);
    expect((await day().get()).get("alertedAt")).toBeUndefined();
    const r = recorder();
    await alertMissed(db, sp("11:05"), r.channels);
    expect(r.sent).toHaveLength(1);
  });
  it("um cadastro com defeito não impede o aviso dos outros", async () => {
    await db.doc("people/a").set({ ...maria, timezone: "Lugar/Nenhum" });
    await db.doc("people/p1").set({ ...maria, contacts: [] });
    const r = recorder();
    await alertMissed(db, sp("11:00"), r.channels);
    expect(r.sent).toHaveLength(1);
  });
  it("não avisa quem já tocou", async () => {
    await db.doc("people/p1").set(maria);
    await day().set({ checkedInAt: sp("08:12") });
    const r = recorder();
    await alertMissed(db, sp("11:00"), r.channels);
    expect(r.sent).toEqual([]);
  });
});

describe("sendOkIfNeeded", () => {
  beforeEach(() => db.doc("people/p1").set({ ...maria, contacts: [] }).then(() => {}));
  const run = (r: ReturnType<typeof recorder>, now = sp("12:00")) => sendOkIfNeeded(db, "p1", "2026-03-10", now, r.channels);

  it("toque depois do aviso gera um só 'está bem'", async () => {
    await day().set({ alertedAt: sp("11:00"), checkedInAt: sp("08:00") });
    const r = recorder();
    await run(r);
    await run(r);
    expect(r.sent).toEqual(["push:filho:Maria está bem."]);
  });
  it("sem aviso anterior, não envia nada", async () => {
    await day().set({ checkedInAt: sp("08:00") });
    const r = recorder();
    await run(r);
    expect(r.sent).toEqual([]);
  });
  it("toque de ontem que chega hoje não diz que está tudo bem hoje", async () => {
    await day().set({ alertedAt: sp("11:00"), checkedInAt: sp("08:00") });
    const r = recorder();
    await run(r, sp("07:00", "2026-03-11"));
    expect(r.sent).toEqual([]);
  });
  it("se o envio falhar, dá erro e a repetição envia", async () => {
    await day().set({ alertedAt: sp("11:00"), checkedInAt: sp("11:30") });
    await expect(run(recorder(["filho"]))).rejects.toThrow();
    const r = recorder();
    await run(r);
    expect(r.sent).toHaveLength(1);
  });
});

describe("tapOrAlertChanged", () => {
  const tap = { checkedInAt: 1, alertedAt: 1 };
  it("reage ao toque e ao aviso", () => {
    expect(tapOrAlertChanged(undefined, { checkedInAt: 1 })).toBe(true);
    expect(tapOrAlertChanged({ checkedInAt: 1 }, tap)).toBe(true);
  });
  it("ignora as próprias marcações, para uma falha não virar repetição sem fim", () => {
    expect(tapOrAlertChanged(tap, { ...tap, okClaimedAt: 1 })).toBe(false);
    expect(tapOrAlertChanged({ ...tap, okClaimedAt: 1 }, tap)).toBe(false);
    expect(tapOrAlertChanged(tap, { ...tap, okSentAt: 1 })).toBe(false);
  });
});

describe("needsReminderSync", () => {
  const p = { elderUid: "maria", name: "Maria", deadlineMin: 600, timezone: "America/Manaus" };
  it("mudar horário, fuso, pausa ou celular refaz os lembretes", () => {
    for (const change of [{ deadlineMin: 660 }, { timezone: "America/Sao_Paulo" }, { pausedUntil: "2026-03-20" }, { elderUid: "x" }])
      expect(needsReminderSync(p, { ...p, ...change })).toBe(true);
  });
  it("outras mudanças ou pessoa sem celular não", () => {
    expect(needsReminderSync(p, { ...p, contacts: [] })).toBe(false);
    expect(needsReminderSync(p, { ...p, elderUid: undefined })).toBe(false);
  });
});
