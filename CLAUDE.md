# Questline — Full Project Context (handoff from claude.ai to Claude Code)

> Paste this whole file as the first message in Claude Code (or save it as `CLAUDE.md` / `docs/CONTEXT.md` in the repo).
> It contains every decision, constraint, research finding and spec produced in the ideation session (25 Oct 2026).
> Canonical spec doc (claude.ai): https://claude.ai/artifact/5E2213ifqkccHUB9fcfCgE — this file mirrors it in full.

---

## 0. How to work with me (the owner)

- I'm a software engineer (Bengaluru). This is a personal Android app project, product-first.
- Communication: terse, structured, directive. Infer intent; don't ask unless truly blocked.
- I often dictate in Hinglish; always respond in English.
- Current phase: **V1 is being built.** `docs/ENGINEERING.md` has the plan and the state of the parts. Don't jump into code unless I ask.
- When we do get to code: keep the "small details" pinned in specs so engineering doesn't juggle guesses.

---

## 1. One-line summary

An Android-first, cross-platform app (iOS V1.5 fast-follow, §14a) with an **edge panel (swipe in from screen edge, works on ANY Android phone, not Samsung-dependent)** that holds a **ranked daily priority list** (Main Quest / Side Quest), with **push-to-tomorrow escalation**, **Google Calendar as read-only context**, Google sign-in, and a **Gen Z naming/celebration layer**. Name: **Questline** (previously working title "Edge Planner"). Tagline: *"Your day, one swipe away."* See §1a.

---

## 1a. Name & brand

**Chosen name: Questline** (pending availability check).

Why: the product already speaks in quests (Main Quest, Side Quest, Final Boss); a questline = quests in ranked order, exactly what the panel shows.

- Tagline: *"Your day, one swipe away."*
- Alt taglines: *"Clear your quests."*, *"Lock in."*

Backups (if Questline is taken):
| Name | Angle | Note |
|---|---|---|
| Flick | Named after the swipe gesture | Likely taken in some form |
| Clutch | Gen Z "pulled it off under pressure" → Final Boss | Likely taken in some form |
| Ledge | "edge" + "legend", lives on screen edge | — |
| Lockd | Ties to morning Lock in ritual | — |
| Sweep | From Clean Sweep reward | — |

Rejected: **Main Quest** / **Side Quest** as app name (clash with tier labels).

To do: Play Store + trademark search, domain/handle check, logo, icon (must read well as a tiny edge-handle-style mark too).

---

## 2. How the idea evolved (decision log)

| # | Direction | Outcome |
|---|---|---|
| 1 | Start: Samsung-Edge-Panel-like panel with a todo/priority list, drag-drop, per-day priority, Google + GitHub connected | Explored |
| 2 | Broadened to an "everything hub" (Calendar, Reminders, Keep, GitHub, Fit…) with our own data model; integrations as plugins | Kept the architecture idea (own core, plugins), narrowed scope |
| 3 | **GitHub deprioritised**: PRs/reviews have no priority or due date → no planning signal. Jira is better later (has priority + due date) | GitHub → V3; Jira → V2.2 |
| 4 | **V1 = app's own priority list + Google Calendar only** | Locked |
| 5 | Priority system: Must/Flex tiers + drag rank + push escalation | Locked, renamed Main Quest / Side Quest |
| 6 | Engineering detail paused; focus on product: competitors, V1/V2 cut, design, login, breakage, extensibility, events vs tasks, Gen Z terms | Done |
| 7 | Full V1 feature list + in-depth V2 plan | Done |
| 8 | Rewritten as a professional product-team spec (PM, design, UX, UI, UX writing, research) with ACs, states, copy deck, notifications, analytics, risks | Done → this file |
| 9 | App named **Questline** (alternatives: Flick, Clutch, Ledge, Lockd, Sweep) | Pending availability check |
| 10 | Two Today tiers not enough → **third tier added (26 Oct 2026): Bonus Quest** (Classic: "If there's time") — zero-guilt extras; never escalates, no push count, rolls over quietly. Quick-add `?` = Bonus | Locked |
| 11 | **Cross-platform (26 Oct 2026)**: Android stays lead (edge panel is Android-only — iOS has no overlay API); iOS = V1.5 fast-follow on a KMP/Compose Multiplatform shared core; iOS surface = lock-screen widget + Today View + Live Activity. See §14a | Locked |
| 12 | **Calendar comes from the phone's own store (26 Dec 2026)**, not from the Google Calendar API: one permission, no second login, no review by Google. See `docs/adr/0016-phone-calendar.md` | Locked |

