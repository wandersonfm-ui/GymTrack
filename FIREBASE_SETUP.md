# Configurar a nuvem (login com Google + Firestore)

Isto é feito **uma vez**, com a sua conta Google, no console do Firebase (gratuito, plano Spark).

1. Acesse <https://console.firebase.google.com> → **Criar um projeto** → nome `GymTrack` (pode desativar o Google Analytics).
2. **Authentication** → *Vamos começar* → aba *Método de login* → **Google** → *Ativar* → escolha o e-mail de suporte → *Salvar*.
3. **Firestore Database** → *Criar banco de dados* → local `southamerica-east1 (São Paulo)` → *Iniciar no modo de produção*.
   Depois, na aba **Regras**, cole o conteúdo de [`firestore.rules`](firestore.rules) e clique em *Publicar*.
4. Na página inicial do projeto (ícone ⚙ → *Configurações do projeto*) → *Seus apps* → ícone **Android**:
   - Nome do pacote: `com.gymtrack.app`
   - Certificado SHA-1: `2E:BF:0F:15:BB:93:33:3E:DC:C8:9C:67:A9:86:60:7B:CE:1B:D6:B0`
   - *Registrar app* → **baixe o `google-services.json`**.
5. Coloque o arquivo em `app/google-services.json` e compile (`./gradlew assembleRelease`).
   Sem esse arquivo o app compila e funciona normalmente, só que sem a nuvem.

> Faça o passo 2 (ativar o Google) **antes** de baixar o `google-services.json`; se baixou antes, baixe de novo.

## Como os dados ficam salvos

- `users/{uid}` — todos os perfis do app (fichas, agenda, pesos, medidas, ajustes) em um documento.
- `users/{uid}/photos/{arquivo}` — cada foto de progresso (JPEG, reduzida para caber em 1 MB).
- As regras permitem que cada conta acesse **apenas os próprios dados**.
- O app continua funcionando sem internet; as alterações são enviadas quando a conexão volta.
