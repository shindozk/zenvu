# Zenvu

Estúdio de visualizers de áudio para Android: editor no estilo CapCut com
visualizador NCS/TrapNation/ChillNation, efeitos em blocos na linha do tempo,
texto animado, marca d'água e exportação de vídeo MP4 com áudio.

## Estrutura

- `java/com/zenvu/app/shindozk/ui` — telas e componentes da UI (Kotlin + Java)
- `java/com/zenvu/app/shindozk/core` — áudio, renderizador, sons, vídeo de fundo
- `java/com/zenvu/app/shindozk/data` — configurações e armazenamento de projetos
- `java/com/zenvu/app/shindozk/export` — exportação de vídeo e serviço em segundo plano
- `res/` — recursos, ícone e logo

## Build

Sem Gradle: `aapt2` + `kotlinc` + `javac` + `d8` + `apksigner`.

```sh
./build.sh
```

Requer Android SDK (`android.jar`), Kotlin Compiler e JDK 17. Gera `build/app.apk`.
