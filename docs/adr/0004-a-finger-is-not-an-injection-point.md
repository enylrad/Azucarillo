# 0004. A finger is not an injection point

Date: 2026-12-15 · Status: accepted

## Context

The blood sugar checks need a rotation of their own: which finger to prick next. Its rules are the ones of the
injections: an order that starts over, points that can be turned off, and corrections.

## Decision

- A fingertip has its own type, `Fingertip`. It is neither a `Zone` nor a `Site`.
- Both rotations share their rules through `Round`, which does not know what kind of point it has.
- Each has its own repository, its own cursor and its own table, so neither can move the other.

## Discarded alternatives

- **The fingers as a fourth zone.** A zone appears in the picker of the home screen, in the editor and in the injection
  points, so an insulin injection could end up recorded on a finger
  ([#44](https://github.com/enylrad/Azucarillo/pull/44)).

## Consequences

- The compiler refuses a finger where an injection point is expected.
- The screens of both have a similar shape and share what they can, such as the history, through generic code.
- The stored names, such as `INDEX_LEFT`, cannot change once they are released.
