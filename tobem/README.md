# Tô bem

A pessoa idosa toca um botão por dia. Se não tocar, a família é avisada. Primeira versão, para teste com famílias conhecidas.

- **Desenho e motivos:** [`docs/superpowers/specs/2026-12-24-to-bem-design.md`](../docs/superpowers/specs/2026-12-24-to-bem-design.md)
- **Colocar no ar:** [`CONFIGURAR.md`](CONFIGURAR.md)

## Como funciona

| Hora (limite às 10h) | O que acontece |
|---|---|
| 9h | Lembrete no celular da pessoa |
| 10h | Segundo lembrete |
| 11h | O servidor avisa o filho por notificação e os contatos por WhatsApp |
| Tocou depois disso | A família recebe "Maria está bem." |

- Quem confere é o servidor, a cada 5 minutos. O celular da pessoa pode estar desligado.
- Toque sem internet fica guardado e sai quando a conexão voltar, mesmo com o app fechado.
- Depois de mudar o horário ou encerrar uma pausa, há uma hora de folga antes de qualquer aviso.
- Sem `app/google-services.json`, o app abre em **demonstração**: tudo funciona na tela, nada é enviado.

## Pastas

- `app/`: app Android (Kotlin e Compose), um só para os dois lados.
- `functions/`: servidor (TypeScript, Cloud Functions). `rules.ts` tem as regras de horário.
- `firestore.rules`: quem pode ler e gravar cada dado.

## Testes

```
./gradlew testDebugUnitTest        # app (JDK 21 e Android SDK 35)
./gradlew recordRoborazziDebug     # imagens das telas em app/build/telas
npm --prefix functions install
npm --prefix functions test        # servidor, com o emulador do Firestore (JDK 25)
./gradlew assembleDebug            # APK em app/build/outputs/apk/debug
```

## Limites conhecidos

- Só Android, só fusos do Brasil, e o filho recebe a notificação em um celular por conta.
- O toque usa a data do celular. Com o relógio errado, ele pode cair em outro dia.
- Não há botão para excluir um cadastro ou uma conta. É preciso criar antes de publicar na loja.
- Qualquer conta Google pode cadastrar pessoas. Antes de abrir ao público, limite isso e ative o App Check, porque cada mensagem de WhatsApp é paga.
- O lembrete usa alarme exato. Para publicar na Play Store, a permissão `USE_EXACT_ALARM` precisa ser justificada ou trocada.
- O app não substitui o SAMU (192).
