# Decisions

One file per decision that is expensive to undo and that someone could reasonably have taken differently. Numbers are
never reused. An accepted decision is not rewritten: a new one supersedes it, and the old one says by which.

The first ones were taken before this folder existed. Their date is the day they reached the code.

| # | Decision | Status |
| --- | --- | --- |
| [0001](0001-components-of-its-own.md) | The app draws its own components | Accepted |
| [0002](0002-the-server-cannot-read-the-data.md) | The server cannot read the data | Accepted |
| [0003](0003-nothing-in-the-cloud-backup-of-google.md) | Nothing goes to the cloud backup of Google | Accepted |
| [0004](0004-a-finger-is-not-an-injection-point.md) | A finger is not an injection point | Accepted |

## Template

```markdown
# NNNN. Title that states the decision

Date: YYYY-MM-DD · Status: accepted | superseded by NNNN

## Context
## Decision
## Discarded alternatives
## Consequences
```
