# SHD Builds — builds para o The Division 2 (Android)

App nativo (Kotlin + Jetpack Compose), independente do GymTrack. APK pronto em `SHDBuilds.apk` (Android 8.0+).
App de fã, sem vínculo com a Ubisoft.

- **Início**: busca em tudo, novidades da temporada, builds prontas e suas builds recentes.
- **Builds prontas**: publicadas ou atualizadas nos últimos 3 meses, sempre com fonte, autor, data e link.
  "Usar esta build" copia para o perfil, já editável.
- **Minhas builds**: criar, editar, duplicar, favoritar, buscar, filtrar, compartilhar como texto e excluir.
- **Itens**: armas, signature weapon (acompanha a especialização), 6 peças e 2 skills. Você escolhe atributos, mods e
  talentos; não digita valores. Os totais são uma estimativa com tudo na rolagem máxima.
- **Banco de dados**: armas, equipamento, marcas, conjuntos, skills e talentos, com imagem, descrição e as builds que usam.
- **Perfis e SHD**: vários agentes, cada um com plataforma, nível de SHD, pontos do relógio e builds próprias.
- **Imagens**: baixadas da wiki no primeiro uso e mantidas em cache; dá para trocar por uma foto da galeria.

## Dados

- `catalog.json` é gerado por `python3 tools/build_catalog.py` a partir da [The Division Wiki](https://thedivision.fandom.com)
  (CC BY-SA), completado com as fontes das builds. O repositório guarda só os endereços das imagens (© Ubisoft).
- `featured_builds.json` é gerado por `python3 -I tools/build_featured.py <página do Grindout salva>`. O script para se algum
  item não existir no catálogo. Fontes: Grindout, LFCarry, OnlyFarms, XBoosty, LepreStore e canais do YouTube, citados em cada build.
- As novidades da aba Intel ficam em `data/Intel.kt` e valem para a data indicada na tela.

## Compilar

    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleRelease

A chave de assinatura (`app/signing/`) não vai para o repositório. Sem ela, o APK sai com a chave de debug local e
não instala por cima da versão publicada.