### Rejected / parked
- Being a Samsung Edge Panel plugin (Samsung no longer allows third-party panels; we're standalone, any phone).
- High/Medium/Low priority labels — priority = tier + position only.
- Google Keep integration — **Keep API is Workspace-only, not available for personal Google accounts.** → build own notes later + share-to-app + Takeout import.
- Google Fit API — **deprecated/being shut down in 2026; use Health Connect (on-device)** for steps/sleep/workouts (V2).
- Google Reminders — merged into Google Tasks; covered by Google Tasks sync (V2).
- GitHub in V1/V2 — V3.
- Accessibility-service-based panel — not needed; overlay permission is enough and avoids Play policy scrutiny.

---

## 3. Product overview

**V1 ships one thing well:** a ranked daily priority list you run from an edge panel on any Android phone, with Google Calendar as read-only context.

### Problem
- Todo apps hold too much and never say what matters today.
- Pushing a task to tomorrow costs nothing → same task pushed for weeks.
- Checking the plan means leaving the current app → people stop checking.
- Calendar and tasks live in two apps → plans ignore real free time.

### Vision
Your day, one swipe away, from any screen. Readable in 2 seconds, strict enough that nothing gets ghosted forever, fun enough to come back to.

### Personas
| Persona | Who | Core need | V1 fit |
|---|---|---|---|
| The juggler | Early-career pro, 22–30, meeting-heavy | Know what to do between meetings | Primary |
| The student | College student | Stop pushing the hard task | Primary |
| The planner | Todoist/TickTick user wanting speed | Faster capture + glance | Secondary |
| The power user | Dev wanting Jira/GitHub in one place | Work items next to life items | V2+ |

### Principles
1. Today over everything.
2. Two seconds to read.
3. Decide, don't hoard (forced decision after 3 pushes).
4. Wins loud, misses quiet (never shame).
5. Works alone (zero integrations still useful).
6. User's drag wins (system suggests order, never reshuffles behind the user's back).

### Success metrics (90 days post-launch)
| Metric | Definition | Target |
|---|---|---|
| Activation | Add 3+ tasks and complete 1 within 24h | 60% |
| Panel adoption | Share of completions from edge panel | 50% |
| D30 retention | Active on day 30 | 25% |
| Ghost rate | Tasks reaching Final Boss (3rd push) | <10% |
| Main Quest clear rate | Days with all Main Quest done | 40% |
| Lock-in ritual | WAU doing morning Lock in 4+ days/week | 30% |

---

## 4. Competitive research (web, Oct 2026)

| Product | Strength | Gap we exploit | We take | We avoid |
|---|---|---|---|---|
| Samsung Edge Panel | System-level swipe panel | Samsung-only; recent One UI limits to Samsung's own panels (apps, clipboard, people, reminders, tasks, voice changer, weather) | Gesture, handle customisation | Panel as launcher |
| Panels (Play Store) | Sidebar on any Android | Launcher only; users report mis-swipes triggering Back | Any-phone reach | Gesture conflicts |
| Smart Edge (F-Droid, MIT, Kotlin, Material 3) | Highly customisable side panel; adjustable trigger size/position; per-app auto-hide | Launcher only; fights OEM auto-start killers | Good open-source reference for overlay/gesture layer | — |
| 1 Edge | Floating side panel | Uses Accessibility for nav buttons | — | Accessibility dependency |
| Structured | Tasks + events on one timeline; "Replan" reschedules missed tasks (Pro) | Android lags iOS; no priority ranking | Unified view, Replan (V2) | Timeline-only view |
| Sunsama | Daily planning + shutdown ritual; pulls GitHub/Jira/Linear into day | Desktop-first, paid | Morning plan / evening wrap-up | Long rituals |
| Akiflow | Collect tasks from many sources, time-block | Desktop-first | Inbox concept (V2) | — |
| TickTick | Calendar, habits, Pomodoro, Eisenhower in one | Dense; "too many features… distracting side quests" | Habits + focus (V2) | V1 bloat |
| Todoist | Best natural-language add | Today view has no daily cap | NL quick-add | Unlimited Today |
| Tasks.org | Open source; Google Tasks/CalDAV sync; drag sort for Google Tasks | Classic list UX | Sync patterns | — |
| Finch | Gentle gamification; skipping a goal just prompts optional reflection | Self-care only | Celebrate wins, neutral misses | Pet/currency economy |

**Positioning:** For people whose day is split between meetings and a pile of tasks, Questline is the daily priority list that lives on the edge of the screen. Unlike Todoist or TickTick, it caps what matters today and stops tasks from being pushed forever.

---

## 5. Core concepts & glossary (source of truth)

### Item types
| Type | Definition | Rankable | Pushable | Completable | V1 source |
|---|---|---|---|---|---|
| Task | Something the user does; no fixed clock time required | Yes | Yes | Yes | App |
| Event | Happens at a fixed time | No | No | No | Google Calendar |
| All-day item | Day context (birthday, holiday, OOO) | No | No | No | Google Calendar |
| Focus block | Calendar time marked protected | No | No | No | Google Calendar |

