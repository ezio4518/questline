# 19. No Maestro, and no feature flags yet

**Status:** In use, open for a veto. It replaces "Maestro for the happy paths" in the first version of `ENGINEERING.md`.

## Maestro

Maestro taps through the finished app from outside, by a script in YAML.

| | App tests (chosen) | Maestro |
|---|---|---|
| Runs on the real window, database and panel | Yes | Yes |
| Can start with sample tasks, another day or a stopped calendar | Yes, through Koin and the repositories | No, only what a finger can do |
| Three pushes of one task | Sets up the third one | Needs three real days, or a changed clock |
| One more tool and language | No | Yes |

Every step of the planned script has an app test already, and the rules between the days have their own tests.

## Feature flags

A flag turns a feature off for users who have the app already, without an update. PostHog has them for free, so they come with PostHog. Until then the app is with testers, who can install a new build.
