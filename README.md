# Ink AI

A minimal AI chat for the [Mudita Kompakt](https://mudita.com/), styled after Mudita's Messages app and designed for its E Ink screen. It talks to models through [OpenRouter](https://openrouter.ai/).

Ink AI is an independent project. It is not made by, affiliated with or endorsed by OpenRouter or Mudita.

## What it does

- One conversation per thread, with a history list.
- A choice of model.
- Replies arrive whole, not word by word, to spare the screen.

## Building

Ink AI needs your own OpenRouter API key, which is built into the app. Put it in `local.properties`, which is not tracked:

```
openrouter.key=sk-or-...
```

Then:

```
gradle assembleRelease
adb install app/build/outputs/apk/release/app-release.apk
```

Needs JDK 17 and Android SDK 35 with build-tools 34. Without a `keystore.properties` (see `keystore.properties.example`), release builds are signed with the debug key.

**Don't share an APK you have built**: it contains your key.
