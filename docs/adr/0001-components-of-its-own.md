# 0001. The app draws its own components

Date: 2026-11-29 · Status: accepted

## Context

The app is for a child around 10 to 12, and its look has to be fun and game-like without being babyish: glass cards that
glow in the color of the body zone, springs, a mascot and confetti ([the design](../DESIGN.md)).

## Decision

`core:designsystem` draws every component over Compose foundation. Material 3 is not a dependency of any module, so a
screen cannot use it by mistake. From Material there are only the icons, which are plain drawings.

## Discarded alternatives

- **Material 3 with its theme changed.** Its components bring their own shapes, elevation and ripples. The theme changes
  some of them, and the rest would have to be undone one component at a time.

## Consequences

- Every component is written here: text fields, dialogs, switches, toasts.
- What Material gives for free, such as the role a screen reader announces, has to be added by hand.
- A new piece is a component of the design system, not something styled inside a screen.
- Updating Compose cannot change how the app looks through Material.
