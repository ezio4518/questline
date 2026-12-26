# 2. Supabase for login and sync

**Status:** Accepted by the owner, 26 October 2026.

## Context

A new phone has to get the tasks back. The running cost has to be zero.

## Options

| Option | Why, or why not |
|---|---|
| **Supabase** | Real Postgres, open source, can be hosted by ourselves |
| Firebase | Never pauses and is older, but it is no SQL and can't be moved |
| Own Ktor server | Somebody has to run it |
| Backup to Drive only | No sync between two devices |

The bold one is the choice.

## What follows

- The free plan pauses a project after about 7 quiet days, so a daily ping has to keep it awake
- The sync logic is our own, behind `SyncClient`. The database on the phone stays the truth
