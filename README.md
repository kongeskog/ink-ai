# Ink AI

A minimal AI chat for the [Mudita Kompakt](https://mudita.com/), styled after Mudita's Messages app and designed for its E Ink screen. It talks to models through [OpenRouter](https://openrouter.ai/).

Ink AI is an independent project. It is not made by, affiliated with or endorsed by OpenRouter or Mudita.

## What it does

- One conversation per thread, with a history list.
- A choice of model.
- Replies arrive whole, not word by word, to spare the screen.

## Install

Download the APK from the [latest release](../../releases/latest), then:

```
adb install Ink-AI-1.0.0.apk
```

The released APK has no API key in it. Open the settings (the sliders at the top right), choose **API key** and enter your own [OpenRouter key](https://openrouter.ai/keys). It is kept in the app's private storage on the phone.

## Building

```
gradle assembleRelease
```

Needs JDK 17 and Android SDK 35 with build-tools 34. Without a `keystore.properties` (see `keystore.properties.example`), release builds are signed with the debug key.

To build a key in, so the app works without the setting, put it in `local.properties`, which is not tracked:

```
openrouter.key=sk-or-...
```

**Don't share an APK built that way**: it contains your key. `gradle assembleRelease -PnoKey` leaves the key out even when one is set.

## Licence

[Apache License 2.0](LICENSE). Built with Mudita's [Mindful Design](https://github.com/mudita/MMD) library (Apache-2.0).
