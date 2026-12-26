# 15. Crashlytics for crashes, PostHog for events

**Status:** Accepted by the owner, 26 October 2026.

## Context

We want to see crashes, and which features get used. The running cost has to be zero, and no task title may leave the phone.

## Options

| Option | Why, or why not |
|---|---|
| **Firebase Crashlytics** | Free without a limit |
| Sentry | The free plan has a limit for each month, and one app that crashes in a loop uses it up |
| **PostHog** | Answers the questions of the product spec, open source, can be hosted by ourselves |
| Google Analytics | Its screens are made for marketing. It may be on in our Firebase project, but the app doesn't contain it |

The bold ones are the choice.

## What follows

- Two services, each behind a port of our own: `Logger` and `Analytics`
- We take the message out of every error before it is sent, because it can repeat a task title
- `google-services.json` is not in the public repository. A build without it reports no crashes
