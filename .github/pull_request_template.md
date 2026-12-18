<!--
Pull requests come from the owner's own branches; outside contributions aren't accepted for now (see CONTRIBUTING.md).
Keep it reviewable in one sitting: one topic, about 400 hand-written lines. Delete the sections that don't apply.
-->

## What and why

<!-- What changes, and the problem or goal behind it. Link the issue or the previous PR, if any. -->

## How to review

<!-- Where to start, which commits are mechanical (moves, renames, formatting), what needs a closer look. -->

## Done when

<!-- The "Done when" of its entry in docs/ROADMAP.md or of the task, point by point, with how each one was checked.
The hooks and CI already run the tests: say what else was tried. The rotation, the templates and the body map are also
checked on the emulator: the highlighted side and point match the child's real left and right. -->

## Not checked

<!-- What was not tried, and why. "Nothing" is a valid answer only if it is true. -->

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
- [ ] Every commit passes the checks on its own
- [ ] The tests fail if the behavior breaks
- [ ] I read the whole diff as if somebody else had written it: no debug leftovers or unused imports
- [ ] No real data about the child, also in the screenshots
- [ ] New or changed screens and components have previews in light and dark
- [ ] New text in `values`, `values-es` and `values-ca`
- [ ] Saved data still loads (backup format, Room migration with a test), or nothing stored changed
- [ ] The documents say what is true now
