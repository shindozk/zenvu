<div align="center">

# Zenvu

**Professional Audio Visualizer & Video Editor Studio for Android**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-M3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![OpenGL ES 3.0](https://img.shields.io/badge/OpenGL_ES-3.0-555555?style=for-the-badge&logo=opengl&logoColor=white)](https://www.khronos.org/opengles/)
[![Version](https://img.shields.io/badge/Version-0.36.0_Beta-FF6F00?style=for-the-badge)](https://github.com)

*A production-grade, hardware-accelerated audio visualization and video editing studio crafted with modern Android architecture, real-time GLSL shaders, and a CapCut-style multi-lane timeline.*

</div>

---

## 🌟 Overview

**Zenvu** is a cutting-edge creative studio designed to transform audio tracks into hypnotic, broadcast-ready visualizer videos. Built natively in Kotlin and Jetpack Compose with Material Design 3 (Material You), Zenvu bridges the gap between desktop-grade motion design and mobile workflow ergonomics.

Whether you're a music producer, content creator, or DJ publishing to YouTube, TikTok, or Instagram Reels, Zenvu delivers uncompromised visual fidelity, smooth 60 FPS OpenGL rendering, and intelligent AI-powered assistance.

---

## 🚀 Key Features

### 🎬 CapCut-Style Multi-Lane Timeline
- **Real-Time Preview & Scrubbing**: Instant visual feedback with zero dropped frames.
- **Precision Trimming & Splitting**: Split, duplicate, trim, and pinch-zoom clips effortlessly across dedicated lanes for Visualizer, Background, Particles, Text, and Sound FX.
- **Full-Track Defaults & Intensity Control**: Effects and particles automatically span the full track by default with adjustable 30% baseline intensity and smooth fade transitions.

### ⚡ High-Performance GPU Rendering (OpenGL ES 3.0)
- **Multi-Pass Shader Pipeline**: Accelerated rendering featuring 9-tap background Gaussian blur, reactive nebulae, and cinematic post-processing.
- **GPU Particle Systems**: 7 particle modes (`GL_POINTS`) with beat-reactive bursts and velocity scaling.
- **Dynamic Post-Processing FX**: Radial bloom, RGB chromatic aberration, shockwaves, glitch distortions, and cinematic grain.

### 🎵 Advanced Audio Analysis & Synchronization
- **1024-Point FFT Engine**: High-resolution spectral analysis powered by offline `MediaCodec` decoding and real-time audio pumping.
- **Beat & Transient Detection**: Automatic BPM sync with spike detection to drive reactive visual pulses and particle explosions.
- **Built-In Synthesizer**: Instant offline beat demo mode (124 BPM) for rapid prototyping without media files.

### 🤖 Multi-Provider AI Copilot
- **Intelligent Assistant**: Chat with multi-provider LLM models (Firebase AI / Gemini, OpenAI, OpenRouter) to auto-configure visualizers, palettes, and particle dynamics.
- **Rich Markdown Rendering**: Clean formatting for tables, code blocks, and bullet lists akin to modern AI chat interfaces (Gemini / Qwen).

### 📤 Hardware-Accelerated Export & i18n
- **MediaCodec H.264 / AAC Export**: Background export service (`ExportService`) writing directly to EGL surfaces at customizable resolutions (720p, 1080p, 4K) saved to `Movies/Zenvu`.
- **Multilingual Localization**: Full multi-language support (`i18n`) across all UI strings and inspector panels.

---

## 📁 Architecture & Codebase Structure

```tree
app/src/main/java/com/zenvu/app/shindozk/
├── ai/         # Multi-provider AI copilot clients and prompt builders
├── core/       # AudioEngine (FFT), VideoFrameSource, SoundFx, GpuInfo
├── data/       # Config, EffectClip, ProjectStore, Color palettes
├── export/     # VideoExporter, ExportEstimator, ExportService
├── gpu/        # GLSL 300 es shaders, FBO multi-pass renderer, GlPreviewView
└── ui/         # Jetpack Compose UI, Material 3 theme, timeline canvas, inspector sheets
```

---

## 🛠️ Building & Running

Ensure you have the Android SDK (API 34+) and JDK 17 configured.

```bash
# Clone the repository
git clone https://github.com/zenvu/zenvu-android.git
cd zenvu-android

# Build debug APK
./gradlew :app:assembleDebug
```

---

## 📄 License

Zenvu is distributed under the MIT License. See [LICENSE](LICENSE) for details.
