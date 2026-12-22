<p align="center">
  <img src="docs/images/readme/hero.svg" width="100%" alt="Gato, a pixel cat buddy for Android: pet it, feed it, play with it, and let it roam over your other apps">
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT license"></a>
  <a href="#get-gato"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+ (API 26)"></a>
  <a href="https://gato.c2yz.com/privacy/"><img src="https://img.shields.io/badge/privacy-nothing%20leaves%20your%20phone-FFD23F" alt="Privacy: nothing leaves your phone"></a>
</p>

<p align="center">
  <a href="#quick-start">Quick start</a> ·
  <a href="#how-it-works">How it works</a> ·
  <a href="#build-from-source">Build</a> ·
  <a href="CHANGELOG.md">Changelog</a> ·
  <a href="https://gato.c2yz.com/privacy/">Privacy</a>
</p>

<p align="center">
  <img src="docs/images/readme/showcase.png" width="100%" alt="Gato on four phones: Miso kneading and purring under a finger; chasing the red dot in Play; the cat maker's personality sliders for energy, playful, chatty and cuddly; and the cat roaming over the Clock app, sitting on the dock">
</p>

<p align="center"><sub>Real captures of Gato 1.3.2 on an Android emulator, from the <a href="docs/store/">store kit</a>.</sub></p>

## Why Gato

A small, squarish pixel cat to keep you company, with nothing to look after. It has no needs, no hunger bar and no
reminders: pet it when you feel like it and leave it be when you don't. There is no account and no internet access;
everything stays on your phone.

## What it does

- **Play with it:** stroke it to pet (your phone purrs too), feed it, move a red dot for it to chase, let it nap
  or wake it up. Tap it for a head bump, double-tap its nose, hold a finger on it, shake the phone. It also
  yawns, grooms, pounces at flies, chats and begs for cuddles on its own.
- **Make your own cat:** a random cat is rolled on first start. Change its fur, pattern, body, coat, ears, tail and
  eyes, and tune its personality with sliders (energy, playful, chatty, cuddly) and a favourite move it does twice as
  often.
- **Let it roam** (off by default): it walks over your other apps and naps there. It answers the
  same touches there, and lands on its feet when thrown. Hide it from the notification, or drag it onto
  the **×** like a chat bubble when you need the full screen. Its size is yours to pick, in 10 steps.
- **Kind words** (off by default): now and then it says something encouraging that fits the time of the day.
- **English and Polish**, following your phone's language.

## How it works

<p align="center">
  <img src="docs/images/readme/how-it-works.svg" width="100%" alt="Your cat is a look (fur, pattern, body, coat, ears, tail, eyes) and a personality (energy, playful, chatty, cuddly, a favourite move), set in the cat maker. Its nature picks what it does next, and you can pet, feed, play, nap or wake it. It lives on Gato's home screen and, if you let it roam, over your other apps. Everything stays on the phone.">
</p>

The cat is drawn in code, pixel by pixel, from its genes, so every cat you roll is its own. Between walks its
personality picks the next move: an energetic cat walks more, a sleepy one yawns and naps, a cuddly one purrs longer
and begs for cuddles, and its favourite move comes up twice as often.

## Get Gato

Gato is on Google Play in testing, for invited testers only. Ask the maintainer for an invite, or
[build it yourself](#build-from-source).

## Quick start

1. **Open Gato.** A new cat is waiting. Give it a name (Miso by default), or roll a different cat and tweak its look
   and personality.
2. **Pet it:** stroke it on the home screen. The buttons below it feed, play, nap and wake.
3. **Want it on your other apps?** Turn on **Let it roam** in Settings. Android asks you to allow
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
