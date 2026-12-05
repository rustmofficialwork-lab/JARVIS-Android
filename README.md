# JARVIS Android

A native Android personal-assistant project. The selected language model is **Qwen 3.5 2B** (GGUF), planned as an optional on-device model download.

## Project status

This repository currently contains the first Android application scaffold:
- Dark JARVIS-style interface
- Text input and chat transcript
- Android speech-recognition intent for voice input (uses the device's available recognition service; it is not offline-guaranteed)
- Android TextToSpeech output (Hindi preferred, with device fallback)

**Not implemented yet:** Qwen inference, wake word, reliable offline speech recognition, persistent memory, and native phone-action execution. The current reply is a clearly marked local placeholder, not an AI answer. These features will be added and tested in separate steps.

## Open in Android Studio

1. Clone or download this repository.
2. Open the repository root in Android Studio.
3. Allow Gradle sync to complete (JDK 17, Android SDK 36).
4. Run the `app` configuration on an Android device or emulator.

## Model direction

- Chosen model: Qwen 3.5 2B.
- Intended format: GGUF, loaded on-device through a native inference runtime in a later milestone.
- Model weights are **not** committed to this repository; they are large and should be downloaded by the app when the model manager is implemented.

## Safety and permissions

The app requests microphone permission only when voice input is used. Phone actions will be implemented through Android-supported APIs and explicit user confirmation for sensitive operations.

## Build configuration

The project uses Android Gradle Plugin 8.13.2, Kotlin 2.2.21, Gradle 8.13, and Java 17.