Rule: an event never appears in a task list; a task never appears as an event chip. Event → task conversion is always a user action.

### Places a task can live
| Place | Gen Z | Classic | Meaning |
|---|---|---|---|
| Today tier 1 | Main Quest | Must do | Has to happen today; soft cap 5 |
| Today tier 2 | Side Quest | Flexible | Wanted today; can move |
| Today tier 3 | Bonus Quest | If there's time | Zero-guilt extras; never escalates, rolls over quietly |
| Future date | Upcoming | Upcoming | Scheduled later |
| No date | The Vault | Later | Captured, not planned |
| Completed | W's today | Done | Collapsed, kept for Wrap-up/Recap |

**Priority = tier + position.** No High/Med/Low anywhere.

### Push & escalation
| Push count | State | Badge | On push |
|---|---|---|---|
| 0 | — | none | — |
| 1 | Snoozed | ↻1 | Top of tomorrow's Side Quest |
| 2 | Ghosting it | ↻2 | Auto-promoted to top of tomorrow's Main Quest |
| 3 | Final Boss | ↻3 | Push blocked → must choose: Do it today / Pick a date / Send to Vault / Let it go |

- Pushing a Main Quest item: confirm sheet → top of tomorrow's Main Quest + Overdue tag.
- Recurring instances never escalate (fresh count each day).
- "Pick a date" and "Send to Vault" reset count to 0 (a decision, not a dodge).
- **Bonus Quest never escalates**: unfinished Bonus rolls to tomorrow's Bonus with no ↻; after 3 untouched days it returns to the Vault silently. Drag into Main/Side starts a fresh count; drag down into Bonus keeps the existing count frozen (open question: freeze vs reset — decide after research round 1).

### Completion outcomes
| Outcome | Condition | Gen Z | Classic | Celebration |
|---|---|---|---|---|
| Early | Done before due date | Ate that 🔥 | Done early | The most confetti + haptic |
| On time | On due date / no due date | W | Done | Confetti + haptic. The message counts the day: First W, Back to back, Hat-trick, 4 W's |
| Late | After due date | Late but it counts | Done late | A little confetti + haptic |
| Dropped | Deleted via Let it go | Let it go | Removed | None |
| Day cleared | All Main Quest done | Clean sweep | All musts done | Full-screen moment, once/day |

### Day lifecycle
1. Day boundary (default 04:00, user-set) → rollover runs.
2. Rollover: unfinished Side Quest → pushed (+1). Unfinished Main Quest → top of tomorrow's Main Quest + Overdue.
3. **Lock in** (morning, optional, nudged): triage carry-overs, confirm Main Quest, see free time.
4. The day: work from panel or app.
5. **Wrap-up** (evening, optional, nudged 1h before sleep): W's, decide rollovers, preview tomorrow.
6. **Catch-up** replaces rollover after 2+ missed days; escalate once, not per missed day.

### Streak
"On a heater" = consecutive Clean sweep days. Zero-Main-Quest days neither break nor extend. Missed day resets silently (no notification, no red state).

---

## 6. V1 feature specs (with acceptance criteria)

### F1. Onboarding & account
Story: sign in and see my day in <90 s.
1. Splash → Google sign-in (one tap; no email/password in V1).
2. 3 intro cards: Main/Side Quest, edge panel, push escalation. Skippable.
3. Setup: wake (07:00), sleep (23:30), day boundary (04:00), wording mode (Gen Z default / Classic).
4. Permission checklist, each with one-line reason + status pill: Display over other apps, Notifications, Exact alarms, Battery unrestricted.
5. Connect Google Calendar — optional, "Skip for now". **Calendar scope requested here, not at sign-in (incremental auth).**
6. First task prompt: "What's the one thing you need to do today?" → Main Quest.

States: sign-in failed, offline, permission denied ("Fix" deep link), calendar denied (continue).
AC:
- [ ] Reach Today with zero permissions; panel row shows "Panel off".
- [ ] Skipped permissions re-offered only via Settings → Panel health (no blocking pop-ups).
- [ ] Median install → first task <90 s in usability tests.

### F2. Today screen
Layout top→bottom: date + greeting · all-day banner · Up Next chip · progress ring + free-time line · Main Quest · divider · Side Quest · "W's today" fold · sticky quick-add.
- Up Next: next timed event within 12h; countdown under 60 min; "Now" while running.
- Free time = wake→sleep minus timed events, rounded to 5 min. Hidden if no calendar.
- Main Quest >5: inline "Main Quest is stacked. Cut one?" — never blocks.

States: empty, all done (Clean sweep card), calendar disconnected (amber banner), loading (skeleton ≤300 ms before cache).
AC:
- [ ] On 6.1" phone, Up Next + first 3 Main Quest visible without scroll.
- [ ] Drag across divider changes tier + haptic at crossing.
- [ ] Completed → fold with 400 ms animation; fold expandable.

