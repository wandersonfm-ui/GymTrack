/** Regras de horário e textos. Funções puras: sem rede e sem relógio próprio. */

export const REMINDER_MIN = 60;
export const GRACE_MIN = 60;

export interface Contact {
  name: string;
  phone: string;
  consent: boolean;
}

export interface Person {
  name: string;
  ownerUid: string;
  elderUid?: string;
  ownerPhone: string;
  timezone: string;
  /** Horário limite, em minutos desde a meia-noite. */
  deadlineMin: number;
  /** Último dia da pausa (yyyy-MM-dd), inclusive. */
  pausedUntil?: string;
  pairedAt?: Date;
  /** Última mudança de horário ou de pausa feita pelo filho. */
  scheduleChangedAt?: Date;
  contacts: Contact[];
}

export interface Day {
  checkedInAt?: Date;
  alertedAt?: Date;
  okSentAt?: Date;
}

export function localDay(now: Date, tz: string): { day: string; minute: number } {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: tz, hourCycle: "h23",
    year: "numeric", month: "2-digit", day: "2-digit", hour: "2-digit", minute: "2-digit",
  }).formatToParts(now);
  const get = (type: string) => parts.find((p) => p.type === type)!.value;
  return {
    day: `${get("year")}-${get("month")}-${get("day")}`,
    minute: Number(get("hour")) * 60 + Number(get("minute")),
  };
}

export const msToMidnight = (now: Date, tz: string) => (24 * 60 - localDay(now, tz).minute) * 60_000;

export function shouldAlert(p: Person, d: Day | undefined, now: Date): boolean {
  if (!p.elderUid || d?.checkedInAt || d?.alertedAt) return false;
  const today = localDay(now, p.timezone);
  if (p.pausedUntil && p.pausedUntil >= today.day) return false;
  if (today.minute < p.deadlineMin + GRACE_MIN) return false;
  if (p.pairedAt) {
    const paired = localDay(p.pairedAt, p.timezone);
    if (paired.day === today.day && paired.minute > p.deadlineMin - REMINDER_MIN) return false;
  }
  // Encerrar a pausa ou adiantar o horário à tarde não pode disparar um aviso na mesma hora.
  if (p.scheduleChangedAt && now.getTime() - p.scheduleChangedAt.getTime() < GRACE_MIN * 60_000) return false;
  return true;
}

export const alertText = (name: string) => `${name} ainda não tocou no Tô bem hoje. Ligue para ${name}.`;
export const okText = (name: string) => `${name} está bem.`;
