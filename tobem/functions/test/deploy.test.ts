import { execFileSync } from "node:child_process";
import { expect, it } from "vitest";

/** Parâmetros que o "firebase deploy" vai pedir. Usa o código compilado, como na publicação. */
function params(env: Record<string, string>): string[] {
  const code = `import("./lib/index.js").then(() => import("firebase-functions/params"))
    .then((m) => console.log(JSON.stringify((m.declaredParams ?? m.default.declaredParams).map((p) => p.name))))`;
  const out = execFileSync("node", ["-e", code], {
    env: { PATH: process.env.PATH, GCLOUD_PROJECT: "demo", FIREBASE_CONFIG: "{}", ...env }, encoding: "utf8" });
  return JSON.parse(out.trim().split("\n").at(-1)!);
}

it("sem WhatsApp, a publicação não pede nada", () => expect(params({})).toEqual([]));
it("com WhatsApp, pede só a chave", () => expect(params({ WHATSAPP_PHONE_ID: "123" })).toEqual(["WHATSAPP_TOKEN"]));