### F3. Tasks
Fields: title (req, 140 chars), notes, scheduled day, due date, reminder time, estimate (5–480 min, opt), repeat, checklist (≤20), area (V2).

Quick-add grammar (V1):
| Input | Parsed as |
|---|---|
| `today`, `tod` | Scheduled today |
| `tmrw`, `tomorrow` | Tomorrow |
| weekday (`fri`) | Next occurrence |
| `7am`, `19:30` | Reminder time |
| `!` anywhere | Main Quest |
| `?` anywhere | Bonus Quest |
| `every day`, `weekdays`, `every mon` | Repeat |
| `30m`, `1h` | Estimate |
| no date word | Today, bottom of Side Quest |

Parsed tokens highlight live; tap highlight to remove.
Actions: complete/uncomplete, push, pick a date, send to Vault, duplicate, delete (5 s undo), **share-to-app** (Android share sheet → new Side Quest task with text/link in notes).
AC:
- [ ] All parser rows pass; unrecognised words stay in title.
- [ ] Every destructive action → 5 s Undo.
- [ ] Share-to-app works from Chrome, WhatsApp, Gmail, Keep.

### F4. Push & escalation
Behaviour per §5. Design:
- Badge ↻1–↻3 visible on row in app + panel.
- Final Boss sheet: title, "Pushed 3 times since Mon", buttons in order: Do it today, Pick a date, Send to Vault, Let it go. No close button; back gesture does nothing; sheet stays until a choice.
- Main Quest push confirm: "This was a Main Quest. Push to tomorrow?" Push / Keep.
- Task detail shows push history (dates).
AC:
- [ ] 3rd push from any surface (app/panel/notification) opens Final Boss.
- [ ] Pick a date / Send to Vault reset badge.

### F5. Day lifecycle
- **Lock in** (one screen, <60 s): carry-overs with Keep / Side Quest / Vault chips · Main Quest (drag) · meetings strip · free time vs total estimate · "Let's go".
- **Wrap-up**: W's count + list · unfinished with Push / Main tomorrow / Vault chips · tomorrow preview · "Done for today".
- **Catch-up** (2+ missed days): grouped by original day; bulk "Move all to today", "Send all to Vault".
AC:
- [ ] Rollover runs at boundary even with app closed; visible on next open.
- [ ] Lock in / Wrap-up never forced; dismiss changes nothing.

### F6. Google Calendar (read-only)
- Calendar picker (default: primary only).
- Classification: timed → Up Next + meetings strip; all-day → banner; focus-time → protected, excluded from free time; declined → hidden; optional-attendee → greyed.
- **Prep task**: from event detail, "Add prep task" → Main Quest task on event's day, linked.
- **Suggest-to-task**: events with no guests + title starting with a verb (Pay, Call, Submit, Buy, Book) show "Turn into task?" once. Event stays in Google.
- Google Tasks that appear in Calendar are tasks, never events (no duplicates).
- Sync: pull on open + every 15 min while panel active.
States: not connected, connected, syncing, access expired (amber + Reconnect), no events ("No meetings today").
AC:
- [ ] Expired access never shows an empty day — always Reconnect state.
- [ ] Event moved in Google updates Up Next within 15 min.

### F7. Vault & Upcoming
- Vault: undated, newest first, search, swipe right → Today Side Quest.
- Upcoming: next 7 days, events (greyed) + tasks; drag task to another day.
AC: [ ] Vault → Today lands at bottom of Side Quest.

### F8. Reminders & notifications → see §9.
### F9. Edge panel → see §7.

### F10. Vibe & rewards
- Celebrations per §5. System "Remove animations" → static badge instead of confetti.
- Wording toggle swaps every string incl. notifications/widgets.
- Streak shown on Today header only after 3 consecutive days; hidden at 0.

### F11. Settings & data
Day (boundary, wake, sleep, Main Quest cap 3–8) · Behaviour (escalation on/off, auto-rollover on/off) · Panel · Notifications · Calendar (accounts, calendars) · Appearance (system/dark/light, Material You, wording) · Data (backup status, export JSON/CSV, delete account) · Panel health · About.
AC:
- [ ] Sign-in on new phone restores tasks, settings, push history.
- [ ] Delete account removes all data + signs out, with typed confirmation.

**Not in V1:** GitHub, Jira, Gmail, habits, Health Connect, notes, widgets, focus timer, timeline, AI planning, sharing/teams, iOS (→ V1.5, §14a), web, non-English.

---

## 7. Edge panel spec

Primary surface. Opens <200 ms, readable in 2 s.

