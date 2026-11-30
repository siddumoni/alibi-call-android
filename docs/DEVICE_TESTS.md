# Physical device validation checklist

Scope: Android 15 (API 35) and later phones from any manufacturer. Record the device model and OS build for every result. No physical device has been tested.

The development environment cannot validate this physical device. Mark each item only after a real test and record app version, OS build, date and outcome. Do not infer an outcome from emulator tests.

## First-run onboarding

- [ ] Fresh install opens the privacy explanation before Home.
- [ ] Offline-only, fictional-profile and no-real-calls statements are readable with TalkBack.
- [ ] Continue advances only after the local acknowledgement is saved.
- [ ] A storage failure keeps onboarding visible and displays an error.
- [ ] System Back exits onboarding instead of opening Home.
- [ ] Force-stop and relaunch after acknowledgement opens Home without repeating onboarding.
- [ ] Onboarding does not request notification, alarm, contacts, telephony or other permissions.

## Automated emulator coverage

CI runs emulator instrumentation on API 35, 36 and 37. Every job must pass before merging. Emulator coverage is not physical OEM evidence.

## Before testing

- Install the debug APK from the CI artifact.
- Record the device model, Android build fingerprint and OEM software version.
- Grant notification permission and exact-alarm access only when prompted by the app.
- Note which Phone app is the default (Google Phone or OnePlus Dialer) and keep a screenshot of its real incoming and in-call screens for comparison.

## Call delivery

- [ ] Device locked: schedule a call; verify notification/call presentation and actions.
- [ ] Device unlocked with another app in foreground: verify the heads-up notification.
- [ ] Full-screen off: no full-screen takeover. Full-screen on: locked and screen-off phone shows the call screen; permission revoked falls back to the notification.
- [ ] Call screen: swipe/tap Answer and Decline in both styles; Mute, Keypad, Speaker, Hold, End; volume key silences; proximity sensor blanks the screen; compare with the real Phone app.

## In-app quick call

- [ ] Choose a caller profile and a delay, then tap Schedule simulated call; verify the call is delivered with the selected caller after the saved delay.
- [ ] Schedule a call 5 and 30 minutes ahead, lock the phone and leave it untouched; verify it rings on time with sound and vibration.
- [ ] Verify vibration continues for the full 30 seconds in ring and vibrate modes, stops on answer/decline, and stays off in silent mode and Do Not Disturb.
- [ ] Start a call from the Quick Settings tile (locked and unlocked), the home screen widget and each long-press shortcut without opening the app.
- [ ] With a new install, verify the delay defaults to 1 second and a quick call rings after about 1 second, not 5.
- [ ] For each of the four call designs, answer and decline by tap and by swipe, then use the in-call buttons.
- [ ] Open About and privacy; verify the version and text.
- [ ] Repeating call two minutes ahead with the phone locked: it rings, and the card then shows the next day.
- [ ] Repeating call with the phone off at its time: after restart it is shown as missed and does not ring late.
- [ ] Change the time zone: the next repeating call stays at the same local time.
- [ ] Scenario with 20 seconds ring, 60 seconds call and a 1-minute reminder: check ring length, automatic end (earpiece and speaker) and the reminder.
- [ ] Check App info and the notification header both read AlibiCall, the launcher shows AlibiCall with the new icon, and screen transitions follow the system animation setting.
- [ ] Verify the action is unavailable until a caller profile and notification permission are available.
- [ ] Tap again while a call is already scheduled, ringing or in progress; verify a duplicate is not created and the existing call is left unchanged.
- [ ] Verify the schedule appears in the Schedules screen and can be cancelled or deleted there.
- [ ] Test short and long delays, including 1 s, 10 s, 2 min and 30 min; record whether exact-alarm access is granted and any OS delivery delay.
- [ ] Screen off: verify schedule delivery.
- [ ] App open: verify delivery.
- [ ] App swiped away: verify delivery.
- [ ] App process killed: verify delivery and recovery.
- [ ] Reboot with a pending schedule: verify only valid future calls are restored.
- [ ] Change the system clock forward across a pending trigger: verify an overdue schedule inside its grace window is delivered once and an older expired schedule is closed.
- [ ] Change the system clock backward: verify the original absolute trigger instant is re-armed and no duplicate appears.
- [ ] Change the device timezone: verify the saved absolute trigger instant is preserved and its displayed local time updates.
- [ ] Cancel before trigger: verify no call notification appears.
- [ ] Edit a pending schedule; verify its original trigger is replaced and no duplicate is delivered.
- [ ] Delete a pending schedule immediately before trigger; verify cancellation wins or active delivery is protected (never stale/duplicate UI).
- [ ] Tap the notification; verify it opens only the persisted schedule and fictional profile in the app.
- [ ] Answer and Decline from the notification (app closed, backgrounded and device locked), swipe the notification away, and End inside the app; verify state transitions and timeout cancellation.
- [ ] Ring timeout: verify notification is removed and state becomes TimedOut after 30 seconds, regardless of manual clock changes.
- [ ] While ringing, change the system clock forward/backward and timezone; verify the timeout remains duration-based and does not end early or extend indefinitely.

