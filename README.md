<p align="center"><img src="fastlane/metadata/android/en-US/images/icon.png" width="112" alt="AlibiCall icon"></p>
<h1 align="center">AlibiCall</h1>
<p align="center">A simulated incoming call, so you can step away from an uncomfortable situation.</p>

> No call is made or received. Nobody is dialled. Everything happens on your phone, and the app has no internet access.

## Screenshots

<table><tr><td align="center"><img src="docs/screenshots/app-home.png" width="200" alt="Home"><br>Home</td><td align="center"><img src="docs/screenshots/app-callers.png" width="200" alt="Callers"><br>Callers</td><td align="center"><img src="docs/screenshots/app-schedules.png" width="200" alt="Schedules"><br>Schedules</td><td align="center"><img src="docs/screenshots/call-style-1-incoming.png" width="200" alt="Incoming call"><br>Incoming call</td></tr></table>

<table><tr><td align="center"><img src="docs/screenshots/app-scenarios.png" width="200" alt="Call scenarios"><br>Call scenarios</td><td align="center"><img src="docs/screenshots/app-repeating.png" width="200" alt="Repeating calls"><br>Repeating calls</td></tr></table>

## Features
- Any caller name, with an optional number label
- Ring after 1 second (default) to 120 minutes, or at a date and time you pick
- Repeating calls on chosen weekdays
- Call scenarios: who rings, when, for how long, and a reminder afterwards
- Start a call without opening the app
- Four call screen designs with working in-call buttons and timer
- Rings and vibrates for 30 seconds (a scenario can set 5–60), also when the phone is locked
- Light, dark and pure black themes
- No ads, accounts or tracking

## Get started
You need Android 15 or later.

1. Install the app. APK files are on the [Releases](https://github.com/siddumoni/alibi-call-android/releases) page.
2. Open it and allow **notifications**.
3. Allow **Alarms & reminders** when asked.
4. Add a caller under **Caller profiles**.
5. Under **Call screen and quick call**, choose the caller, delay and screen design.

## Start a call

| Way | How |
|---|---|
| In the app | **Call screen and quick call** → **Schedule simulated call** |
| Quick Settings | Add the button from the home screen of the app, then swipe down and tap **Call** |
| Home screen | Add the **Call** button, then tap it |
| App icon | Long-press it and choose 10 seconds, 1 minute or 5 minutes |
| Later | **Scheduled simulations** → pick a date and time |

The Quick Settings and home screen buttons use your saved caller and delay.

## Repeating calls
Open **Repeating calls**, add one, then pick the days, the time and a caller or scenario. Examples: every weekday at 5:30 PM, or Monday, Wednesday and Friday at 8 AM.

- **Switch** pauses it. **Skip next** skips one call. **Edit** and **Delete** change or remove it.
- It rings at your phone's local time, also after a restart, a time-zone change or a daylight-saving change.
- A call that could not ring on time (for example, the phone was off) is skipped and shown as **Last missed**.

## Call scenarios
Open **Call scenarios** and add one, then tap **Start** whenever you need it.

| Setting | Example: "Meeting" |
|---|---|
| Caller | Manager |
| Delay | 10 minutes |
| Ring for | 20 seconds |
| End answered call after | 60 seconds (0 = you hang up) |
| Reminder after the call | Optional, with your own text |

The reminder follows a call you answered, declined or missed.

## During a call

| Action | How |
|---|---|
| Answer or decline | Tap a button, or swipe it as the design shows |
| Silence the ringing | Press a volume key on the call screen |
| End the call | Tap the red button |

Mute, Speaker, Hold and Keypad change what is shown on screen. There is no voice on the other end.

For a full-screen call over the lock screen, turn on **Full-screen incoming call**. Otherwise the call arrives as a notification.

## Call screen designs

<table><tr><td align="center"><img src="docs/screenshots/call-style-1-incoming.png" width="200" alt="Style 1"><br>Style 1</td><td align="center"><img src="docs/screenshots/call-style-2-incoming.png" width="200" alt="Style 2"><br>Style 2</td><td align="center"><img src="docs/screenshots/call-style-3-incoming.png" width="200" alt="Style 3"><br>Style 3</td><td align="center"><img src="docs/screenshots/call-style-4-incoming.png" width="200" alt="Style 4"><br>Style 4</td></tr></table>

<table><tr><td align="center"><img src="docs/screenshots/call-style-1-active.png" width="200" alt="Style 1"><br>Style 1</td><td align="center"><img src="docs/screenshots/call-style-2-active.png" width="200" alt="Style 2"><br>Style 2</td><td align="center"><img src="docs/screenshots/call-style-3-active.png" width="200" alt="Style 3"><br>Style 3</td><td align="center"><img src="docs/screenshots/call-style-4-active.png" width="200" alt="Style 4"><br>Style 4</td></tr></table>

These designs are inspired by common phone layouts and differ in details. AlibiCall is not affiliated with or endorsed by Google or any phone maker.

## Troubleshooting

| Problem | Fix |
|---|---|
| The call is late | Allow Alarms & reminders, and set the app to not be battery optimised |
| No call appears | Allow notifications for the app |
| No sound or vibration | Check silent mode and Do Not Disturb |
| A quick button does nothing | Add a caller first, and check both permissions |

## Privacy and responsible use
No personal data is collected. Read the [privacy policy](docs/PRIVACY.md). Do not use the app to impersonate real people, organisations or emergency services.

## For developers

- [Architecture and design](docs/DESIGN.md)
- [Security and privacy](docs/SECURITY.md)
- [Physical-device checklist](docs/DEVICE_TESTS.md)
- [Project status](docs/STATUS.md)
- [Release signing](docs/RELEASING.md)
- [Development and build](docs/DEVELOPMENT.md)
- [Publishing on Google Play](docs/PLAY_STORE.md)
- [Privacy policy](docs/PRIVACY.md)

## License
[MIT](LICENSE)