### Handle
| Setting | Options | Default |
|---|---|---|
| Side | Left, Right | Right |
| Vertical position | 15%–85% of screen | 40% from top |
| Length | 60–200 dp | 120 dp |
| Touch width | 12–32 dp | 20 dp |
| Visible width | 2–8 dp | 4 dp |
| Opacity | 10–100% | 50% |
| Colour | Accent, white, grey | Accent |
| Hide in | Full-screen apps, keyboard open, chosen apps | Full-screen + keyboard on |

Gesture conflict rule: keep handle out of top/bottom 15% (system back + notification gestures). Swipe must travel 24 dp inward to open; shorter passes through.

### Anatomy (top→bottom)
1. Header: date, progress ring (Main done/total), open-app icon.
2. Up Next chip (calendar connected + event within 12h).
3. Main Quest list.
4. Divider "Side Quest".
5. Side Quest list.
6. Quick-add (bottom; above keyboard when focused).
Width: 85% screen on phones; 360 dp max on tablets/foldables. Blurred scrim on Android 12+, solid below.

### Gestures
| Gesture | Result | Feedback |
|---|---|---|
| Swipe in from handle | Open | Follows finger |
| Swipe out / tap scrim / back | Close | Slide out |
| Long-press 300 ms + drag | Reorder / change tier | Lift shadow; haptic on divider cross |
| Swipe row right | Complete | Green fill, outcome toast, haptic |
| Swipe row left | Push | Amber fill, badge update; Final Boss if 3rd |
| Tap row | Expand inline (notes, due, history, actions) | Expand |
| Tap Up Next | Open event in Google Calendar | — |
| Tap open-app | Full app on Today | — |
Every action → 5 s Undo inside panel.

### States
| State | Shows |
|---|---|
| Normal | Lists |
| Empty day | "Nothing planned" + quick-add focused |
| All done | Clean sweep card + tomorrow preview link |
| >8 items in a tier | Scroll; count in divider |
| Calendar expired | Amber "Calendar needs reconnecting" replaces Up Next |
| Panel killed by system | Next app open → Panel health warning with brand-specific fix steps |
| Overlay permission missing | No handle; Today shows "Turn on panel" card |

AC:
- [ ] Opens <200 ms on 2024 mid-range Android (6 GB RAM).
- [ ] All task actions available in panel except full detail editing.
- [ ] Mis-swipe rate (opened + closed <1 s, no action) <10% in beta.

---

## 8. Design system & UX writing

Dark-first, bold, calm. One accent. Big type for current task. Motion only to confirm actions. Material 3 base.

| Token | V1 decision |
|---|---|
| Theme | Dark default, Light, System; Material You dynamic colour on Android 12+ with brand accent fallback |
| Colour roles | Main Quest = accent; Side Quest = neutral; push/escalation = amber; done = green; overdue = red **only as a 4 dp tag**, never background |
| Type | One variable sans. Display 32 / Title 22 / Body 16 / Label 13 / Caption 11 sp |
| Spacing | 4 dp grid; row 56 dp; panel padding 16 dp |
| Radius | 16 dp cards, 12 dp rows, full-round chips |
| Icons | Material Symbols Rounded 24 dp |
| Elevation | Flat; shadow only on dragged row |

Motion: panel release 250 ms emphasised easing · complete 400 ms strike + collapse · done task 1 s confetti out of its checkbox · Clean sweep 2.2 s full-screen once/day, tap to skip · divider cross haptic + highlight. Reduced motion → instant changes + static badges.

Accessibility (launch blockers): contrast 4.5:1 text / 3:1 UI both themes · 48 dp targets (handle auto-widens to 32 dp with TalkBack) · every swipe action also in row menu + TalkBack custom actions · holds at 200% font (2-line wrap then truncate) · celebrations never the only signal.

UX writing rules:
1. Friend, not coach. Short, lowercase-friendly, no exclamation stacks.
2. Wins loud; misses neutral. Never "You failed", "Overdue!!".
3. Every Gen Z string has a Classic pair.
4. Slang only in labels/celebrations. Errors, permissions, data, account = plain.
5. No emoji in system copy; allowed in celebrations.
6. Exact numbers ("Pushed 3 times since Mon").

Copy deck (V1 core):
| Key | Gen Z | Classic |
|---|---|---|
| tier.main | Main Quest | Must do |
| tier.side | Side Quest | Flexible |
| tier.bonus | Bonus Quest | If there's time |
| place.vault | The Vault | Later |
| push.1 | Snoozed 😴 | Pushed once |
| push.2 | Ghosting it 👀 | Pushed twice |
| push.3 | Final Boss ⚔️ | Decide now |
| done.early | Ate that 🔥 | Done early |
| done.ontime | W | Done |
| done.late | Late but it counts | Done late |
| done.drop | Let it go | Removed |
| day.clear | Clean sweep | All musts done |
| streak | On a heater | Streak |
| ritual.am | Lock in | Plan your day |
| ritual.pm | Wrap-up | Review your day |
| warn.stacked | Main Quest is stacked. Cut one? | You have more than 5 musts today |
| empty.today | Nothing planned. What's the main quest? | No tasks today |
| finalboss.title | Final Boss: this one's been dodged 3 times | Pushed 3 times. Decide what to do |
| cal.expired | Calendar needs reconnecting | Calendar needs reconnecting |