## Audio and interruption modes

- [ ] Normal ringtone profile: tone and vibration repeat, and stop on Answer, Decline, swipe, opening the shade and timeout.
- [ ] Upgrade from an earlier build with the channel muted; verify it stays muted.
- [ ] Silent mode.
- [ ] Vibrate mode.
- [ ] Do Not Disturb with relevant system policy.
- [ ] Battery saver.
- [ ] Bluetooth headset connected.
- [ ] Volume changed during notification.
- [ ] Notification channel sound disabled by user.
- [ ] Notification channel vibration pattern enabled/disabled in Android settings.
- [ ] Use the in-app sound/vibration settings link and verify it opens the channel or app-notification fallback.
- [ ] Confirm no duplicate ringing.
- [ ] Run strict audio test: `adb shell cmd audio set-enable-hardening throw`; capture logs and verify expected failures are handled. This mode is stricter than default and removes the exact-alarm audio exemption.
- [ ] Restore default audio hardening after the test.

## Permission failure and revocation

- [ ] Notifications denied when creating a schedule; verify schedule is not silently created without delivery.
- [ ] Notifications revoked from system settings after a schedule exists; verify no Activity is launched from background and state is recorded safely.
- [ ] Exact alarm access denied; exact schedule is blocked with clear explanation.
- [ ] Exact alarm access revoked while a schedule exists; verify exact mode is not downgraded silently.
- [ ] Approximate schedule remains available without exact-alarm special access.
- [ ] Verify the heads-up / lock-screen notification fallback while full-screen is off.
- [ ] Return from settings and confirm permission-health state refreshes.

## Themes and accessibility

For Follow system, Light, Dark, and each supported combination of Pure black and Dynamic colour:
- [ ] Cold start and splash screen.
- [ ] Warm start.
- [ ] Main screen, settings, dialogs, menus, bottom sheets and date/time picker.
- [ ] Incoming-call screen and in-call screen.
- [ ] Status bar and navigation bar.
- [ ] Notification and quick settings tile (when implemented).
- [ ] Change system theme while app remains open.
- [ ] Change app theme while navigating; verify screen state is retained.
- [ ] Font scaling at 200%.
- [ ] TalkBack labels and traversal.
- [ ] Touch targets are at least 48 dp.
- [ ] Reduced motion preference.
- [ ] Predictive back and edge-to-edge.

## OEM reliability settings

The names and exact paths of OEM battery optimisation, auto-launch, lock-screen notification and pop-up permissions are not independently verified yet. Capture the displayed labels on each tested handset before adding exact instructions here.

- [ ] Battery optimisation state recorded.
- [ ] Auto-launch/background launch state recorded, if present.
- [ ] Lock-screen notifications state recorded.
- [ ] Pop-up/full-screen display setting state recorded, if present.
