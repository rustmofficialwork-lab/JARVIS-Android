# JARVIS Android

Native Android personal assistant. The selected local language model is **Qwen 3.5 2B GGUF**.

## Current implementation

- Native Android app UI with text chat.
- Android speech-recognition input and Android TextToSpeech output.
- Native llama.cpp Android inference module, adapted from the upstream Android binding.
- Model picker imports a GGUF file into app-private storage and loads it into the local inference engine.
- Optional in-app Qwen 3.5 2B Q4_K_M download through Android DownloadManager; download is user-initiated and Wi-Fi is required by default.
- Downloaded model is checked against a pinned SHA-256 before it is loaded.
- The app restores a previously imported model on startup when it is present.
- Model weights are not bundled in the APK or repository.
- Basic native Android navigation commands can open installed apps and selected system settings pages.
- Explicit web-search commands query DuckDuckGo HTML results and pass snippets plus source URLs to the local model for a grounded answer when the model is loaded.
- Local conversation memory stores the most recent six exchanges on-device; the user can clear it with a supported clear-memory phrase.

## Load Qwen 3.5 2B

1. Build and install the app.
2. Either tap DOWNLOAD QWEN 3.5 2B or tap SELECT QWEN GGUF MODEL to import a file you already have.
3. The optional download is about 1.27 GB. Android shows progress in its download notification.
4. Downloaded model integrity is checked before loading. Imported files are not checksum-verified.
5. Wait for the native engine to load it; first load can take time.
6. Chat in Hindi, Hinglish, or English. Text generation runs locally after the model is loaded.

The model is stored in app-specific storage. Keep more than the model file size free because temporary download storage and runtime memory are also required. Runtime RAM use is higher than the GGUF file size.

## Build requirements

- Android Studio with Android SDK 36
- JDK 17
- Android NDK 29.0.13113456
- CMake 3.31.6
- Internet connection for the first Gradle/CMake build, because CMake FetchContent retrieves llama.cpp (tag b12005).

## Honest feature status

Implemented in source, not yet device-verified: native llama.cpp module wiring, GGUF import, model download and checksum verification, model load, prompt generation, basic app launching, selected system-settings navigation, local conversation memory, web search, voice input, and TTS.

Not implemented yet: wake word, guaranteed offline speech recognition, reliable bilingual speech recognition, richer multi-step phone actions, and a polished always-on voice experience. Web search currently depends on the DuckDuckGo HTML results page and is not a guaranteed search API. Conversation memory is stored locally in app preferences and is not synced to a server. Android speech recognition may use the device's external recognition service. Background microphone access is subject to Android foreground-service and permission rules. The app does not claim phone actions have run unless the action router actually opens the target.

## Upstream

Inference engine source is adapted from the official ggml-org/llama.cpp Android example. llama.cpp is fetched from tag b12005 during native build.
