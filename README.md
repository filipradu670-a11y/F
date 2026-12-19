# Nova AI

A native Android AI assistant built with Kotlin and Jetpack Compose. It supports text conversations, generated images, voice dictation, read-aloud, and a dark/light theme.

## Requirements

- Android Studio (current stable)
- Android SDK Platform 35
- JDK 17
- An OpenAI API key with access to `gpt-4o-mini` and `gpt-image-1`

## Run the app

1. Open this repository in Android Studio and allow Gradle to sync.
2. Install Android SDK Platform 35 if Android Studio asks. The project requires JDK 17.
3. Run the `app` configuration on an emulator or Android device (Android 8.0 / API 26 or newer).
4. In Nova, tap the settings icon, paste your OpenAI API key, and save it.
5. Type a message and tap send. To make an image, switch on **Create image** above the composer. Use the microphone for speech input; tap the speaker on an assistant reply to hear it.

### Build from the command line

Install Android Studio's Android SDK Platform 35, set `ANDROID_HOME` to its SDK directory (or configure `sdk.dir` in your local `local.properties`), then run:

```sh
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The included Gradle wrapper pins Gradle 8.9, so a separate system Gradle installation is not needed.

The API key is kept in memory only and is cleared when the app process ends. This sample calls OpenAI directly from the device, so it is suitable for local development and personal testing—not a public production release. A production app should call your own authenticated backend, which stores the provider key securely and applies usage limits. OpenAI API usage may incur charges.

Voice dictation uses Android's speech recognition service and may require an internet connection or a device language pack. Read-aloud uses Android Text-to-Speech.
