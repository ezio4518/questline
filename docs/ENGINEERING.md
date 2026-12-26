# Questline — Engineering Requirements & Architecture (V1)

> Companion to the product spec (`CLAUDE.md`). Product spec wins on behaviour; this doc owns *how*.
> Status: stack decisions locked with owner, 26 Oct 2026 (backend=Supabase, DB=Room, iOS UI=Compose Multiplatform, observability=Crashlytics+PostHog+Clarity, ₹0 budget). Library versions marked (verify) should be re-checked at project setup.

---

## 0. Engineering constraints derived from the product spec

| # | Constraint | Source | Engineering consequence |
|---|---|---|---|
| E1 | Panel opens **<200 ms** on 2024 mid-range (6 GB) | §7 AC | Panel reads **local DB only**, same process, pre-warmed; zero network on open |
| E2 | Fully useful with **zero integrations / offline** | §3 principle 5 | Local-first; sync and calendar are additive layers |
| E3 | Rollover runs at day boundary **with app closed** | §6 F5 AC | Exact alarms + idempotent rollover job; must also run lazily on next open (catch-up for missed alarms) |
| E4 | Cross-platform core, Android-lead, iOS V1.5 | §14a | KMP shared core; platform code only for surfaces |
| E5 | No Accessibility service | §2 rejected | Overlay permission only; accept its detection limits (see §5.6) |
| E6 | Solo dev, personal project | §0 | Zero-ops backend, free tiers, boring tech, few moving parts |
| E9 | **₹0 recurring budget** — free tiers / open source only (owner, 26 Oct) | owner | Paid tools (e.g. Datadog) excluded; prefer open source with self-host escape. Only unavoidable costs: Play Console $25 one-time; Apple Developer $99/yr deferred to V1.5 |
| E7 | Titles/notes/calendar content never leave device for analytics | §10 | Event-name allowlist; property schema linted in code review |
| E8 | Restore on new phone: tasks, settings, push history | §6 F11 AC | Cloud sync is V1 scope, not V2 (reinforced by iOS in §14a) |

---

## 1. Stack — decision table

