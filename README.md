<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT license"></a>
  <a href="#get-gato"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+ (API 26)"></a>
  <a href="https://gato.c2yz.com/privacy/"><img src="https://img.shields.io/badge/privacy-nothing%20leaves%20your%20phone-FFD23F" alt="Privacy: nothing leaves your phone"></a>
</p>

<h1 align="center">Gato</h1>

<p align="center">
  A pixel cat buddy for Android. She lives on your home screen and, if you let her, walks over your other apps.
</p>

<p align="center">
  <a href="#quick-start">Quick start</a> ·
  <a href="#build-from-source">Build</a> ·
  <a href="CHANGELOG.md">Changelog</a> ·
  <a href="https://gato.c2yz.com/privacy/">Privacy</a>
</p>

## Why Gato

A small, squarish pixel cat to keep you company, with nothing to look after. She has no needs, no hunger bar and no
reminders: pet her when you feel like it and leave her be when you don't. There is no account and no internet access;
everything stays on your phone.

## What it does

- **Play with her:** stroke her to pet (your phone purrs too), feed her, drag a red dot for her to chase, let her nap
  or wake her up. She also yawns, grooms, pounces at flies, chats and begs for cuddles on her own.
- **Make your own cat:** a random cat is rolled on first start. Change her fur, pattern, body, coat, ears, tail and
  eyes, and tune her personality with sliders (energy, playful, chatty, cuddly) and a favourite move she does twice as
  often.
- **Let her roam** (off by default): she walks over your other apps and naps on the dock. Hide her from the
  notification, or drag her onto the **×** like a chat bubble when you need the full screen.
- **English and Polish**, following your phone's language.

## Get Gato

Gato is on Google Play in testing, for invited testers only. Ask the maintainer for an invite, or
[build it yourself](#build-from-source).

## Quick start

1. **Open Gato.** A new cat is waiting. Give her a name (Miso by default), or roll a different cat and tweak her look
   and personality.
2. **Pet her:** stroke her on the home screen. The buttons below her feed, play, nap and wake.
3. **Want her on your other apps?** Turn on **Let her roam** in Settings. Android asks you to allow
   *Display over other apps*; Gato uses it only to draw the cat.

## Privacy & security

- **No internet, accounts, ads, analytics or crash reporting.** The app does not hold the `INTERNET` permission.
- **Data stays on the phone:** the cat's name, look, personality and settings are kept in Gato's private storage and
  removed when you uninstall it.
- **Permissions:** *Display over other apps* (only when you turn roaming on), notifications (the small "roaming"
  notification), a special-use foreground service that keeps the roaming cat alive, and vibration for the purr.
- **Signed releases**, built from version tags in GitHub Actions.

The full policy is [`PRIVACY.md`](PRIVACY.md), published at <https://gato.c2yz.com/privacy/>. Found a vulnerability?
Follow [`SECURITY.md`](SECURITY.md) and report it privately.

## Build from source

<details>
<summary><b>Prerequisites</b></summary>

- A JDK, 21 or newer (CI uses Temurin 25).
- The Android SDK with platform `android-37.2` and build-tools 36.0.0, and `ANDROID_HOME` pointing at it.

</details>

```sh
./gradlew testDebugUnitTest   # unit and screen tests (Robolectric)
./gradlew assembleDebug       # debug-signed APK
./gradlew assembleRelease     # release APK, unsigned unless the GATO_* signing variables are set
```

Debug builds are signed with your SDK debug key, so they cannot update the Play app (and the other way round).
Release signing and the Play upload are described in [`PLAY.md`](PLAY.md).

<details>
<summary><b>Project layout</b></summary>

```text
app/src/main/kotlin/com/c2yz/gato/
  cat/          The cat: pixel sprite drawn in code, genes, poses and behaviour.
  ui/           Compose screens: home, setup and cat maker, settings, sticker components.
  roam/         The roaming cat: overlay window and foreground service.
  Prefs.kt      Settings and the cat, saved on the device.
  Purr.kt       The purr vibration.
app/src/test/   Unit tests and Robolectric screen tests.
pages/          The privacy policy, published to gato.c2yz.com by GitHub Pages.
```

</details>

## Contributing

Bug reports, ideas and pull requests are welcome. Start with [`CONTRIBUTING.md`](CONTRIBUTING.md) for the
development setup, checks, commit conventions and what must never be committed.

## License

Gato is released under the [MIT License](LICENSE). The bundled fonts, Baloo 2 and Pixelify Sans, are under the SIL
Open Font License ([`licenses/`](licenses/)).
