# GymTrack — controle de séries na academia (Android e iPhone)

- **Android:** app nativo (Kotlin + Jetpack Compose + Material 3) — APK em `GymTrack.apk`.
- **iPhone:** web app instalável (PWA) em `docs/`, publicado em **https://wandersonfm-ui.github.io/GymTrack/**.
  Abra no **Safari**, toque em **Compartilhar → Adicionar à Tela de Início**. Fica com ícone, abre em tela cheia e funciona offline.

Tema escuro moderno; os dados do usuário ficam só no aparelho.

## Funcionalidades

| Aba | O que faz |
|---|---|
| **Início** | Saudação, sequência de dias treinados, treinos da semana, peso atual, mini-calendário semanal, progresso da meta de peso e o **treino de hoje** com caixas de seleção. |
| **Fichas** | Uma ficha por dia da semana (Seg–Dom). Cada exercício tem **equipamento, código do equipamento, séries, repetições, peso (kg), descanso e observações**. Reordenar, editar, remover, copiar a ficha para outro dia e **modelos prontos** (ABC hipertrofia, Full body iniciante, Emagrecimento em circuito). |
| **Como fazer** | Botão em cada exercício: demonstração animada (posição inicial → final), passo a passo em português, dica, **mapa muscular** (frente/costas) com músculos principais e secundários. |
| **Agenda** | Calendário mensal com a programação; marque cada dia como **Feito / Não feito / Pendente** ou marque exercício por exercício. Estatísticas do mês (feitos, faltas, aderência). |
| **Perfil** | Dados pessoais (nome, nascimento, sexo, telefone, e-mail, academia), altura, peso, **meta de peso**, objetivo, nível de atividade e **biotipo** (ecto/meso/endomorfo, com recomendações). Calcula IMC, faixa de peso saudável, metabolismo basal e gasto diário. Histórico e gráfico de evolução do peso. |

## Novidades da versão 3.0 (Android) — conta Google e nuvem

- **Entrar com o Google** (*Perfil → Ajustes → Conta Google e nuvem*, ou pelo aviso na tela inicial).
- Perfis, fichas, agenda, pesos, medidas, ajustes **e as fotos do corpo** ficam salvos online (Firebase / Firestore)
  e são sincronizados automaticamente entre aparelhos, inclusive em tempo real.
- Funciona sem internet: as alterações ficam pendentes e são enviadas quando a conexão volta.
- No primeiro login, se a nuvem e o aparelho tiverem dados diferentes, o app pergunta qual versão manter.
- Cada conta só acessa os próprios dados (regras em [`firestore.rules`](firestore.rules)).
- Configuração do projeto Firebase: veja [`FIREBASE_SETUP.md`](FIREBASE_SETUP.md).
- A chave de assinatura (`app/signing/gymtrack.keystore`) não fica no repositório: guarde uma cópia.
  Sem ela, novas versões não instalam por cima das antigas e o login com Google para de funcionar.

## Novidades da versão 2.1 (Android)

- **Fotos e medidas do corpo** (*Perfil → Fotos e medidas do corpo*): registre fotos de **frente, lado e costas**
  (câmera ou galeria), peso, cintura, quadril, peito, braço, coxa e % de gordura em cada data.
  As fotos ficam salvas só no aparelho, dentro do app (não vão para a galeria).
- **Histórico da evolução**: linha do tempo com todos os registros, visualização em tela cheia, edição e exclusão.
- **Antes e depois**: compare lado a lado duas datas quaisquer, por pose.
- **Gráfico**: evolução de cada medida ao longo do tempo (peso com linha da meta) e resumo da variação.
- **2 novos modelos prontos** baseados nas fichas enviadas:
  *Ficha 3x — Pernas / Peito e Braços / Costas e Ombros* (com as cargas já preenchidas) e
  *Leve + Natação — 5x* (musculação leve em 3 dias e natação em 2, com o roteiro de cada aula nas observações).
- Novos exercícios no catálogo: **Desenvolvimento militar com barra** (`OMB-10`) e **Natação — nado livre** (`CAR-05`).

## Novidades da versão 2.0 (Android)

- **11 modelos prontos** (13 na versão 2.1): ABC, ABCD, ABCDE, Push/Pull/Legs, Superior/Inferior, Full body iniciante, Full body 2x,
  Glúteos e pernas, Emagrecimento em circuito, Força 5x5 e Condicionamento funcional. Ao aplicar, você escolhe os dias
  e vê uma prévia de qual treino cai em cada dia.
- **Sábado (e domingo) opcionais**: em *Perfil → Ajustes*, ligue ou desligue o treino aos sábados/domingos.
  Dias desligados viram folga; a ficha fica guardada e volta se você religar.
- **Tema claro, escuro ou do sistema** (*Ajustes → Aparência*).
- **Vários perfis**: cada pessoa tem seus dados, fichas, agenda e pesos. Troque tocando no avatar da tela inicial ou em *Perfil*.
- **Mover treinos entre dias**: botão *Mover para outro dia* na ficha (se o destino já tiver treino, os dois trocam)
  e *Organizar semana* (ícone ⇅) para reordenar a semana com setas.

## Catálogo de exercícios

`app/src/main/assets/exercises.json` — 77 exercícios em 11 grupos (peito, costas, ombros, bíceps, tríceps, pernas, posterior, glúteos, panturrilha, abdômen, cardio), cada um com código (ex.: `PEI-01`), aparelho, nível, mecânica, músculos e passo a passo.

Fonte dos músculos e imagens: **[Free Exercise DB](https://github.com/yuhonas/free-exercise-db)** (domínio público). As imagens são carregadas da internet na tela "Como fazer"; o restante funciona sem conexão.
O script que gerou o catálogo está em `tools/build_catalog.py`.

## Instalar

O APK pronto está em `GymTrack.apk` (assinado com chave de debug). Copie para o celular e abra (permita "instalar apps desconhecidos"). Requer Android 8.0+.

## Versão iPhone (web app)

Arquivos estáticos em `docs/` (HTML, CSS e JavaScript puro, sem etapa de build): `index.html`, `app.js`, `styles.css`,
`exercises.json` (mesmo catálogo do Android), `manifest.webmanifest` e `sw.js` (cache offline).
Para testar localmente: `cd docs && python3 -m http.server` e abra http://localhost:8000.

## Compilar (Android)

```bash
# requer JDK 17+ e Android SDK (platform 35)
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
```

Ou abra a pasta no Android Studio e clique em Run.