| Area | Choice | Why (one line) | Rejected |
|---|---|---|---|
| Language | Kotlin everywhere; Swift only for iOS widgets/Live Activities | One language for core + lead platform; Apple mandates Swift for WidgetKit | Flutter/Dart, RN (native panel anyway; abandons Compose direction) |
| Shared core | **Kotlin Multiplatform** | Rules/data/sync shared Android↔iOS with native interop | Shared-nothing twin apps |
| UI | **Jetpack Compose** (Android) / **Compose Multiplatform** (iOS app screens, V1.5) | §11 rule 5: surfaces share components; one row composable serves app + panel + (later) iOS | XML views, SwiftUI for main screens |
| Design system | Material 3 + Material You dynamic color (API 31+), brand fallback | §8 | Custom DS from scratch |
| Local DB | **Room 3** (`androidx.room3`; Room 2 is deprecated) | Source of truth; KMP-ready; best Android tooling | SQLDelight (fine too — fallback if Room-KMP irritates) |
| Prefs | DataStore (KMP) | Settings + wording mode + day boundary | SharedPreferences |
| Navigation | Navigation 3 (JetBrains' multiplatform build) | The open screens are a plain list that we own; each tab keeps its state | Navigation 2 (routes as strings, the list is hidden inside) |
| Drag to re-rank | `sh.calvin.reorderable` | Rows that move while the finger does, and a list that scrolls at its edges | Our own on `detectDragGesturesAfterLongPress` (a lot of code for the same) |
| Time | kotlinx-datetime | All day-boundary/TZ math in shared, testable code | java.time directly in shared code |
| Networking | Ktor client | KMP-native; for the sync | Retrofit (Android-only) |
| DI | Koin (or manual DI in core) | Lightweight, KMP-compatible | Hilt (Android-only, blocks shared modules) |
| Background work | WorkManager (sync, watchdog) + AlarmManager `setExactAndAllowWhileIdle` (reminders, day boundary) | E3; exact alarms permission already in onboarding | Only WorkManager (not exact enough for reminders) |
| Auth | **Supabase Auth** — Google provider (V1) + Apple provider (V1.5) | Free (50k MAU), both providers, pairs with the backend | Firebase Auth (equally capable; lost with the backend), hand-rolled OAuth |
| Sync backend | **Supabase** (Postgres) over plain HTTP with Ktor, behind our own `SyncClient` interface. The app needs six requests, and `supabase-kt` 4 is an alpha | **Owner's call, 26 Oct**: real SQL (owner is a Postgres backend dev), open source + self-host escape (E9), free tier fits indie scale. We build our own sync engine regardless (Room is truth), which neutralizes Firestore's offline-SDK advantage | Firebase/Firestore (never pauses, most battle-tested — the "boring" alt), custom Ktor server (ops burden), Drive-backup-only (no real sync) |
| | ↳ Free-tier pause mitigation | Supabase free projects pause after ~7 idle days → daily keep-alive ping via GitHub Actions cron until real traffic exists | — |
| Calendar | The calendar store of Android, behind the port `PhoneCalendar` | One permission, no login, no review by Google, works offline ([decision 16](adr/0016-phone-calendar.md)) | Google Calendar REST v3 (second login, OAuth review, a company can forbid it) |
| Ranking | Fractional indexing (LexoRank-style string keys) | Drag = 1 row update, syncs without reindex storms | Integer positions |
| Analytics | **PostHog** (free tier ~1M events/mo) | Real funnels/retention for §10 dashboards (activation, ghost rate, panel share); open source, self-hostable (E9); opt-out toggle | Firebase Analytics (marketing-style dashboards; §10 questions need BigQuery export + hand-written SQL) |
| Session replay | **Microsoft Clarity** (Android SDK, fully free) | Only unlimited-free replay; text masking ON everywhere (§10: titles never leave device) | UXCam/Smartlook/Sentry/PostHog replay (caps or cost) |
| Crash | Firebase Crashlytics | Free with **no caps**; release gate is crash-free 99.5% | Sentry (free tier ~5k errors/mo — one crash-loop exhausts it) |
| CI/CD | GitHub Actions → Gradle Play Publisher (internal track) | Solo-dev automation; artifacts on every main build | Bitrise, manual uploads |
| Lint/format | ktlint + detekt + Compose rules | Boring consistency | — |

### Considered & rejected: React Native (decided 26 Oct 2026, owner-confirmed "Kotlin final")

Market-checked before deciding: RN holds ~35–42% of cross-platform apps but Flutter leads the category, and KMP is the fastest-growing option (≈7%→23% in 18 months; Netflix/McDonald's/Cash App in production). Compose Multiplatform iOS is stable since 1.8.0 (May 2025). RN is *achievable* for Questline — nothing hard-blocks — but the effort lands wrong:

- The differentiating ~60% (overlay panel + foreground service, exact alarms/rollover, widgets, Live Activities) is native Kotlin/Swift in every stack; RN only adds a JS bridge between us and that code.
- An RN-rendered panel needs the JS engine resident inside the always-on service — RAM/battery cost on the 6 GB target devices and JS warm-up against the <200 ms open budget (E1).
- RN's payoff (skip learning Kotlin) solves a problem the owner doesn't have (Kotlin backend dev); KMP instead lets shared Kotlin reach a future Ktor backend.

---

## 2. Module map (Gradle, KMP)

```
questline/
├── core/
│   ├── model      # pure data classes: Task, Tier, PushEvent, EventItem, Settings
│   ├── rules      # THE product: escalation, rollover, catch-up, streaks,
│   │              # free-time calc, Main Quest cap, quick-add parser. Pure Kotlin, no deps.
│   ├── data       # Room DB, DAOs, repositories, DataStore
│   ├── sync       # pull, merge by field, push; ports for the server and for the phone's rows
│   ├── analytics  # events from what the rules decided, never with text; port for the vendor
│   ├── logging    # Logger interface; androidApp binds the implementation
│   ├── notices    # says what is due and sets the one alarm; ports for the phone
│   ├── testing    # repository without a database, clock that a test moves; only for tests
│   └── words      # copy keys → Gen Z / Classic strings (one map per mode per locale)
├── feature/       # shared Compose UI (screens + components)
│   ├── components # TaskRow, TierList, ProgressRing, QuickAdd, sheets — shared app↔panel
│   ├── prompts    # what happens to a task and is said about it, for the app and the panel:
│   │              # Undo bar, push confirm, Final Boss, calendar
│   ├── shell      # tabs and navigation
│   ├── panel      # what the edge panel shows; androidPanel owns its window
│   ├── details    # everything about one task, above the tabs
│   ├── today / vault / upcoming / rituals / onboarding / settings
├── androidApp/    # activity, DI wiring
├── androidPanel/  # overlay service, handle window, panel window, panel health
├── androidSystem/ # alarms, notifications, boot receiver, share-to-app, backup hooks
└── iosApp/        # V1.5: CMP shell + Swift widgets/Live Activities target
```

Dependency rule: `rules` depends on `model` only. Surfaces never import `data` directly — repositories only. The §11 layer model (Data/Rules/Words/Surfaces) is enforced by module boundaries, not convention.

### Draft schema (Room)

```
Task(id PK, title, notes?, tier, rank TEXT, plannedDate, dueDate?, reminderAt?,
     estimateMin?, repeatRule?, pushCount, status, outcome?, linkedEventId?,
     source, sourceId?, createdAt, updatedAt, completedAt?, deletedAt?)   -- tombstone
PushEvent(id PK, taskId FK, at, fromDate, toDate, auto BOOLEAN)           -- push history
ChecklistItem(id PK, taskId FK, title, done, rank)
```

`tier ∈ {MAIN, SIDE, BONUS}`. Priority = (tier, rank). Bonus never escalates (`rules` refuses to increment pushCount for BONUS; untouched 3 days → Vault, per spec §5).

---

## 3. Rules engine (`core/rules`) — the most-tested code in the repo

Pure functions, no clock/DB access (both injected): `rollover(tasks, now, boundary)`, `push(task, now)`, `catchUp(tasks, missedDays)`, `streak(history)`, `freeTime(events, wake, sleep)`, `parseQuickAdd(text, locale)`.

- Table-driven tests mirror the spec tables 1:1 (§5 push matrix, §6 F3 parser grammar, catch-up single-escalation rule, recurring-never-escalates, Bonus freeze rule).
- Rollover is **idempotent and keyed by date**: `lastRolloverDate` guard, so alarm + lazy-on-open + sync races can't double-escalate (risk #7).
- All "today" logic uses user boundary + phone TZ (risk #9); DST/TZ-change test fixtures required.

---

## 4. Panel (androidPanel) — the hard part

### 4.1 Architecture
- **Foreground service** (`specialUse` FGS type, verify policy) owning two overlay windows (`TYPE_APPLICATION_OVERLAY`):
  1. **Handle window** — few-dp always-on strip; the only touchable region; moves/resizes per settings.
  2. **Panel window** — added and **pre-composed** at service start, then hidden with `GONE`, so open = show + animate, not inflate.
- Panel hosts a `ComposeView` (needs Lifecycle/SavedStateRegistry owner shims — known pattern). Renders the same `TaskRow`/`TierList` composables as the app. Sheets and dialogs need an activity, so the panel draws the questions inside itself; menus work.

### 4.2 Hitting <200 ms (E1)
- The panel is composed once, when the service starts, and then only hidden. Opening it makes its window visible and touches neither the disk nor the network.
- `benchmark` pulls the panel out by its handle and measures `panel_first_frame`, from the first touch that shows the window to its first frame. Budget: 120 ms p50 / 200 ms p90 on a Pixel-a-class device. Run it with `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest`.
- `./gradlew :androidApp:generateReleaseBaselineProfile` writes the Baseline Profile again. Do it before a release, and after a big change to the start of the app or to the panel.
- It is not in CI. The numbers of an emulator on a shared machine jump too much to stop a PR with.
- A finished task stays in the database for good, so `tasksInUse` leaves out what was closed before the last rollover. Reading then costs the same after years.

### 4.3 Gesture
- The handle's strip is excluded from the Back gesture (`systemGestureExclusionRects`, Android 10+).
- Handle intercepts touch; swipe must travel 24 dp inward to commit (else pass through / fling ignored) per §7.
- Panel follows finger during drag (window translate), release animates 250 ms.
- Config guard: handle placement clamped to 15–85 % vertical (keeps out of back-gesture corners).

### 4.4 Survival (risk #4)
- `START_STICKY`, and `PanelStarter` for `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED`.
- `PanelCheck` (WorkManager, every 15 min): starts a missing service again. When Android refuses that, the next start of the app does it.
- `PanelLife` keeps a mark on disk while the panel runs. A mark that is still there at the next start means that the phone ended it. A restart of the phone, an update and a crash are told apart from that.
- Every problem is a `panel_health_issue(reason, device_brand)`. Today shows a line only when the user has to act: no permission, or the panel came back only because the app was opened.
- Panel health in Settings shows the battery limit and the steps for the brand (`PhoneBrand`, `PanelTexts.batterySteps`), and opens the app's page. The steps still need a look on real phones.

### 4.5 Hide-in rules — honest limits without Accessibility (E5)
- Keyboard open: the handle's window reads `ime()` visibility (API 30+). Android only sends it to a window with `FLAG_ALT_FOCUSABLE_IM`, and that flag also puts the keyboard above the popups of the app in use (spelling, cursor handle). So the flag is only there while the keyboard is closed. While it is open, `KeyboardWatch` asks `currentWindowMetrics` every 300 ms until it is gone. Tried on Android 17; Xiaomi and Samsung still to be tried.
- Full-screen app: the same insets say whether the status bar is there (API 30+). Below Android 11 the handle always stays. Chosen apps would need the UsageStats permission, so they are not in V1 so far.

### 4.6 Share-to-app
```
Chrome, WhatsApp ─ share ─► ShareActivity ─► readShared() ─► quick-add sheet ─► Quests ─► back in that app
                            (see-through)    title + notes    the user can edit
```

- `readShared` (`core/rules`) takes the subject as the title and the text as the notes. Without a subject, the title is the first line without its link, or the name of the site.
- No word of a shared text is taken for a day or a tier (`QuickAddInput.plain`), or "Sale tomorrow!" would become a Main Quest for tomorrow. What the user types after it counts as always.
- Any app can send anything here, so the text is cut to the limits of a task, and control characters go. The server would refuse them, and the whole backup with them.

---

## 5. Sync & auth

- **Local-first**: Room is truth; UI never waits on network. Sync engine ships V1 (E8).
- **Model**: works like a git push ([decision 17](adr/0017-sync.md)). The phone pulls, merges by field against the last synced row, and pushes. The server refuses a push from a phone that is behind. Deletes are tombstones; `PushEvent` log is append-only (push history must survive restore per §6 F11 AC).
- **What syncs**: tasks, checklist, push events, closed days, settings. **What never syncs**: calendar events, which calendars are shown, whether the panel is on, and whether usage is shared. The text of a deleted task is removed from the server. The empty row stays for good ([decision 17](adr/0017-sync.md)).
- **What is a change**: a row that differs from `sync_base`, its last synced version. No clock and no list of changes is needed for that.
- **Who wins when both phones changed one field**: the later change by the user. A rollover doesn't count as one, so a phone that wakes up late never takes a decision back. For settings, the server wins.
- **A row that this app can't read** (from a newer version) stops the sync with "update the app". Nothing is lost on either side.
- **Server schema** (`supabase/migrations`): `sync_row` holds one JSON body for each task, checklist item, push, day and the settings, `sync_head` counts the pushes of a user. Row Level Security `user_id = auth.uid()` so each user can only ever read/write their own rows — enforced by the DB itself, not app code.
- **Auth**: Credential Manager (Android) → Supabase Auth Google provider. V1.5 adds Apple provider + account linking. Calendar scope is a *separate* incremental OAuth consent at the connect step (spec §6 F1), tokens in Android Keystore-backed storage.
- **When it syncs**: when the app opens (the day waits for it at most 3 seconds), 5 seconds after a change (`SoonSync`, waits for a network), and every 6 hours (`RegularSync`), so that reminders fit even when nobody opens the app.
- **The login on the phone** (`account.xml`): in the app's own folder, not in the backup of the phone, and never in a log. The access token lasts an hour. `Account` renews it, one call at a time, because the server ends a login whose refresh token is used twice.
- **Sign-in**: Google's own sheet (Credential Manager) gives a token, and Supabase checks it. Google gets the hash of a random number and Supabase the number itself, so a stolen token is no use alone.
- **Sign-out** asks whether the tasks stay on this phone. They are removed only after a backup that worked. **Delete account** removes the login and all rows on the server, and the tasks on the phone stay.
- **A new phone** goes on with the last day of the backup. The days since then are closed, and Catch-up comes as after a break.
- **When the server ends the login**, the app says so and keeps all tasks. Without a network it stays signed in.
- **Free-tier keep-alive**: `keep-server-awake.yml` calls `ping()` once a day from GitHub Actions, until real traffic exists (Supabase free projects pause after ~7 idle days; local app keeps working — only sync fails while paused). GitHub stops a schedule after 60 days without a commit in the repo and sends a mail about it, so the workflow then has to be turned on again.
- Export: Settings → Data writes a CSV of the tasks (for a spreadsheet) or a JSON of every row that a backup has. The system screen asks where the file goes, so the app has no storage permission. The JSON uses the row format of the sync, and `format` goes up when an old reader would misread it.
- Delete account: Supabase purge (cascade delete by user_id) + local wipe + sign-out, typed confirmation (spec §6 F11).

## 6. Calendar

```
Google's app, Outlook, ... ─► Android's calendar store ─► PhoneCalendar ─► CalendarFeed ─► Today, panel, Settings
                                       └── "something changed" ──────────────────┘
```

- `PhoneCalendar` (`core/data`) is the port. `CalendarOnPhone` (`androidSystem`) reads Android's store with `READ_CALENDAR`.
- `CalendarFeed` holds the events from yesterday to 9 days ahead. It reads again when the store changes, on every return to the app, and once an hour.
- The rules for Up Next, all-day events and free time are in `core/rules`, and know nothing of Android.
- **A calendar that can't be read never looks like a free day.** `CalendarSnapshot` is `Off`, `Reading`, `Broken` (no permission, or no calendar on the phone) or `Connected`, and only `Connected` gives a free time.
- The user picks the calendars. At first it is the main one of each account.
- Lock in and Upcoming list the events of a day (`eventsOn`). They have no card and no checkbox, so nobody takes one for a task.
- An event becomes a task only by the user's own tap. "Add prep task" makes a main task on the day of the event, with its id in `linkedEventId`.
- "Turn into task?" stands at an event that `soundsLikeTask()`: nobody else is invited, and the title starts with pay, call, submit, buy or book. After any answer the id of the event is in `CalendarSettings.asked`, so nobody is asked twice.
- Events are not stored, not synced and not in any log or analytics event.

## 7. Notifications & day lifecycle plumbing

- Channels per type (7 from §9) → per-type toggles map to channels; 6/day ceiling + 5-min grouping enforced in `rules` before posting.
- Reminders + day-boundary rollover: exact alarms; reschedule on boot/TZ change/settings change.
- `rules.agenda(state, now, calendar)` lists every notice with its time. `core/notices` `NoticeEngine` says what is due and sets **one** alarm for what comes next, because any change of a task can move all that follows. `androidSystem` holds the Android side: alarm, channels, buttons, permissions.

```
task or meeting changed · alarm rings · boot · update · clock or time zone changed · permission given
                                   │
                                   ▼
                          NoticeEngine.tick()
                 agenda ─► due since the last alarm? ─► Notifier
                        └► next one ─────────────────► AlarmClock
```

- The alarm is never set later than the next day boundary, so `tick()` also turns the day (`Command.StartDay`) with the app closed. `DAY_OPENED LATE_S=…` in the log tells how late it was.
- `DayCheck` (WorkManager, every 6 hours) calls `tick()` too. Android deletes the alarms when the user takes the permission back, and sends no broadcast then.
- `CalendarCheck` (WorkManager with a content trigger) calls `tick()` when the calendar changes, also with the app closed. It is only there while the notice before a meeting is on.
- Exact alarms use `SCHEDULE_EXACT_ALARM`, which the user has to give. Google Play keeps `USE_EXACT_ALARM` for alarm clocks and calendars. Without it the alarm still comes (`setAndAllowWhileIdle`), only later.
- What was said and what is snoozed is in the file `notices`, which the backup leaves out.
- Rollover job: run at boundary; on any app/service start, `ensureRolledOver(today)` (covers killed alarms, 2+ missed days → catch-up path).
- **What is said besides reminders**: Lock in (wake + 30 min), Wrap-up (sleep − 1 h), Final Boss (at wake), before a meeting (10 min, **off** at first), calendar stopped (at wake, every day until it is back), panel stopped (once in 24 h). Each has a switch in Settings and its own Android channel, and none comes in the night or long after its time.
- **At most 6 a day** (`Thresholds.noticesPerDay`). Reminders and the notice before a meeting always come, and count towards it. After 3 days without the user, only reminders are left.

## 8. Testing & quality gates

| Layer | Tooling | Gate |
|---|---|---|
| rules | JVM unit, table-driven from spec tables | 100% of spec rows green; mutation-resistant (fail on table edit) |
| parser | JVM unit incl. Hinglish-ish inputs | §6 F3 grammar table green |
| UI components | Paparazzi screenshots (row states, badges, both wording modes, 200% font) | No unreviewed diffs |
| Accessibility | Google's Accessibility Test Framework on every screen, in the app tests (`enableStrictChecks`). It checks contrast, touch targets and names | No finding, in dark and light |
| Panel perf | Macrobenchmark (open latency), Baseline Profiles | p90 <200 ms |
| E2E happy paths | App tests in `androidApp/src/androidTest`, on the real window, database and panel ([decision 19](adr/0019-no-maestro.md)) | Green on the emulator before every PR |
| Release | crash-free ≥99.5%, `panel_health_issue` rate by brand | Spec §13 exit criteria |

## 9. CI/CD & environments

- GitHub Actions: PR → lint + unit + screenshot; main → assemble + Play **internal** track (Gradle Play Publisher). Tags → closed beta track.
- Build types: `debug`, `beta`, `release`. Secrets via GitHub OIDC → no keys in repo.
- Versioning: semver + Play versionCode from CI run number.

## 10. Milestones

| M | Scope | Proves |
|---|---|---|
| M0 | Repo scaffold, modules, CI, detekt, Supabase project + keep-alive cron | Build pipeline |
| M1 | `core/model` + `core/rules` + full rule test suite + parser | The product logic, before any UI |
| M2 | Room + repos + Today/Vault/Upcoming/Settings screens (app only) | Usable offline todo app |
| M3 | **Panel**: service, handle, overlay Compose, <200 ms benchmark, spike S1 | The differentiator |
| M4 | Calendar connect + classification + Up Next + free time | Read-only context |
| M5 | Supabase auth + sync + restore-on-new-phone; PostHog + Clarity SDKs | E8 |
| M6 | Notifications, exact alarms, rollover/catch-up end-to-end, Panel health | Day lifecycle with app closed |
| M7 | Onboarding, celebrations, wording toggle, accessibility blockers (§8), internal alpha | §13 alpha exit |

## 11. Spikes & open engineering questions

- [ ] **S1** — IME-insets visibility for overlay windows across OEMs (drives §4.5; 1–2 days on real Xiaomi/Samsung devices).
- [ ] **S2** — Compose-in-overlay memory/jank on 6 GB device; fallback = hand-rolled View list for panel rows only. On the emulator (Android 17) the panel added no measurable memory, and nothing piled up after 30 openings and 10 times off and on. A 6 GB phone is still to be tried.
- [x] ~~**S3** — `supabase-kt` fitness~~ → plain Ktor. The version for the new package name is an alpha, and the app needs only six requests.
- [ ] FGS `specialUse` policy acceptance on Play (declare in listing) — verify current policy at M3.
- [x] ~~Analytics vendor~~ → PostHog + Clarity + Crashlytics (owner, 26 Oct).
- [x] ~~Room vs SQLDelight~~ → Room (owner-confirmed via discussion, 26 Oct; swap contained in repository layer if KMP support disappoints).
