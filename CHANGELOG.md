# Changelog

All notable changes to Gato are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and Gato adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.3.2] - 2026-12-22

### Changed

- Kind words come when you open the app and when the cat starts roaming, then every
  2 minutes in the app and every 5 minutes while roaming.

### Removed

- The line of text under the cat on the home screen.

## [1.3.1] - 2026-12-22

### Changed

- The purring sound has its own switch in Settings and is off until you turn it
  on. It is much quieter and follows the media volume, so the volume keys work.

## [1.3] - 2026-12-22

### Added

- The roaming notification shows your own cat, and follows its new look and name.
- The cat also walks up and down, at home and while roaming, and chases the red
  dot up the screen.
- A size slider for the roaming cat, in 10 steps.
- Kind words: now and then the cat says something encouraging that fits the time
  of the day. Off until you turn it on in Settings.

### Changed

- Gold, green and blue eyes are calmer and have a pupil, so they show on any fur.
- The speech bubble is drawn in pixels like the cat.
- The roaming cat uses less battery: it is redrawn only when its picture changes,
  and nothing runs while it is hidden or the screen is off.

### Fixed

- The personality sliders stay put while the summary above them changes.
- No thin line between the border and the shadow of buttons.

## [1.2] - 2026-12-22

### Added

- Touches, in the app and on the roaming cat: tap for a head bump, double-tap to
  boop its nose, hold its face for a slow blink, hold its side and it kneads.
- Shake the phone and it gets dizzy; put it on the charger and it naps.
- Throw the roaming cat: it turns over and lands on its feet.
- A purring sound along with the vibration. It is silent when the phone is.

### Changed

- The red dot follows a finger anywhere on the screen.
- The roaming cat has no menu any more, and no finger over it while dragged.
- Clearer sprites: eating, grooming, begging and sleeping poses, closed eyes,
  tails of round cats, and patterns that hardly showed on some furs.

### Removed

- The language note and the footer in Settings.

### Fixed

- Labels fit their buttons and tiles in Polish, on narrow phones and with large
  text.
- The notification icon and the themed launcher icon show a cat with eyes and
  ears instead of a solid blob.

## [1.1] - 2026-12-21

### Added

- Cat maker: a random cat is rolled on first start; change its fur, pattern,
  body, coat, ears, tail and eyes, and tune its personality with sliders and a
  favourite move. The same maker is in Settings.
- More poses and behaviours: yawning, grooming, pouncing at flies, chatting and
  begging for cuddles.
- Hide the roaming cat from its notification, or drag it onto the × when you
  need the full screen; bring it back from the notification.

### Changed

- Releases are signed and uploaded to Google Play from GitHub Actions.
- The cat is "it" in English ("Let it roam", "Bring it back") and "kot" in Polish.

## [1.0] - 2026-12-21

### Added

- First version: a pixel cat to pet, feed, play with a red dot and put to
  sleep, with a purr vibration.
- Roaming, off until you turn it on: the cat walks over other apps and naps on
  the dock.
- English and Polish.

[Unreleased]: https://github.com/eRgo35/gato/compare/v1.3.2...HEAD
[1.3.2]: https://github.com/eRgo35/gato/compare/v1.3.1...v1.3.2
[1.3.1]: https://github.com/eRgo35/gato/compare/v1.3...v1.3.1
[1.3]: https://github.com/eRgo35/gato/compare/v1.2...v1.3
[1.2]: https://github.com/eRgo35/gato/compare/v1.1...v1.2
[1.1]: https://github.com/eRgo35/gato/tree/v1.1
