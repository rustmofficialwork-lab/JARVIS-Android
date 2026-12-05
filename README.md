# JARVIS Android

Native Android personal assistant. The selected local language model is **Qwen 3.5 2B GGUF**.

## Current implementation

- Native Android app UI with text chat.
- Android speech-recognition input and Android TextToSpeech output.
- Native llama.cpp Android inference module, adapted from the upstream Android binding.
- Model picker imports a GGUF file into app-private storage and loads it into the local inference engine.
- The app restores a previously imported Qwen GGUF file on startup when it is present.
- Model weights are not bundled in the APK or repository.

## Load Qwen 3.5 2B

1. Build and install the app from Android Studio.
2. Tap SELECT QWEN GGUF MODEL.
3. Select the Qwen 3.5 2B GGUF quantization file from device storage.
4. Wait for the native engine to load it; first load can take time.
5. Chat in Hindi, Hinglish, or English. Generation runs locally after the model is loaded.

The selected file is copied to app-private storage. Keep at least the model file size plus additional free space and runtime memory available. The Q4_K_M file is about 1.31 GB; runtime RAM use is higher than the file size.

## Build requirements

- Android Studio with Android SDK 36
- JDK 17
- Android NDK 29.0.13113456
- CMake 3.31.6
- Internet connection for the first Gradle/CMake build, because CMake FetchContent retrieves llama.cpp (tag b12005).

## Honest feature status

Implemented in source, not yet device-verified: native llama.cpp module wiring, GGUF import, model load, prompt generation, voice input, and TTS.

Not implemented yet: wake word, guaranteed offline speech recognition, app/setting control actions, persistent assistant memory, and an in-app model downloader. Android speech recognition may use the device's external recognition service. The app does not claim phone actions have run.

## Upstream

Inference engine source is adapted from the official ggml-org/llama.cpp Android example. llama.cpp is fetched from tag b12005 during native build.
