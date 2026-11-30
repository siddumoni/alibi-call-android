# AlibiCall design

## Purpose and non-goals

AlibiCall schedules a local, simulated incoming call on the device owner's phone. It does not place calls, spoof cellular caller ID, create call-log entries, or interact with telephony. It is intended as a personal convenience and must not impersonate emergency services, public authorities, banks, government agencies, or real businesses.

## Architecture

Single Android application module. The UI uses Jetpack Compose Material 3 and follows MVVM with unidirectional data flow. UI state is exposed as immutable StateFlow values; actions are sent to ViewModels. Preferences and small records are stored in app-private DataStore. The app does not import images or audio.

The app is offline-only. There is no networking, analytics, crash reporting, advertising, remote configuration, or server component.

## First-run onboarding

On a fresh install, the launcher presents a privacy-first onboarding screen before Home. It explains that the app is offline-only, caller profiles are fictional display details, and the app does not make real calls, spoof caller ID, access contacts or call logs, or impersonate people or organisations. The screen does not request permissions. A single acknowledgement boolean is stored in app-private Preferences DataStore. Home is shown only after the write succeeds; a storage failure is displayed and leaves onboarding visible. The system Back action exits rather than silently bypassing the acknowledgement. The content is regular Compose text and a labelled button so TalkBack can read it.

## Call lifecycle

A scheduled simulation is a local state machine. The persisted model supports SCHEDULED → RINGING → IN_CALL → ENDED, with CANCELLED and TIMED_OUT terminal alternatives. State transitions are action-based and atomically applied by the DataStore repository, so duplicate alarm delivery and illegal transitions are rejected. Notification content uses an explicit immutable PendingIntent to the non-exported call Activity with a strict app URI containing only a validated opaque schedule ID. The Activity reloads schedule state and caller data from app-private storage; it rejects arbitrary schemes, authorities, paths and extras. No external caller text, number, media URI, or timing data is trusted.

Scheduling uses AlarmManager exact alarms only after checking canScheduleExactAlarms(). Permission denial or revocation is an explicit UI state; do not silently downgrade a user-requested exact schedule to an inaccurate one. Approximate schedules use setAndAllowWhileIdle and can be delayed by power management. Re-check permission after returning from system settings and reconcile schedules after boot, app replacement, exact-alarm access grants, manual clock changes and timezone changes. Persisted triggers are absolute epoch instants resolved from the selected local date/time at creation; timezone changes update the displayed local time without reinterpreting that instant. If a clock jump makes a schedule overdue but it remains inside its delivery grace window, re-arm it for immediate delivery without changing the persisted trigger. Expired pending schedules are closed. The ring timeout (30 seconds, or the scenario value) is scheduled (exactly when access allows) with ELAPSED_REALTIME_WAKEUP using a wall-clock deadline converted to elapsed time at registration, so subsequent clock changes do not shift the duration. Reconciliation does not expire RINGING records based on their original schedule time; reboot recovery closes interrupted ringing/answered records. Persist the schedule before setting the alarm and make receiver handling idempotent.

### Presentation (owner decisions, 2026-11-28)

The goal is a call that looks natural to someone nearby, so the user can leave an uncomfortable situation. Call screens and the notification carry no simulation label; setup screens say that every call is simulated. The notification shows the caller name and "Incoming call", is public on the lock screen, uses the call category and the versioned v3 channel (now named "Incoming calls") with a looping ringtone and vibration. Android shows the app name, AlibiCall, in notification headers, settings and recent apps; a third-party app cannot use a different name in notifications.

By default the call is a notification with Answer and Decline. If the user opts in and Android allows it, it uses the system call style with a full-screen intent, which opens the call screen when the phone is locked or idle; while the phone is in use Android shows a heads-up notification.

