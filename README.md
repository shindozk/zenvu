# Zenvu

Estúdio de visualizers de áudio para Android reescrito em **Kotlin + Jetpack Compose (Material 3 / Material You)** com layout inspirado no **CapCut** e renderização GPU multi-pass em **OpenGL ES 3.0 + EGL (`GLSL 300 es`)**.

## Recursos

- **Estúdio CapCut-style**: preview GPU em tempo real sempre visível, barra de transporte com desfazer/refazer, linha do tempo redimensionável com waveform e blocos de efeito arrastáveis (dividir, duplicar, aparar e zoom por pinça), e inspetor acoplado sem bloquear o vídeo.
- **Motor GPU OpenGL ES 3.0**: desfoque de fundo em 9 taps, nebulosa reativa, partículas GPU (`GL_POINTS` para 7 modos com burst na batida), pós-processamento com radial bloom, aberração cromática RGB, ondas de choque (shockwave), glitch, ondas e granulação cinematográfica.
- **Análise Offline & Beat Demo**: decodificação offline via `MediaCodec` + FFT 1024 pontos a 30 fps sincronizada entre preview e exportação, além de sintetizador Beat Demo a 124 BPM.
- **Exportação MP4 via Hardware**: renderização frame a frame direto em superfície EGL do `MediaCodec` H.264 com áudio AAC em segundo plano (`ExportService`) salvo em `Movies/Zenvu`.

## Estrutura

- `app/src/main/java/com/zenvu/app/shindozk/gpu` — shaders GLSL 300 es, FBO multi-pass, partículas e `GlPreviewView`
- `app/src/main/java/com/zenvu/app/shindozk/core` — `AudioEngine` (FFT), `VideoFrameSource`, `GpuInfo` e `SoundFx`
- `app/src/main/java/com/zenvu/app/shindozk/data` — `Config`, `EffectClip`, `ProjectStore` e utilitários de cor
- `app/src/main/java/com/zenvu/app/shindozk/export` — `VideoExporter`, `ExportEstimator` e `ExportService`
- `app/src/main/java/com/zenvu/app/shindozk/ui` — Jetpack Compose Material 3, ViewModel, timeline Canvas, biblioteca de efeitos e telas do estúdio

## Build

```sh
./gradlew :app:assembleDebug
```
