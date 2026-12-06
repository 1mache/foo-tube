---
status: accepted
---

# Account subscriptions mirror the account; Local subscriptions are never touched by sync

The platform account is the source of truth for Subscriptions. On every app open, Account sync makes the set of Account subscriptions equal the account's list: new ones are added, missing ones are removed. Each Subscription remembers whether it is an Account subscription or a Local subscription (made in the app or brought in by Takeout import), and sync never removes a Local subscription. If the account later has a Local subscription's Channel too, it becomes an Account subscription.

We only hold a read-only scope for now, so unsubscribing in the app cannot reach the account. As a result, an Account subscription you remove in the app comes back on the next app open, while a Local subscription you add in the app stays. That asymmetry is deliberate. The planned fix is a write scope that sends subscribe/unsubscribe to the account; after that both kinds stay equal and the distinction can be retired.

## Considered Options

- **Local list as source of truth, apply only platform-side changes since the last sync (snapshot diff).** Rejected: the user wants the account to win.
- **Plain mirror, no origin tracking.** Rejected: a Subscribe tap in the app would be silently deleted on the next sync.
- **Subscriptions read-only in the app while signed in.** Rejected: it takes the Subscribe button away from exactly the user who signs in.
