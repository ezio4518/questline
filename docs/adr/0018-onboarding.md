# 18. The first start asks for nothing that the user can't skip

**Status:** In use. Claude's choice, open for a veto in the review.

## Context

The product spec (F1) wants a new user on Today in less than 90 seconds, with every permission skipped if they like.

## Options

| Question | Choice | Why |
|---|---|---|
| Is a login needed? | **No**, "Start without an account" is the second button | All of the app works on the phone alone. Backup is one tap away in Settings |
| Who sees the pages? | **Only a user without tasks**, who never answered an offer on Today | A user of an older version knows the app |
| What about a new phone? | After the login **only the page with the permissions** | The settings and the tasks come from the backup, the permissions can't |
| What if a permission is refused? | It is off, and **Today doesn't offer it again** | F1 allows no nagging. Settings has all of them |

## What follows

- `AppSettings.intro` is `UNKNOWN` until the app has looked once. It belongs to this phone and isn't synced
- "How Questline works" in Settings opens the pages again
- An app test starts with `SampleTasks`, which has the pages done
