# 6. What happened is told on a SharedFlow

**Status:** In use. Claude's choice, open for a veto in the review.

## Context

Analytics, Catch-up and the Undo bar want to know what a command did, without the command knowing them.

## Options

| Option | Why, or why not |
|---|---|
| **`Quests.results`, a SharedFlow** | A new listener needs no change in the rules |
| Calls from `Quests` to each of them | `core:data` would depend on analytics and on screens |
| A table of events | Survives the end of the app, but nobody needs that so far |

The bold one is the choice.

## What follows

- A result that nobody listens to is gone. Who needs all of them starts before the first command
