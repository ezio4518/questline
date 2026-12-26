# 1. Kotlin Multiplatform, not React Native or Flutter

**Status:** Accepted by the owner, 26 October 2026.

## Context

Android comes first and iOS later. The edge panel, exact alarms and widgets are native code with every tool.

## Options

| Option | Why, or why not |
|---|---|
| **Kotlin Multiplatform with Compose Multiplatform** | One language for rules, data and screens. The owner knows Kotlin from backend work |
| React Native | Needs a JavaScript engine inside the panel's service, which costs memory and time against the 200 ms budget |
| Flutter | The panel stays native anyway, and Dart is one more language |
| Two separate apps | Every rule written twice |

The bold one is the choice.

## What follows

- iOS only compiles so far. No screen has run there
- `rules` and `model` can be used by a Kotlin server one day