`CallActivity` renders four styles drawn from scratch, with no maker logos, shown to users as Style 1–4. Internally they follow the layouts of Google Phone (1), OnePlus (2), Samsung (3) and Redmi (4) phones. They are approximations and are not verified against a physical device. Mute, Speaker and Hold change on-screen state only; the keypad plays tones; Add call and Video call are shown disabled; the proximity sensor turns the screen off; Back does not hang up; volume keys silence ringing.

### In-app quick call

`QuickCallTrigger` serves the Call settings button, the Quick Settings tile, the home screen widget and the dynamic app shortcuts. It creates a normal persisted schedule and hands delivery to the same AlarmManager, notification and state-transition pipeline as other schedules. It requires exact-alarm access and reports what is missing instead of falling back to an approximate alarm. Repeated taps do not stack calls. Android postpones alarms less than five seconds ahead, so shorter delays are also timed in the app process, with the alarm as backup; delivery is idempotent. It does not inspect hardware keys or use an AccessibilityService. The widget and shortcuts enter through a non-exported activity; the tile service is exported behind the system-only BIND_QUICK_SETTINGS_TILE permission.

Exact delivery uses setAlarmClock, which is delivered on time in Doze; Android shows its alarm icon while one is pending. The editor selects Exact by default. RingVibrator plays a finite ringtone-usage waveform for the ring duration because some devices play a notification channel vibration only once; the channel itself does not vibrate.

## Audio decision

Prefer notification-channel-owned system ringtone playback to avoid starting an independent audio player from the background. Android notification channel sound is immutable after channel creation: ringtone choice must be designed around channel identity/versioning and user control in system settings. The platform may not be able to read an arbitrary SAF content URI as a notification-channel sound; validate this on the target API and OEM, and use only a documented, secure approach if custom ringtone support is proven. Never add broad storage permissions or export an unprotected receiver to solve URI access.

Do not run a second player while the notification channel is ringing. In-call voice clips, if implemented, must be explicitly started by a user action while a visible Activity is active, must stop on lifecycle exit, End, timeout, dismiss or process cleanup, and must not be used to simulate a real conversation deceptively. Avoid a foreground service unless the chosen feature has a demonstrable valid service type and Android 17 lifecycle exemption. Audio hardening strict mode removes the alarm-stream exemption and should be documented as a stricter test than default behaviour.

## Caller profiles and preview

Caller profiles are stored as a string set in app-private Preferences DataStore. Each record has a UUID, a display name and an optional number label. Names are free text (owner decision), trimmed and limited to 40 characters; number labels are limited to 24 characters and accept only simple phone-display characters. The number label is never used for dialing. A URL-safe Base64 codec protects delimiters in stored text, and malformed entries are ignored when reading. Preview opens the selected call screen without creating a schedule, notification or ringtone.

## Theme and UI

Theme preferences are Follow system, Light and Dark, plus independent Pure black (AMOLED) and Dynamic colour toggles. Persist preferences and apply app-level night mode early enough to avoid a cold-start flash. UI colours must be obtained from the central theme. Respect font scaling, TalkBack, 48 dp touch targets, reduced motion, predictive back, and edge-to-edge in every screen.

## Permissions

The scheduled delivery implementation declares POST_NOTIFICATIONS and SCHEDULE_EXACT_ALARM. Notification permission is requested in context before a schedule is saved; denial blocks a schedule requiring a visible notification. Exact alarm access is user-managed via Alarms & reminders and is requested only when the user selects Exact; switching to Approximate is an explicit user choice. USE_FULL_SCREEN_INTENT is used only after the user opts in (see Presentation). RECEIVE_BOOT_COMPLETED may be added only together with tested reboot recovery. Foreground-service permissions are not approved by default; require documented implementation need and API-level analysis first. CI must inspect the merged manifest, not only the source manifest, and compare all permissions with a reviewed allowlist.

## Threat model

Assets: caller preset data, schedule timing, and control over the simulated call display.

Trust boundaries: external intents, notifications, OS settings, reboot broadcasts, and downloaded dependencies/build actions.

