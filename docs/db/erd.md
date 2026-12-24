# Data model, version 1

The entities in `core/model`, as they will become tables in Stage 5 (Room) and Stage 8 (Supabase). Where this differs from the draft schema in `docs/ENGINEERING.md` section 2, this file is newer. The differences are listed at the end.

```mermaid
erDiagram
    TASK ||--o{ PUSH_EVENT : "was pushed"
    TASK ||--o{ CHECKLIST_ITEM : "has"
    TASK |o--o| TASK : "repeats"
    EVENT_ITEM |o--o{ TASK : "prep task for"

    TASK {
        text id PK
        text title
        text tier "MAIN, SIDE or BONUS"
        text rank
        date plannedDate "null means the Vault"
        date dueDate
        time reminderTime
        text notes
        int estimateMin
        text repeatRule "days of the week"
        int pushCount
        bool needsDecision
        bool overdue
        int untouchedDays
        text status "OPEN, DONE or DROPPED"
        text outcome "only when DONE"
        instant closedAt "only when not OPEN"
        text repeatOf FK
        text linkedEventId
        text source
        text sourceId
        instant createdAt
    }
    PUSH_EVENT {
        text id PK
        text taskId FK
        instant at
        date fromDate
        date toDate
        bool auto
    }
    CHECKLIST_ITEM {
        text id PK
        text taskId FK
        text title
        text rank
        bool done
    }
    EVENT_ITEM {
        text id PK
        text calendarId
        text title
        text time "start and end, as instants or dates"
        text type
        text response
        bool optional
    }
    DAY_STATE {
        date lastRolloverDate
        date lastActiveDate
        date lastSweepDate
    }
    DAY_RECORD {
        date date PK
        int mainTotal
        int mainDone
    }
    SYNC_STATE {
        text source PK "a calendar id, or a Supabase table"
        text cursor "where the next sync goes on"
        instant syncedAt
    }
```

## What always holds

`core/model` checks the first group when an object is made, so a wrong one can't exist.

| Entity | Invariant |
|---|---|
| Task | `title` has 1 to 140 characters |
| Task | `pushCount` is 0 to 3 |
| Task | `needsDecision` only with a `pushCount` above 0 |
| Task | `estimateMin` is empty or 5 to 480 |
| Task | A done task has a time and an outcome. An open task has neither |
| Rank | Only 0-9 and a-z, and never ends in 0 |
| PushEvent | `toDate` is later than `fromDate` |
| DayRecord | `mainDone` is 0 to `mainTotal` |

`core/rules` keeps the second group, because it takes more than one object to see them.

| Rule | Where |
|---|---|
| A rollover runs once for each day | `openDay` |
| A gap of any length pushes a task once | `openDay` |
| Bonus and repeating tasks never count pushes | `climbed` |
| A checklist has at most 20 items | `addItem` |
| Two open tasks of one list never share a rank | `placedOnTop`, `placedAtBottom` |

Two phones that add items before they sync can still end up with more than 20. The rule then only stops new ones.

## Indexes to add in Stage 5

| Index | For |
|---|---|
| Task (`plannedDate`, `tier`, `rank`) | Today, Upcoming and the rollover |
| Task (`repeatOf`) | Taking back a finished repeat |
| PushEvent (`taskId`, `at`) | The push history of a task |
| ChecklistItem (`taskId`, `rank`) | The checklist of a task |

Postgres must sort `rank` with `COLLATE "C"`, as SQLite does by default.

## Differences from the draft schema

| Draft | Now | Why |
|---|---|---|
| `plannedDate` always set | can be null | A Vault task has no date |
| `reminderAt` | `reminderTime`, a clock time | The reminder moves with the task's day |
| `status`, `outcome?`, `completedAt?` | one sealed `TaskStatus` | The three can't disagree |
| `start`, `end`, `allDay` | one sealed `EventTime` | All-day events hold dates, and the others hold instants |
| none | `needsDecision`, `overdue`, `untouchedDays`, `repeatOf` | Final Boss, the red tag, Bonus to Vault, and Undo of a repeat need them |
| none | `SyncState` | A sync that knows its place asks only for what changed. It has no class in `core/model`, because no rule reads it. Google's cursor is its `syncToken`, and it comes in Stage 7. The cursor for Supabase comes in Stage 8 |
| none | `DayState`, `DayRecord` | Rollover once a day, Catch-up and the streak need them |
| `updatedAt`, `deletedAt` | not in the model | They belong to storage and sync, so the Room entity gets them in Stage 5 |
