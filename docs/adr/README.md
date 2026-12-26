# Decision records

Why the app is built the way it is, one page for each decision. The details of the parts are in [ENGINEERING.md](../ENGINEERING.md).

A decision that changes gets a new page. The old one stays, and its status names the new one.

| # | Decision | Status |
|---|---|---|
| 1 | [Kotlin Multiplatform, not React Native or Flutter](0001-kotlin-multiplatform.md) | Accepted by the owner |
| 2 | [Supabase for login and sync](0002-supabase.md) | Accepted by the owner |
| 3 | [Package id `io.github.ezio4518.questline`](0003-package-id.md) | Accepted by the owner |
| 4 | [Room 3 as the database on the phone](0004-room-3.md) | Accepted by the owner |
| 5 | [A ViewModel for each screen, and one door for changes](0005-one-way-flow.md) | In use, open for a veto |
| 6 | [What happened is told on a SharedFlow](0006-results-as-a-flow.md) | In use, open for a veto |
| 7 | [Navigation 3 for the screens](0007-navigation-3.md) | In use, open for a veto |
| 8 | [A tap on a task in the panel opens the app](0008-panel-opens-the-app.md) | In use, open for a veto |
| 9 | [The edge panel is off until the user turns it on](0009-panel-off-at-first.md) | In use, open for a veto |
| 10 | [No "hide in chosen apps" for the handle](0010-no-hide-in-chosen-apps.md) | In use, open for a veto |
| 11 | [Notifications go through a port](0011-notifier-port.md) | In use, open for a veto |
| 12 | [One alarm for whatever comes next](0012-one-alarm.md) | In use, open for a veto |
| 13 | [`SCHEDULE_EXACT_ALARM`, which the user gives](0013-exact-alarm-permission.md) | In use, open for a veto |
| 14 | [The speed test runs by hand, and there is no LeakCanary](0014-speed-test-by-hand.md) | In use, open for a veto |
| 15 | [Crashlytics for crashes, PostHog for events](0015-crash-reports.md) | Accepted by the owner |
| 16 | [The phone's own calendar, not the Google Calendar API](0016-phone-calendar.md) | Accepted by the owner |
| 17 | [Sync works like a git push](0017-sync.md) | In use, open for a veto |
| 18 | [The first start asks for nothing that the user can't skip](0018-onboarding.md) | In use, open for a veto |
| 19 | [No Maestro, and no feature flags yet](0019-no-maestro.md) | In use, open for a veto |
