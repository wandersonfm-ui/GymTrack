import type { Person } from "./rules.js";

export type Sender = (to: string, text: string) => Promise<void>;
export type Kind = "alert" | "ok";

/** Avisa o filho por notificação e os contatos por WhatsApp. Uma falha não impede os demais. */
export async function notifyAll(p: Person, text: string, push: Sender, whatsapp?: Sender) {
  const jobs = [push(p.ownerUid, text)];
  if (whatsapp) for (const c of p.contacts) if (c.consent) jobs.push(whatsapp(c.phone, text));
  const results = await Promise.allSettled(jobs);
  for (const r of results) if (r.status === "rejected") console.error("Falha ao enviar aviso:", r.reason);
  const failed = results.filter((r) => r.status === "rejected").length;
  return { sent: results.length - failed, failed };
}

/** Modelos aprovados na Meta. Os textos estão em CONFIGURAR.md. */
const TEMPLATES: Record<Kind, { name: string; params: (name: string) => string[] }> = {
  alert: { name: "aviso_sem_toque", params: (n) => [n, n] },
  ok: { name: "esta_bem", params: (n) => [n] },
};

export function whatsappSender(
  config: { phoneId: string; token: string }, kind: Kind, personName: string, http: typeof fetch = fetch,
): Sender {
  return async (to) => {
    const { name, params } = TEMPLATES[kind];
    const res = await http(`https://graph.facebook.com/v23.0/${config.phoneId}/messages`, {
      method: "POST",
      headers: { Authorization: `Bearer ${config.token}`, "Content-Type": "application/json" },
      signal: AbortSignal.timeout(20_000),
      body: JSON.stringify({
        messaging_product: "whatsapp",
        to: to.replace("+", ""),
        type: "template",
        template: {
          name,
          language: { code: "pt_BR" },
          components: [{ type: "body", parameters: params(personName).map((text) => ({ type: "text", text })) }],
        },
      }),
    });
    if (!res.ok) throw new Error(`WhatsApp respondeu ${res.status}`);
  };
}