---

## 9. Notifications

Max 6/day by default; each type toggleable. Quiet hours = sleep→wake (except explicit task reminders).

| Type | Trigger | Default | Copy (Gen Z) | Actions | Priority |
|---|---|---|---|---|---|
| Task reminder | Reminder time | On | gym, now. | Done · Snooze 1h · Push | High |
| Lock in nudge | Wake + 30 min if not done | On | 3 main quests today, 2 meetings. lock in? | Open | Default |
| Wrap-up nudge | Sleep − 1h if not done | On | 4 W's today. 2 left, wrap up? | Open | Default |
| Final Boss alert | Task hits 3rd push at rollover | On | "submit form" is the final boss. decide today. | Open | Default |
| Event heads-up | 10 min before event | Off | standup in 10 | Open in Calendar | Default |
| Calendar expired | Token revoked/expired | On, 1/24h | Calendar needs reconnecting | Reconnect | Default |
| Panel stopped | System killed panel | On, 1/24h | Panel got switched off by your phone. Fix it? | Fix | Low |

Rules: reminders within same 5 min are grouped · never mention streak loss · tap deep-links to exact task/screen.

---

## 10. Analytics (no titles/notes/calendar content ever sent)

| Event | When | Properties |
|---|---|---|
| onboarding_step | Step done/skipped | step, action |
| permission_result | Permission resolved | permission, granted |
| calendar_connected | Granted/revoked | state, calendars_count |
| task_created | Added | surface (app/panel/share/notification), tier, parsed_tokens_count |
| task_completed | Completed | surface, tier, outcome, push_count |
| task_pushed | Pushed | surface, tier, push_count_after |
| final_boss_resolved | Choice made | choice (today/date/vault/drop) |
| task_reordered | Drag ends | surface, crossed_divider |
| panel_opened | Opens | time_to_first_action_ms, closed_without_action |
| ritual_completed | Lock in/Wrap-up done | ritual, duration_s |
| clean_sweep | All Main done | main_count |
| catchup_shown | Catch-up opens | days_missed, items_count |
| wording_mode_changed | Toggle | mode |
| panel_health_issue | Service killed / permission lost | reason, device_brand |

Dashboards: activation funnel, panel share of completions, ghost rate, ritual adoption, panel health by brand. Analytics opt-out in Settings → Data.

---

## 11. Risks & guardrails

| # | Risk | Impact | Likelihood | Guardrail | Owner |
|---|---|---|---|---|---|
| 1 | Google changes/retires API (Keep, Fit already did) | High | Med | App fully useful with Calendar off; connectors optional + isolated | PM |
| 2 | Calendar access expires silently → day looks free | High | High | Dedicated expired state; never render empty calendar on error | Design |
| 3 | Google OAuth verification (Calendar = sensitive scope) delays public launch | High | High | Start verification at beta; closed beta <100 test users | PM |
| 4 | OEM battery savers kill panel (Xiaomi, Vivo, Oppo, Samsung) | High | High | Onboarding checklist, brand fix guides, Panel health | Design+PM |
| 5 | Edge swipe fights system back gesture | Med | High | Conflict rule, adjustable handle, mis-swipe metric | Design |
| 6 | Escalation spiral fills Main Quest | Med | Med | Final Boss, stacked warning, soft cap | PM |
| 7 | Missed days stack escalations | Med | Med | Catch-up, one escalation per gap | PM |
| 8 | Duplicates (Google Task + app task) | Med | Low (V1) | Every item records source; one source owns each field | PM |
| 9 | Time zones / late nights | Med | Med | User-set boundary; "today" follows phone TZ | PM |
| 10 | Notification fatigue | High | Med | 6/day ceiling, batching, per-type toggles | Design |
| 11 | Gen Z copy feels cringe | Low | Med | Classic toggle; test both | Design |
| 12 | Data loss on phone change | High | Low | Google-account backup default; restore on sign-in | PM |

### Extensibility rules (V3/V4 without rebuild)
1. **One item model**: tasks, Jira issues, habits, notes = items with `type` + `source`. New sources plug into same Today/Vault/Inbox.
2. **Four independent layers**: Data · Rules (escalation, caps, boundaries) · Words (copy deck) · Surfaces (app, panel, widget, watch).
3. **Rules are settings**, not hard-coded flows.
4. **Every connector** has an off switch + a reusable "expired" state.
5. **Surfaces share components** (row, chip, celebration).
6. **Copy keys, not strings** → new wording mode/language = a file.

