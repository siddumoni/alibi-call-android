# Publishing AlibiCall on Google Play

Checked against Google Play help pages on 29 November 2026. Rules change; the Play Console is authoritative.

## Read first: review risks

Google does not guarantee approval, and these parts of the current design may be questioned. They are left unchanged until the owner decides otherwise.

| Risk | Related rule | If rejected |
|---|---|---|
| Notification header and Android settings show the app as "Call" | Impersonation: do not mislead users about what an app is | Set `notification_app_label` to `AlibiCall` |
| Call screens look like a real call and carry no simulation label | Deceptive behaviour: apps must not mimic functionality of the system or other apps. A "prank" or "fake" description does not exempt an app | Add a visible marker, or explain the user-initiated purpose in an appeal |
| Style names mention Google, OnePlus, Samsung and Redmi | Impersonation and intellectual property | Rename to neutral names such as "Style 1" to "Style 4" |
| Full-screen intent permission | Auto-granted only to alarm and calling apps | The user grants it from Call settings (already supported) |

Keep brand names out of the store title, description and graphics. The listing must say clearly that calls are simulated.

## 1. Developer account
1. Register at https://play.google.com/console (one-time fee) and complete identity verification.
2. A personal account created after 13 November 2023 must run a closed test with at least 12 testers, opted in for 14 days in a row, before it can apply for production.

## 2. Get the app bundle
Create the tag `v1.0.0` on `main` (see [RELEASING.md](RELEASING.md)). The release contains `AlibiCall-release.aab`. Enroll in Play App Signing when you upload it; your keystore becomes the upload key. Keep it backed up.

The package name `com.siddumoni.fakecall` cannot be changed after the first upload.

## 3. Store listing
Text and images are in [`fastlane/metadata/android/en-US`](../fastlane/metadata/android/en-US):
title, short description, full description, 512×512 icon, 1024×500 feature graphic and phone screenshots.

Suggested category: Tools. Contact email: your own (required by Play).

## 4. App content declarations
| Form | Answer |
|---|---|
| Privacy policy | https://github.com/siddumoni/fake-call-android/blob/main/docs/PRIVACY.md |
| Ads | No ads |
| App access | All functionality available without login |
| Data safety | Collects no data, shares no data |
| Target audience | 18 and over (simplest; not designed for children) |
| Content rating | Complete the questionnaire truthfully; there is no user-shared content |
| Government, financial, health apps | No |
| Full-screen intent | "Optional, off by default. When the user turns it on, a call the user scheduled appears over the lock screen." |

Suggested note to the reviewer: "The user creates and schedules every simulated call on their own phone, to leave uncomfortable situations. No call is placed or received, no personal data is collected, and the app has no network access."

## 5. Test, then release
1. Upload the bundle to **Internal testing** and install it from Play. Repeat the checks in [DEVICE_TESTS.md](DEVICE_TESTS.md); the release build is minified and differs from the debug build.
2. Run the closed test, then apply for production.

## Later updates
Increase `versionCode` and `versionName` in `app/build.gradle.kts`, add a changelog, and push the matching tag. Google Play raises its minimum target API level every year; the app currently targets API 37.

## Sources
- [Testing requirements for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465)
- [Target API level](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Deceptive behaviour](https://support.google.com/googleplay/android-developer/answer/17006354)
- [Impersonation](https://support.google.com/googleplay/android-developer/answer/9888374)
- [Sensitive permissions](https://support.google.com/googleplay/android-developer/answer/16558241)
- [Preview assets](https://support.google.com/googleplay/android-developer/answer/9866151)
