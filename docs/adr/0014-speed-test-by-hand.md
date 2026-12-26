# 14. The speed test runs by hand, and there is no LeakCanary

**Status:** In use. Claude's choice, open for a veto in the review (#23).

## Context

The panel has to open in under 200 ms and must not collect memory.

## Options

| Option | Why, or why not |
|---|---|
| **Macrobenchmark before a release** | The same machine each time, so two runs can be compared |
| Macrobenchmark on GitHub | An emulator on a shared machine jumps too much to stop a PR with |
| LeakCanary | A second icon in the debug app. Windows and views were counted by hand instead, and nothing piled up |

The bold one is the choice.

## What follows

- Nobody notices a slower panel until somebody runs the test
