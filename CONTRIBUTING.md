# Contributing to Gato

Thanks for helping. Gato is a small, offline project, so contributions that keep
it simple, private and well-tested are the most welcome. This guide covers the
development setup, the checks and the conventions the repository follows.

By contributing you agree that your work is released under the
[MIT License](LICENSE). Security problems go to [`SECURITY.md`](SECURITY.md),
**not** to a public issue.

## Ground rules

- **Never commit private data or secrets.** That includes keystores (`*.jks`,
  `*.p12`), passwords, tokens, service-account JSON and `.env` files, and
  `local.properties`.
- **No network, no telemetry.** Gato has no `INTERNET` permission. Do not add
  networking, analytics or ads dependencies.
- **No new permissions** without discussing it in an issue first. Roaming (the
  overlay permission) stays off until the user turns it on.
- **The cat has no needs.** No hunger bars, guilt or reminders; Gato is a toy.
- **Do not claim what you did not verify.** Say in the pull request what you
  ran and what you could not (for example, "not tried on a physical phone").

## Development setup

Linux is the supported development machine.

1. Install a JDK, 21 or newer (CI uses Temurin 25).
2. Install the Android SDK with platform `android-37.2` and build-tools
   36.0.0, and point `ANDROID_HOME` at it.
3. Build with the Gradle wrapper (`./gradlew`); it downloads the pinned Gradle
   version.

## Project layout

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

UI strings live in `app/src/main/res/values/strings.xml` (English) and
`values-pl/strings.xml` (Polish). A new string needs both.

## Checks

Run these before opening a pull request:

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

The release workflow runs the tests and a minified release build for every
version tag, so a change that breaks them cannot be released.

## Testing guidance

- **Test behaviour, not implementation.** Prefer a test through the public
  interface (the cat's brain, the screens) over a test of private helpers.
- **UI changes need screen tests.** The Compose UI is exercised on the JVM with
  Robolectric and the Compose test rules in
  `app/src/test/kotlin/com/c2yz/gato/ui/ScreensTest.kt`, including Polish and a
  large font scale. The tests also save screenshots to `app/build/shots/`;
  look at them after a visual change. Run one class with:

  ```sh
  ./gradlew testDebugUnitTest --tests 'com.c2yz.gato.ui.ScreensTest'
  ```

- **Write the failing test first** for bug fixes, and keep it as the
  regression test.
- Host tests are not device acceptance. Say so in your pull request when a
  change affects layout, motion, the overlay or the notification.

## Running on the Android emulator

```sh
./gradlew assembleDebug
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 shell am start -n com.c2yz.gato/.MainActivity
```

Always pass an explicit `-s <serial>`; check `adb devices -l` first. Debug
builds are signed with your SDK debug key and cannot update the Play app (and
the other way round): uninstall one before installing the other.

## Branches, commits and pull requests

- Branch from `main` with a short prefix: `feat/…`, `fix/…`, `docs/…`,
  `chore/…`.
- Use [Conventional Commits](https://www.conventionalcommits.org/):
  `<type>(optional-scope): imperative summary`, for example
  `fix(roam): keep the cat above the dock`. Reference issues in the body
  (`Refs #12`, `Fixes #12`).
- Keep commits small and focused; do not mix refactors with behaviour changes.
- Open a pull request against `main` and fill in the template.
- Update [`CHANGELOG.md`](CHANGELOG.md) (under `[Unreleased]`) for
  user-visible changes.
- Releases are cut by the maintainer by pushing a version tag, which runs
  `.github/workflows/release.yml` and uploads the build to Google Play; see
  [`PLAY.md`](PLAY.md). Contributors do not need to bump versions.

## Issues and labels

Use the issue templates. New issues get `needs-triage`; the maintainer adds
`bug`, `enhancement` or `needs-info` and closes what will not be done with
`wontfix`.