Threats and mitigations:
- Forged or stale intents: explicit intents, immutable PendingIntents, opaque IDs, private state lookup, strict state and time validation.
- Component abuse: non-exported components by default; exported launcher only; no exported receivers/services unless a platform entry point requires it.
- Data leakage: app-private storage, backup/device transfer disabled, no network stack permission, no sensitive logs.
- Dependency compromise: dependency locking/verification, Dependabot, CodeQL, secret scanning and pinned CI action SHAs.
- Confusing simulation with reality: simulation wording in setup screens and documentation; no label during calls by owner decision; no telephony integration.

## Known platform risks

Android 17 background audio hardening may silently reject audio operations outside a valid lifecycle. Exact alarm exemption applies only under documented conditions and does not survive strict hardening test mode. Full-screen intent availability depends on system approval. OEM battery and auto-launch policies may delay or suppress alarms/notifications. Notification channel sound is user-controlled and immutable after channel creation. These behaviours require physical-device validation.

ColorOS-specific setting names and paths have not yet been confirmed on the target device. Verify before documenting a precise menu path; otherwise mark it unverified in DEVICE_TESTS.md.


## Theme system (PR 2)

Theme preferences are stored in Preferences DataStore as an appearance enum (`follow_system`, `light`, `dark`) plus independent `pure_black` and `dynamic_color` booleans. The default is Follow system, Pure black off, Dynamic colour on. Unknown persisted appearance values fall back to Follow system.

The Application reads the persisted theme before the first Activity starts and calls `UiModeManager.setApplicationNightMode` so Android can select the matching day/night resource variant before drawing the splash screen. Light and Dark map to the explicit package night modes; Follow system uses the package's undefined/automatic mode so the device configuration remains the source of truth. Compose independently observes `isSystemInDarkTheme()` while Follow system is selected, so later system changes are applied live. This behaviour must be verified on the API 37 emulator and target ColorOS device.

The Compose theme owns the static Light, Dark and Pure Black palettes. Android Dynamic colour is used only on API 31+ when enabled; Pure Black takes precedence over Dynamic colour when Dark appearance is active. Text roles are checked at runtime against a 4.5:1 contrast threshold and choose the higher-contrast black or white fallback when the preferred text colour does not meet it. Automated tests exercise the static palette roles. Dynamic colour relies on Android's system-generated accessible tonal palettes.

The launcher Activity uses edge-to-edge window handling. Day/night window resources set matching status-bar icon contrast and splash backgrounds. The light splash resource uses the light surface; the night splash resource uses black to ensure a dark or AMOLED preference never starts with a white frame. The Compose surfaces then take over using the selected palette.

Theme changes update Compose state immediately, update the application night mode, and persist the selection. DataStore read failures fall back to the documented defaults; write failures are displayed in the settings screen rather than silently claimed as saved. Theme state is passed down as immutable data and actions flow back to the ViewModel.

The screenshot smoke suite captures both the Home and Appearance screens in Light, Dark and Pure Black mode. The suite validates successful rendering and non-empty capture dimensions; it is not a pixel-perfect golden-image comparison. Physical OnePlus/ColorOS splash, system-bar, wallpaper colour and live system-theme behaviour remains a device test.

## Scenarios and repeating calls

A scenario (private DataStore `routines`) holds a caller, delay, ring time, optional automatic end and optional follow-up reminder. A scheduled call refers to it by ID; if the scenario is deleted, standard behaviour applies.

A repeating call stores weekdays and a wall-clock time. `RecurrenceCoordinator` keeps exactly one pending exact schedule per enabled rule and rebuilds it after edits, delivery, restart, app update, clock or time-zone changes and app resume. Times follow the current time zone. A time skipped by daylight saving rings after the gap; a repeated time rings once. Each date is handled at most once. Overdue occurrences are recorded as missed and not rung late.

Reminders are stored until shown and re-armed after restart; one overdue by more than a day is dropped. The automatic end is timed by the open call screen.
