---
status: accepted
---

# Navigation 3 instead of Navigation Compose

Screens are opened and closed with Navigation 3. The back stack is a plain list of screen keys that we own, with Home always first, so the back rules are ordinary list functions tested without Android. The spec first named Navigation Compose, but Google has since put it in [maintenance mode](https://developer.android.com/jetpack/androidx/releases/navigation): critical fixes only.

All tabs share one back stack, so a tab starts fresh when you return to it. Revisit in step 8, when Channel pages give a tab a place worth remembering; the [multiple back stacks recipe](https://developer.android.com/guide/navigation/navigation-3/recipes/multiple-backstacks) shows how.

The player is not in the back stack. The media notification can open it from anywhere, and the mini-player (step 13) will sit over the tabs.

## Considered Options

- **Navigation Compose.** Rejected: no new features, and tab switching depends on flags that are easy to get wrong.
- **No library.** Rejected: animations, predictive back and saving each screen's state would be ours to write.
