# Security policy

## Supported versions

Gato is a small, maintainer-run project. Security fixes land on `main` and are
released as a new version; older releases are not patched.

| Version | Supported |
| --- | --- |
| The latest version on Google Play | Yes |
| Anything older, and unreleased `main` snapshots | No |

## Reporting a vulnerability

**Please do not open a public issue for a security problem.**

Report it privately with a GitHub Security Advisory:

1. Open the [Security tab](https://github.com/eRgo35/gato/security) of the
   repository.
2. Choose **Report a vulnerability** (see GitHub's guide to
   [privately reporting a vulnerability](https://docs.github.com/en/code-security/security-advisories/guidance-on-reporting-and-writing-information-about-vulnerabilities/privately-reporting-a-security-vulnerability)).
3. Describe the problem, the affected version or commit, and the smallest steps
   that reproduce it. Attach a proof of concept if you have one.

If the Security tab offers no private reporting option for you, open a public
issue that says only that you need a private channel for a security report and
**contains no details**; the maintainer will arrange one.

You can expect an acknowledgement within a few days. This is a volunteer
project, so there is no formal response-time guarantee. Reporters are credited
in the advisory unless they ask not to be.

## Scope

Gato is a local application: the Android app (`com.c2yz.gato`) and the release
pipeline that signs it. Gato has no server and no network service.

In scope:

- Data leaving the device. The app has no `INTERNET` permission; a way to make
  it transmit data would be a vulnerability.
- Misuse of the *Display over other apps* permission: anything that lets the
  roaming cat read the screen, capture touches meant for other apps, or stay on
  screen after roaming is turned off.
- Other apps starting Gato's service or activity in a way that harms the user.
- Weaknesses in how releases are built or signed.

Out of scope:

- Attacks that need an already rooted or compromised device, physical access to
  an unlocked phone, or a modified build of the app.
- Vulnerabilities in dependencies that do not affect Gato; please report those
  upstream.

## Verifying a release

Releases are built in GitHub Actions from a `vX.Y` tag and signed with a
dedicated upload key. Its certificate's SHA-256 fingerprint is:

```text
CB:3D:8F:A4:E8:78:D6:AE:28:66:A5:5F:8E:F4:87:84:A0:C2:B4:02:80:76:7B:73:26:6C:7C:DD:CB:BC:9A:BB
```

The workflow checks the signed APK and bundle against it before anything is
uploaded. The app installed from Google Play is re-signed by Google Play with
its own key (Play App Signing).

## Signing key handling

- The keystore and its passwords exist only in GitHub Actions secrets and the
  maintainer's password manager. They are never committed.
- The workflow decodes the keystore into the runner's temporary directory and
  deletes it right after the build.
