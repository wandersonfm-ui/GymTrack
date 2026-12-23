# SHD Builds — builds para o The Division 2 (Android)

App nativo (Kotlin + Jetpack Compose), independente do GymTrack. APK pronto em `SHDBuilds.apk` (Android 8.0+).
App de fã, sem vínculo com a Ubisoft.

- **Perfis**: vários agentes, cada um com plataforma, nível de SHD e builds próprias.
- **Builds**: criar, editar, duplicar, favoritar, buscar, filtrar por função, compartilhar como texto e excluir.
- **Armas**: primária, secundária, pistola e arma especial (signature), que acompanha a especialização.
  Dano, RPM, carregador, recarga, expertise, atributos, mods e talento.
- **Equipamento**: 6 peças com armadura, atributos principais e secundários, mods, talento e expertise.
- **Skills**: 2 por build, com dano, recarga, duração e mods.
- **SHD**: nível e pontos dos 16 atributos, do perfil ou próprios da build.
- **Resumo**: totais, bônus de conjunto ativos e estimativa de dano. Talentos não entram na conta.
- **Imagens**: baixadas da wiki no primeiro uso e mantidas em cache; dá para trocar por uma foto da galeria.

## Dados

`app/src/main/assets/catalog.json` é gerado por `python3 tools/build_catalog.py` a partir da
[The Division Wiki](https://thedivision.fandom.com) (CC BY-SA). O repositório guarda só os endereços das imagens (© Ubisoft).
Os valores são referência: o jogo muda a cada temporada, e tudo pode ser corrigido no app (inclusive os bônus de conjunto).

## Compilar

    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleRelease

A chave de assinatura (`app/signing/`) não vai para o repositório. Sem ela, o APK sai com a chave de debug local e
não instala por cima da versão publicada.
