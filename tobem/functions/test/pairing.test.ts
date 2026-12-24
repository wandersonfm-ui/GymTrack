import { afterAll, beforeEach, describe, expect, it } from "vitest";
import { createCode, redeemCode } from "../src/pairing";
import { clearDb, closeApp, db, maria, sp } from "./helpers";

const { elderUid: _e, pairedAt: _p, ...unpaired } = maria;
const now = sp("08:00");
const hours = (h: number) => new Date(now.getTime() + h * 3_600_000);
const INVALID = "Código inválido. Peça um novo.";
const redeem = (code: string, uid = "maria", at = now, ip = "1.1.1.1") => redeemCode(db, { code, uid, ip }, at);

beforeEach(async () => { await clearDb(); await db.doc("people/p1").set(unpaired); });
afterAll(closeApp);

describe("pareamento", () => {
  it("cria código de 6 dígitos e conecta o celular", async () => {
    const { code } = await createCode(db, { personId: "p1", uid: "filho" }, now);
    expect(code).toMatch(/^\d{6}$/);
    expect(await redeem(code)).toEqual({ personId: "p1" });
    const p = await db.doc("people/p1").get();
    expect(p.get("elderUid")).toBe("maria");
    expect(p.get("pairedAt").toDate()).toEqual(now);
  });
  it("só o dono cria código", async () => {
    await expect(createCode(db, { personId: "p1", uid: "outro" }, now)).rejects.toThrow();
    await expect(createCode(db, { personId: "nada", uid: "filho" }, now)).rejects.toThrow();
  });
  it("recusa código usado, vencido, substituído ou inexistente", async () => {
    const a = await createCode(db, { personId: "p1", uid: "filho" }, now);
    const b = await createCode(db, { personId: "p1", uid: "filho" }, now);
    await expect(redeem(a.code)).rejects.toThrow(INVALID);
    await expect(redeem(b.code, "maria", hours(24.1))).rejects.toThrow(INVALID);
    await redeem(b.code, "maria", hours(23));
    await expect(redeem(b.code, "x", hours(23))).rejects.toThrow(INVALID);
    await expect(redeem("../x", "y")).rejects.toThrow(INVALID);
  });
  it("bloqueia por uma hora depois de 5 erros, mesmo com o código certo", async () => {
    const { code } = await createCode(db, { personId: "p1", uid: "filho" }, now);
    const wrong = code === "000000" ? "000001" : "000000";
    for (let i = 0; i < 5; i++) await expect(redeem(wrong)).rejects.toThrow(INVALID);
    await expect(redeem(code)).rejects.toThrow("Muitas tentativas. Tente de novo em 1 hora.");
    expect(await redeem(code, "maria", hours(1.1))).toEqual({ personId: "p1" });
  });
  it("novo pareamento troca o celular", async () => {
    await redeem((await createCode(db, { personId: "p1", uid: "filho" }, now)).code, "velho");
    await redeem((await createCode(db, { personId: "p1", uid: "filho" }, now)).code, "novo");
    expect((await db.doc("people/p1").get()).get("elderUid")).toBe("novo");
  });
  it("um celular representa uma pessoa só", async () => {
    await db.doc("people/p2").set({ ...unpaired, name: "José" });
    await redeem((await createCode(db, { personId: "p1", uid: "filho" }, now)).code);
    await redeem((await createCode(db, { personId: "p2", uid: "filho" }, now)).code);
    expect((await db.doc("people/p1").get()).get("elderUid")).toBeUndefined();
    expect((await db.doc("people/p2").get()).get("elderUid")).toBe("maria");
  });
});
