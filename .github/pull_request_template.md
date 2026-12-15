<!--
Pull requests come from the owner's own branches; outside contributions aren't accepted for now (see CONTRIBUTING.md).
Keep it reviewable in one sitting: one topic, about 400 hand-written lines. Delete the sections that don't apply.
-->

## What and why

<!-- What changes, and the problem or goal behind it. Link the issue or the previous PR, if any. -->

## How to review

<!-- Where to start, which commits are mechanical (moves, renames, formatting), what needs a closer look. -->

## Testing

<!-- What was run and checked, and what wasn't. -->

- [ ] `./gradlew.bat testDebugUnitTest :core:common:test`
- [ ] `./gradlew.bat ktlintCheck :app:assembleDebug`
- [ ] Checked on the emulator, API:

<!-- The emulator check is required for the rotation, templates or body map: the highlighted side and point
match the child's real left and right. -->

## Screenshots

<!-- Only if the change shows: the screen in light and dark, with a before if it already existed. Otherwise delete this section. -->

| | Before | After |
| --- | --- | --- |
| Light | | |
| Dark | | |

## User-facing change

<!-- One line for the release notes, or "None". -->

## Stack

<!-- Part of a chain of PRs? Link the previous and the next one. Otherwise delete this section. -->

## Checklist

- [ ] One topic, about 400 hand-written lines at most
- [ ] Every commit builds on its own and follows Conventional Commits
- [ ] Self-reviewed the whole diff: no debug leftovers, commented-out code or unused imports
- [ ] New or changed screens and components have previews in light and dark
- [ ] New text in `values`, `values-es` and `values-ca`
- [ ] Saved data still loads (backup format, Room migration with a test), or nothing stored changed