---

## 12. V2 plan (3 drops; ship only if V1 holds: activation 60%+, panel share 50%+, ghost <10%)

### V2.0 — Time & habits
- **V2-1 Timeline view**: vertical day, meetings fixed, drag tasks into gaps. Blocked time shows on row. Optional "Add to Google Calendar" (separate later opt-in for **calendar write** scope). Unfinished block returns to Today, normal push rules. AC: drag list→timeline in one gesture; overlap with meeting shows conflict outline, allowed.
- **V2-2 Replan**: one button reflows remaining tasks into remaining free time; before/after preview; nothing changes until Apply; suggests moving Side Quest first, Main Quest last; learns from actual focus time.
- **V2-3 Daily Reps (habits)**: yes/no, count, duration targets. **Health Connect** auto-check (steps, sleep, workouts), on-device, per-type opt-in. 2 streak freezes/month; per-habit rest days. Panel habit chip row under Up Next.
- **V2-4 Lock-in mode (focus)**: timer on any task; panel + status-bar countdown; optional DND; end → Done / Need more time / Stop; logs actual minutes.

### V2.1 — Capture everywhere
- **V2-5 Widgets + tile**: Today widget (Main Quest w/ checkboxes), Up Next widget, Quick-add widget, Quick Settings tile. Reuse panel components; respect wording mode.
- **V2-6 Voice add + richer parsing**: durations, "every other week", "end of month", areas (`#work`).
- **V2-7 Google Tasks two-way sync** (covers old Google Reminders): Google owns title/notes/due/done; app owns tier/rank/push count (Google Tasks has no priority field). Task also shown in Calendar appears once, as task.
- **V2-8 Areas**: coloured tags (≤10); panel/Today filter; optional time-based auto-filter (Work, weekdays 10:00–19:00).

### V2.2 — Inputs & insights
- **V2-9 Inbox + connectors**: one Inbox; triage to Today/Vault/Let it go. **Jira first** (priority + due date map to Main/Side suggestion). Gmail starred → Inbox. Connector items never enter Today without user action. GitHub stays V3.
- **V2-10 Recap**: weekly/monthly W's, Clean sweeps, best day, most-ghosted task, estimate accuracy; shareable "Wrapped"-style card (no titles unless opted in); one honest nudge per recap.
- **V2-11 Panel 2.0**: swipeable pages (Today, Upcoming, Reps, Inbox); optional second handle on opposite edge; panel styles (glass, solid, minimal).

V2 success: habit active after 2 weeks 40% · Replan applied weekly 20% WAU · widget installed 35% WAU · Inbox triaged <24h 70% · D30 30%.

### V3+ parking lot
GitHub, notes / brain-dump (+ Keep share-in, Takeout import), Wear OS tile, AI day planner, accountability buddies, web app, Notion/Todoist import. (iOS moved up to V1.5 — §14a.)

---

## 13. Research, release, open questions

Research:
| Round | When | Method | Goal |
|---|---|---|---|
| 1 | Before UI | 8 interviews (4 pros, 4 students) | Push behaviour, ritual appetite, panel vs widget |
| 2 | Clickable prototype | 6 moderated tests | Onboarding <90 s, Final Boss clarity, Gen Z vs Classic |
| 3 | Closed beta 4 wks | Analytics + survey + 5 diary studies | Mis-swipe, panel survival by brand, ghost rate |

Release:
| Phase | Audience | Exit criteria |
|---|---|---|
| Internal alpha | 10–15 | All P0 AC pass; no data loss 2 wks |
| Closed beta | ≤100 testers | Panel <200 ms; mis-swipe <10%; D7 40%+ |
| Public V1 | Play Store, English, India first | Google verification approved; crash-free 99.5%+ |

Open questions:
- [ ] Lock name: verify **Questline** on Play Store + trademark search; fall back to Flick / Clutch / Ledge if taken. Logo + brand identity still to do.
- [ ] Main Quest cap 5 or 3? (decide after research round 1)
- [ ] Lock in as default first screen each morning, or nudge only?
- [ ] Free forever vs paid tier from V2 (Replan, Recap, extra connectors)?
- [ ] Hinglish as a third wording mode for India-first launch?

---

## 14. Tentative engineering notes (from early discussion — NOT locked; revisit when we reach engineering)

