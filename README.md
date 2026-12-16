# GymTrack — controle de séries na academia (Android)

App nativo Android (Kotlin + Jetpack Compose + Material 3), tema escuro moderno, 100% offline para os dados do usuário.

## Funcionalidades

| Aba | O que faz |
|---|---|
| **Início** | Saudação, sequência de dias treinados, treinos da semana, peso atual, mini-calendário semanal, progresso da meta de peso e o **treino de hoje** com caixas de seleção. |
| **Fichas** | Uma ficha por dia da semana (Seg–Dom). Cada exercício tem **equipamento, código do equipamento, séries, repetições, peso (kg), descanso e observações**. Reordenar, editar, remover, copiar a ficha para outro dia e **modelos prontos** (ABC hipertrofia, Full body iniciante, Emagrecimento em circuito). |
| **Como fazer** | Botão em cada exercício: demonstração animada (posição inicial → final), passo a passo em português, dica, **mapa muscular** (frente/costas) com músculos principais e secundários. |
| **Agenda** | Calendário mensal com a programação; marque cada dia como **Feito / Não feito / Pendente** ou marque exercício por exercício. Estatísticas do mês (feitos, faltas, aderência). |
| **Perfil** | Dados pessoais (nome, nascimento, sexo, telefone, e-mail, academia), altura, peso, **meta de peso**, objetivo, nível de atividade e **biotipo** (ecto/meso/endomorfo, com recomendações). Calcula IMC, faixa de peso saudável, metabolismo basal e gasto diário. Histórico e gráfico de evolução do peso. |

## Catálogo de exercícios

`app/src/main/assets/exercises.json` — 75 exercícios em 11 grupos (peito, costas, ombros, bíceps, tríceps, pernas, posterior, glúteos, panturrilha, abdômen, cardio), cada um com código (ex.: `PEI-01`), aparelho, nível, mecânica, músculos e passo a passo.

Fonte dos músculos e imagens: **[Free Exercise DB](https://github.com/yuhonas/free-exercise-db)** (domínio público). As imagens são carregadas da internet na tela "Como fazer"; o restante funciona sem conexão.
O script que gerou o catálogo está em `tools/build_catalog.py`.

## Instalar

O APK pronto está em `GymTrack.apk` (assinado com chave de debug). Copie para o celular e abra (permita "instalar apps desconhecidos"). Requer Android 8.0+.

## Compilar

```bash
# requer JDK 17+ e Android SDK (platform 35)
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
```

Ou abra a pasta no Android Studio e clique em Run.
