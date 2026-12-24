import { describe, expect, it } from "vitest";
import { alertText, localDay, msToMidnight, okText, shouldAlert, type Person } from "../src/rules";

const maria: Person = {
  name: "Maria", ownerUid: "filho", elderUid: "maria", ownerPhone: "", timezone: "America/Sao_Paulo",
  deadlineMin: 600, pairedAt: new Date("2026-01-01T12:00:00Z"), contacts: [],
};
/** Hora de São Paulo (UTC-3) em 10/03/2026. */
const sp = (h: string) => new Date(`2026-03-10T${h}:00-03:00`);

describe("localDay", () => {
  it("usa o dia do fuso da pessoa, não o do servidor", () => {
    expect(localDay(new Date("2026-03-11T01:30:00Z"), "America/Sao_Paulo")).toEqual({ day: "2026-03-10", minute: 1350 });
  });
  it("meia-noite é o minuto 0", () => {
    expect(localDay(sp("00:00"), "America/Sao_Paulo")).toEqual({ day: "2026-03-10", minute: 0 });
  });
});

describe("shouldAlert", () => {
  it("só avisa uma hora depois do limite", () => {
    expect(shouldAlert(maria, undefined, sp("10:59"))).toBe(false);
    expect(shouldAlert(maria, undefined, sp("11:00"))).toBe(true);
  });
  it("não avisa se já tocou", () => {
    expect(shouldAlert(maria, { checkedInAt: sp("08:00") }, sp("11:00"))).toBe(false);
  });
  it("não avisa duas vezes no dia", () => {
    expect(shouldAlert(maria, { alertedAt: sp("11:00") }, sp("11:05"))).toBe(false);
  });
  it("respeita a pausa até o último dia, inclusive", () => {
    expect(shouldAlert({ ...maria, pausedUntil: "2026-03-10" }, undefined, sp("11:00"))).toBe(false);
    expect(shouldAlert({ ...maria, pausedUntil: "2026-03-09" }, undefined, sp("11:00"))).toBe(true);
  });
  it("não avisa sem celular pareado", () => {
    expect(shouldAlert({ ...maria, elderUid: undefined }, undefined, sp("11:00"))).toBe(false);
  });
  it("não avisa no dia do pareamento feito depois do primeiro lembrete", () => {
    expect(shouldAlert({ ...maria, pairedAt: sp("09:01") }, undefined, sp("11:00"))).toBe(false);
    expect(shouldAlert({ ...maria, pairedAt: sp("08:59") }, undefined, sp("11:00"))).toBe(true);
  });
  it("usa o fuso de cada pessoa", () => {
    expect(shouldAlert({ ...maria, timezone: "America/Manaus" }, undefined, sp("11:00"))).toBe(false);
    expect(shouldAlert({ ...maria, timezone: "America/Manaus" }, undefined, sp("12:00"))).toBe(true);
  });
  it("dá uma hora depois de o filho mudar o horário ou encerrar a pausa", () => {
    const p = { ...maria, scheduleChangedAt: sp("14:00") };
    expect(shouldAlert(p, undefined, sp("14:59"))).toBe(false);
    expect(shouldAlert(p, undefined, sp("15:00"))).toBe(true);
  });
});

describe("msToMidnight", () => {
  it("conta até o fim do dia no fuso da pessoa", () => {
    expect(msToMidnight(sp("23:00"), "America/Sao_Paulo")).toBe(3_600_000);
  });
});

describe("textos", () => {
  it("são exatos", () => {
    expect(alertText("Maria")).toBe("Maria ainda não tocou no Tô bem hoje. Ligue para Maria.");
    expect(okText("Maria")).toBe("Maria está bem.");
  });
});
