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

## Releasing

Raise `versionCode` and `versionName` in `app/build.gradle.kts` (Play refuses a code it has seen), commit to `main`, update the store kit (`docs/store/README.md`), then tag with the same version and push:

```sh
git tag v1.2 && git push origin main v1.2
```

`.github/workflows/release.yml` checks that the tag matches `versionName` and is on `main`, runs the unit tests, builds the release APK and AAB signed with the upload key, checks both against the fingerprint above and keeps them as the run's artifact `gato-v1.2`. When the `PLAY_SERVICE_ACCOUNT_JSON` secret is set, it then uploads the AAB to the internal testing track and rolls it out, so testers get the update from the Play Store, with the release notes from `docs/store/whatsnew/`. Without that secret, download the AAB from the run and upload it by hand in Play Console › Test and release › Testing › Internal testing › Create new release. To retry only the Play upload: Actions › Release › Run workflow, with the tag.

Repository secrets: `GATO_KEYSTORE_BASE64` (the keystore, base64), `GATO_KEYSTORE_PASSWORD`, `GATO_KEY_ALIAS`, `GATO_KEY_PASSWORD`, and `PLAY_SERVICE_ACCOUNT_JSON` (the same Google Cloud service account as Notae; in Play Console › Users and permissions, give it "Release apps to testing tracks" for Gato).

Jobs run on the self-hosted runner labelled `gato` on forge02 while the repository variable `LOCAL_RUNNER` is `on`; `gh variable set LOCAL_RUNNER --body off` sends them back to GitHub's machines (for example when forge02 is off).

A local signed build, without CI:

```sh
D=~/.local/share/gato-release && P=$(cat $D/password.txt) && JAVA_HOME=/usr/lib/jvm/java-25-openjdk GATO_KEYSTORE=$D/gato-upload.p12 GATO_KEYSTORE_PASSWORD="$P" GATO_KEY_ALIAS=gato-upload GATO_KEY_PASSWORD="$P" ./gradlew :app:bundleRelease
```

## First setup in Play Console

1. Create app: name "Gato", default language English (United States), App, Free. Then Store settings › App category: Entertainment (you can change app/game and category later).
2. Internal testing › Testers: create an email list with your friend's Google account. Copy the opt-in link and send it to them.
3. Upload the first bundle by hand (the Play API cannot create an app) to a new internal release and accept Play App Signing. Later releases go through the tag.
4. Fill in the App content forms below if Play Console asks for them.

Your friend opens the opt-in link on their phone, taps "Become a tester", then installs Gato from the Play Store link on that page. Gato does not show up in Play search.

## App content answers

**Privacy policy:** Gato collects nothing, so the policy is short. See the "Privacy policy" section below for its URL.

**Ads:** No ads.

**App access:** All functionality is available without special access.

**Advertising ID:** Does your app use advertising ID? **No.** The release manifest has no `com.google.android.gms.permission.AD_ID` and no ads or analytics library.

**Data safety:** Does your app collect or share any of the required user data types? **No.** Gato has no internet permission; the cat's name, look and settings stay on the phone.

**Content rating (IARC questionnaire):** Pick the non-game category that fits best ("All other app types" or Entertainment, whichever the form offers). No violence, sexuality, language, controlled substances, gambling or user interaction. Users cannot talk to each other, share location or buy digital goods.

**Target audience:** 13 and over. A younger age group brings in the Families policy. The form has no "appeals to children" question; Google judges that from the store graphics at review, and a cartoon pixel cat is its own example of art that appeals to children. If review rejects it or asks to change the audience, add 9–12; Gato already meets the Families rules (no ads, no SDKs, no data, no internet).

**Foreground service (Android 14+), type `specialUse`:**
> Gato is a virtual pet cat. When the user turns on "Let it roam" in Gato's settings, the cat walks along the bottom of the screen over other apps until the user hides it or turns roaming off. The foreground service draws the cat in an overlay window and moves it; it must keep running while Gato is in the background, because that is the whole feature. The notification shows that the cat is out and has Hide and Stop buttons. Roaming is off by default, and nothing runs in the background until the user turns it on.

Play may also ask for a short video of the feature: turn on roaming, leave the app, show the cat walking, then Hide and Stop from the notification.

## Privacy policy

The policy is `pages/privacy/index.html`, published by `.github/workflows/pages.yml` to https://gato.c2yz.com/privacy/. Paste that URL into App content › Privacy policy. It says: Gato collects and shares nothing and has no internet access; the cat and settings stay on the phone and go away on uninstall; "Display over other apps" is used only to draw the cat, is off until the user turns roaming on, and can be turned off in settings or from the notification.