- Android-first, cross-platform core (§14a). Kotlin + Jetpack Compose + Material 3 on Android; shared logic in Kotlin Multiplatform.
- Panel: `SYSTEM_ALERT_WINDOW` overlay + foreground service. **No Accessibility service.**
- Local-first: Room as source of truth; panel reads local DB only (instant open); background sync via WorkManager.
- Auth: Google sign-in via Credential Manager; incremental scopes (Calendar read at connect step; Calendar write only in V2).
- Calendar API `eventType` covers default / focusTime / outOfOffice / workingLocation / birthday / fromGmail — use for classification.
- Ranking: fractional indexing (e.g. LexoRank-style string keys) so a drag writes one row.
- Draft task model:
  `Task { id, title, notes, tier, rank, plannedDate, dueDate?, reminderAt?, estimateMin?, repeatRule?, pushCount, pushHistory[], status, outcome?, linkedEventId?, source, sourceId?, createdAt, completedAt? }`
- Health (V2): Health Connect (built into Android 14+, separate APK on 9–13); Google Fit APIs are deprecated.
- Reference codebase for overlay/gesture layer: Smart Edge (F-Droid, MIT, Kotlin) — `com.imi.smartedge.sidebar.panel`.
- Backup/restore tied to Google account (exact mechanism TBD).

---

## 14a. Cross-platform strategy (added 26 Oct 2026)

Decision: Questline goes cross-platform (Android + iOS; web stays parked). Android remains the lead platform — the edge panel is the differentiator and is only possible there. iOS ships as a **V1.5 fast-follow** from the same core.

### Platform reality
iOS has no overlay/`SYSTEM_ALERT_WINDOW` equivalent — an edge panel is impossible there. "Your day, one swipe away" maps to iOS-native glanceable surfaces instead:

| Android surface | iOS equivalent |
|---|---|
| Edge panel | Lock-screen widget + Today View widget stack (literally one swipe right) |
| Up Next chip | Live Activity + Dynamic Island countdown |
| Panel quick-add | Interactive widget button, Shortcuts, Action Button |
| Share-to-app | Share Extension |
| Panel health | Not needed on iOS (no OEM app killers) |

The core model (items, tiers, push escalation, rituals, copy deck) is 100% shared — §11 extensibility rules already assumed multiple surfaces per platform.

### Stack (recommendation; tentative like §14)
- **Kotlin Multiplatform** shared core: data layer, rules engine (escalation/caps/boundaries), sync, copy keys.
- **Compose Multiplatform** for app screens on both platforms. Material 3 look on iOS is acceptable for V1.5; HIG-native skin revisit later.
- **Native where it matters**: Android overlay panel service in Kotlin; iOS WidgetKit / Live Activities in Swift (Apple requires Swift for these anyway).
- Alternatives considered: Flutter (panel still needs a native channel; abandons the Compose direction), React Native (same, plus JS runtime latency on a glanceability product).

### New constraints this creates
- **Sign in with Apple becomes mandatory** on iOS once Google sign-in is offered → auth layer needs two providers + account linking from day one.
- Cross-device sync needs a real backend (Google-account-tied backup alone can't serve iOS). Local-first stays; sync mechanism decided at engineering phase.
- Google OAuth verification (risk #3) now covers the iOS client too.

### Design impact (current phase)
- §8 tokens stay platform-neutral. iOS surface mock (lock-screen widget + Live Activity) added to the V1 prototype set.
- §7 panel ACs stay Android-only; the iOS widget surface needs its own AC set before V1.5 build.

## 15. Next steps

1. ~~**UI/UX design for V1**~~ (done): screens = Onboarding (6 steps), Today, Task detail, Quick-add, Final Boss sheet, Main Quest push confirm, Lock in, Wrap-up, Catch-up, Vault, Upcoming, Settings (+ Panel health), and the **edge panel** in all states from §7.
2. Clickable prototype → research round 2.
3. ~~Engineering plan~~ → `docs/ENGINEERING.md`. The code for V1 comes in stacked pull requests.

## Sources
- Android Authority — Panels app hands-on: https://androidauthority.com/panels-android-app-hands-on-3703804
- Android Authority — Samsung Edge Panels: https://www.androidauthority.com/edge-panels-multitasking-secret-weapon-samsung-phones-3590529/
- Smart Edge (F-Droid): https://f-droid.org/en/packages/com.imi.smartedge.sidebar.panel
- Toolradar — best daily planner apps 2026: https://toolradar.com/blog/best-daily-planner-apps
- Sunsama GitHub integration: https://sunsama.com/github
- Ellie — Todoist vs TickTick: https://ellieplanner.com/comparisons/todoist-vs-ticktick
- 2Sync — TickTick vs Todoist: https://2sync.com/blog/ticktick-vs-todoist
- Tasks.org: https://apt.izzysoft.de/fdroid/index/apk/org.tasks?repo=main
- Android Developers — Google Fit migration FAQ: https://developer.android.com/health-and-fitness/guides/health-connect/migrate/migration-faq
- Google Workspace Updates — Keep API (Workspace only): https://workspaceupdates.googleblog.com/2021/05/keep-audit-logs-and-api.html
