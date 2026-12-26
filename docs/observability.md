# Events and metrics

Each success metric of the product spec (section 3) as a formula over the events in section 10. Every formula counts people (`user`) or tasks inside one time window. No event ever holds a title, a note or calendar content.

| Metric | Formula | Target |
|---|---|---|
| Activation | users with 3 or more `task_created` and 1 or more `task_completed` in their first 24 hours ÷ new users | 60% |
| Panel adoption | `task_completed` with `surface = panel` ÷ all `task_completed` | 50% |
| D30 retention | users with any event on day 30 after their first ÷ users whose first event was 30 days ago | 25% |
| Ghost rate | tasks with a `task_pushed` where `push_count_after = 3` ÷ `task_created` | under 10% |
| Main Quest clear rate | `day_closed` with `main_done = main_total` ÷ all `day_closed` | 40% |
| Lock-in ritual | users with `ritual_completed` where `ritual = lock_in` on 4 or more days of a week ÷ users with any event that week | 30% |

## What the events still need

- **`day_closed` (`main_total`, `main_done`)** is not in section 10. `clean_sweep` only counts the good days, so the clear rate has nothing to divide by. The rules already produce it as the `CloseDay` effect, and only for days that had a Main Quest.
- **Ghost rate** counts tasks, and events hold no task id. A task that reaches a third push again after "Pick a date" counts twice. Rollover pushes must send `task_pushed` too, with `surface = rollover`, or most third pushes are missed.

## What is sent, and where

`core:analytics` makes the events from what the rules decided, so no screen has to remember to. An event can't hold text: `Properties` takes only numbers, yes or no, and names from the code.

- **In the app now:** `task_created`, `task_completed`, `task_pushed`, `final_boss_resolved`, `task_reordered`, `clean_sweep`, `day_closed`, `ritual_completed`, `catchup_shown`, `wording_mode_changed`, `panel_opened`, `panel_health_issue`, `permission_result`, `calendar_connected`, `notice_sent`, `notice_opened`, `notice_capped`, `onboarding_step`. The others come with their features.
- **`onboarding_step` (`step`, `action`)** is sent when the user leaves a page. `action` is `done` or `skipped`. Without an account the first page is `skipped`, and a page that the user only read is `done`.
- **`permission_result` (`permission`, `granted`)** is for `overlay`, `notifications`, `exact_alarm`, `battery` and `calendar`. It is only sent when the app sent the user to that question. `granted = false` also means that the user came back without a change.
- **`calendar_connected` (`state`, `calendars_count`)** says that the calendar came (`granted`) or went (`revoked`) while the app ran. When the user takes the permission away in the phone's settings, Android ends the app, and that one is not counted.
- **No event leaves the phone yet.** The debug app writes the events to Logcat (`adb logcat -s QuestlineEvents`), and the release app drops them. PostHog takes the place of both behind the `Analytics` port.
- **Settings → Data → "Share anonymous usage"** stops all of them.
- **Crashes go to Firebase Crashlytics**, only from the release app and only while that switch is on. A report holds the type of the error, the stack, the model of the phone and our last log lines. The message of an error is taken out, because it can repeat a task title.
- **An undo takes nothing back.** A task that was ticked by mistake counts as completed, and once more after the real tick.
