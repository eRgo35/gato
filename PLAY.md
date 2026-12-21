# Gato on Google Play (internal testing)

Gato is shared through the Play **internal testing** track only: up to 100 testers, invited by email, installed and updated from the Play Store. It is never published to production.

## The upload key

Play App Signing holds the key that signs what testers install. The build signs the bundle with the **upload key**, which only proves the upload is ours. If it is lost, Play Console can reset it (Setup › App signing › Request upload key reset).

| | |
|---|---|
| Keystore | `~/.local/share/gato-release/gato-upload.p12` on forge02 (PKCS12, RSA 4096) |
| Alias | `gato-upload` |
| Password | `~/.local/share/gato-release/password.txt` (keystore and key use the same one) |
| SHA-256 | `CB:3D:8F:A4:E8:78:D6:AE:28:66:A5:5F:8E:F4:87:84:A0:C2:B4:02:80:76:7B:73:26:6C:7C:DD:CB:BC:9A:BB` |

Keep a copy of the keystore and its password in Vaultwarden. Never commit them.

## Building a release

Raise `versionCode` (and `versionName`) in `app/build.gradle.kts`: Play refuses a code it has seen. Then:

```sh
D=~/.local/share/gato-release && P=$(cat $D/password.txt) && JAVA_HOME=/usr/lib/jvm/java-25-openjdk GATO_KEYSTORE=$D/gato-upload.p12 GATO_KEYSTORE_PASSWORD="$P" GATO_KEY_ALIAS=gato-upload GATO_KEY_PASSWORD="$P" ./gradlew :app:bundleRelease
```

Upload `app/build/outputs/bundle/release/app-release.aab` in Play Console › Test and release › Testing › Internal testing › Create new release. Testers get the update from the Play Store.

## First setup in Play Console

1. Create app: name "Gato", default language English (United States), App, Free.
2. Internal testing › Testers: create an email list with your friend's Google account. Copy the opt-in link and send it to them.
3. Upload the bundle to a new internal release and accept Play App Signing.
4. Fill in the App content forms below if Play Console asks for them.

Your friend opens the opt-in link on their phone, taps "Become a tester", then installs Gato from the Play Store link on that page. Gato does not show up in Play search.

## App content answers

**Privacy policy:** Gato collects nothing, so the policy is short. See the "Privacy policy" section below for its URL.

**Ads:** No ads.

**App access:** All functionality is available without special access.

**Data safety:** Does your app collect or share any of the required user data types? **No.** Gato has no internet permission; the cat's name, look and settings stay on the phone.

**Content rating (IARC questionnaire):** Category "All other app types". No violence, sexuality, language, controlled substances, gambling or user interaction. Users cannot talk to each other, share location or buy digital goods.

**Target audience:** 13 and over. A younger age group brings in the Families policy.

**Foreground service (Android 14+), type `specialUse`:**
> Gato is a virtual pet cat. When the user turns on "Let her roam" in Gato's settings, the cat walks along the bottom of the screen over other apps until the user hides her or turns roaming off. The foreground service draws the cat in an overlay window and moves her; it must keep running while Gato is in the background, because that is the whole feature. The notification shows that the cat is out and has Hide and Stop buttons. Roaming is off by default, and nothing runs in the background until the user turns it on.

Play may also ask for a short video of the feature: turn on roaming, leave the app, show the cat walking, then Hide and Stop from the notification.

## Privacy policy

The policy page is https://claude.ai/artifact/9tsE9xEbvEHCVvSUuJH58Y. Share it with "anyone with the link" on claude.ai, then paste that URL into App content › Privacy policy. It says: Gato collects and shares nothing and has no internet access; the cat and settings stay on the phone and go away on uninstall; "Display over other apps" is used only to draw the cat, is off until the user turns roaming on, and can be turned off in settings or from the notification.
