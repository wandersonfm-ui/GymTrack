# Colocar o Tô bem no ar

Você faz isto uma vez. As partes 1 a 4 bastam para o teste com notificação. A parte 5 liga o WhatsApp.

## 1. Criar o projeto no Firebase

1. Em <https://console.firebase.google.com>, crie um projeto novo (não use o do GymTrack).
2. Mude para o plano **Blaze**. Ele pede um cartão e é exigido pelo servidor que confere os toques.
3. No Google Cloud, em **Faturamento → Orçamentos e alertas**, crie um orçamento baixo, por exemplo R$ 20. O alerta avisa por e-mail, mas **não interrompe** a cobrança.
4. **Authentication → Método de login:** ative **Google** e **Anônimo**. O anônimo é o do celular da pessoa idosa, que não precisa de conta.
5. **Firestore Database:** crie o banco em `southamerica-east1 (São Paulo)`, no modo de produção.

## 2. Criar a chave do aplicativo

Na pasta `tobem`:

```
mkdir -p app/signing
keytool -genkeypair -keystore app/signing/tobem.keystore -alias androiddebugkey -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=To bem"
keytool -list -v -keystore app/signing/tobem.keystore -storepass android | grep SHA1
```

**Guarde uma cópia do arquivo `tobem.keystore`.** Ele não vai para o repositório. Sem ele, versões novas não instalam por cima das antigas.

## 3. Ligar o app ao Firebase

1. **Configurações do projeto → Seus apps → Android.** Pacote: `br.com.tobem.app`. SHA-1: o do passo anterior.
2. Baixe o `google-services.json` e coloque em `tobem/app/`. Faça isso depois de ativar o login do Google.
3. Gere o app: `./gradlew assembleDebug`.

## 4. Publicar o servidor

Não ative a limpeza automática de contas anônimas no Firebase: ela desconectaria o celular da pessoa idosa.

```
npm --prefix functions install
npx --prefix functions firebase login
npx --prefix functions firebase use --add
npx --prefix functions firebase deploy --only functions,firestore:rules
```

A primeira publicação em um projeto novo pode falhar enquanto o Google libera as permissões. Espere alguns minutos e repita o último comando.

Confira com dois celulares:

- [ ] Entrar como filho, cadastrar a pessoa e conectar o outro celular com o código.
- [ ] No celular do filho, aceitar as notificações. A tela não pode mostrar nenhum aviso amarelo.
- [ ] Tocar e ver a hora na tela do filho.
- [ ] Tocar em modo avião, fechar o app, religar a internet e ver o toque chegar.
- [ ] Em outro dia, com o limite às 6h, não tocar e receber o aviso às 7h. Depois tocar e receber "está bem".
- [ ] Repetir o aviso com o celular da pessoa desligado.
- [ ] Ver os lembretes chegarem com o app fechado. Alguns aparelhos (Xiaomi, Samsung, Motorola) pedem para liberar o Tô bem na economia de bateria.

## 5. Ligar o WhatsApp

1. Em <https://developers.facebook.com>, crie um app do tipo **Empresa** com o produto **WhatsApp**. Use um número que não esteja em uso no WhatsApp comum.
2. Crie dois modelos, categoria **Utilidade**, idioma **Português (BR)**. O nome e a quantidade de variáveis precisam ser exatamente estes:

   | Nome | Texto |
   |---|---|
   | `aviso_sem_toque` | Tô bem: {{1}} ainda não tocou no aplicativo hoje. Ligue para {{2}}, por favor. |
   | `esta_bem` | Tô bem: {{1}} já tocou no aplicativo e está bem. |

3. Depois da aprovação, crie o arquivo `functions/.env` com `WHATSAPP_PHONE_ID=` e o ID do número (não é o telefone).
4. Guarde a chave permanente, que nunca deve ir para o repositório nem para uma conversa:
   `npx --prefix functions firebase functions:secrets:set WHATSAPP_TOKEN`
5. Em `app/build.gradle.kts`, mude `WHATSAPP_ATIVO` para `true` e gere o app de novo.
6. Publique o servidor outra vez (parte 4).

A Meta cobra por mensagem. Confira o preço atual para o Brasil antes de ativar.
