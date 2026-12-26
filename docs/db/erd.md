# Data model, version 1

The entities in `core/model`, as tables in Room (`core/data`). In Supabase each row is one JSON body in `sync_row` ([decision 17](../adr/0017-sync.md)). Where this differs from the draft schema in `docs/ENGINEERING.md` section 2, this file is newer. The differences are listed at the end.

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
        instant updatedAt
        instant deletedAt "a deleted row stays, for the sync"
    }
    PUSH_EVENT {
        text id PK
        text taskId FK
        instant at
        date fromDate
        date toDate
        bool auto
        instant updatedAt
        instant deletedAt
    }
    CHECKLIST_ITEM {
        text id PK
        text taskId FK
        text title
        text rank
        bool done
        instant updatedAt
        instant deletedAt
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
        date lastLockInDate
        date lastWrapUpDate
    }
    DAY_RECORD {
        date date PK
        int mainTotal
        int mainDone
    }
    SYNC_BASE {
        text kind PK "the table"
        text id PK
        text body "the row as the server has it, as JSON"
    }
    SYNC_STATE {
        text userId "the account that SYNC_BASE belongs to"
        int revision "the newest push that this phone has seen"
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

## How it is stored

- `EVENT_ITEM` has no table, because Android keeps the events ([decision 16](../adr/0016-phone-calendar.md)). The other tables of the app are in version 1. Version 2 adds `idx_task_closed`. Version 4 adds the two tables of the sync, and drops `idx_task_updated`, because the sync compares rows and not times.
- A date is text (`2026-12-25`), so it sorts by day. An instant is a number of milliseconds.
- Each version of the tables is saved as JSON in `core/data/schemas`. A released version never changes. A change to the tables is a new version with a migration.

| Index | Name | For |
|---|---|---|
| Task (`plannedDate`, `tier`, `rank`) | `idx_task_day_tier_rank` | `tasksInUse`: what is planned since the last rollover |
| Task (`closedAt`) | `idx_task_closed` | `tasksInUse`: the open tasks, and those closed since the last rollover |
| Task (`repeatOf`) | `idx_task_repeat_of` | The foreign key: SQLite looks for repeats when a task's row is replaced |
| PushEvent (`taskId`, `at`) | `idx_pushevent_task_at` | The push history of a task, and its foreign key |
| ChecklistItem (`taskId`, `rank`) | `idx_checklist_task_rank` | The checklist of a task, and its foreign key |

Postgres must sort `rank` with `COLLATE "C"`, as SQLite does by default.

## Differences from the draft schema

| Draft | Now | Why |
|---|---|---|
| `plannedDate` always set | can be null | A Vault task has no date |
| `reminderAt` | `reminderTime`, a clock time | The reminder moves with the task's day |
| `status`, `outcome?`, `completedAt?` | one sealed `TaskStatus` | The three can't disagree |
| `start`, `end`, `allDay` | one sealed `EventTime` | All-day events hold dates, and the others hold instants |
| none | `needsDecision`, `overdue`, `untouchedDays`, `repeatOf` | Final Boss, the red tag, Bonus to Vault, and Undo of a repeat need them |
| none | `SyncState`, `SyncBase` | A sync that knows its place asks only for what changed, and the last synced row shows who changed what. They have no class in `core/model`, because no rule reads them |
| none | `DayState`, `DayRecord` | Rollover once a day, Catch-up and the streak need them |
| `updatedAt`, `deletedAt` | not in the model | They belong to storage and sync, so only the Room entities have them |
