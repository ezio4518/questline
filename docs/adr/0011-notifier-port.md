# 11. Notifications go through a port

**Status:** In use. Claude's choice, open for a veto in the review.

## Context

What is said and when is a rule. How the phone says it is Android code.

## Options

| Option | Why, or why not |
|---|---|
| **`Notifier` and `AlarmClock` in `core:notices`** | Tests run days in a second, without a phone. iOS brings its own two classes |
| Android code that asks the rules | Only testable on an emulator |

The bold one is the choice.

## What follows

- `androidSystem` holds channels, buttons and permissions, and no decision
