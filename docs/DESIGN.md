# Design

The look is made for a child around 10 to 12: **fun and game-like, never babyish**. Every screen is built
from the app's own design system in `core:designsystem`; feature modules never use Material 3
components (the dependency isn't even on their classpath). When a design decision isn't covered
here, ask the owner before inventing one.

- **Style: candy + glow.** A softly animated gradient background (violet night in dark, peach and
  pink in light); content on rounded cards; primary actions glow in the accent color; heavy,
  big type.
- **One accent per zone:** orange for the tummy, sky blue for the arms, green for the legs; blood
  red for the blood sugar checks; violet as the brand color, gold for achievements, red for
  destructive actions. A screen sets the app-wide accent with `AppAccent`; `ProvideAccent` overrides
  it locally, as the danger dialog does. Colors come from `AzucarilloTheme.colors` and `accentColors(...)`, never literals in
  features. Every raw color is named once in `AzPalette` (internal to `core:designsystem`); the
  roles in `AzColors` and the accents pick from it, so a new color goes there first.
- **Text over color is white.** What is filled with an accent uses its `fill` (or `gradient`) and is
  written on in `colors.onAccent`, white in both themes. Accent text, icons and edges use `main`,
  which the dark theme makes light. A button without a fill is written in `label`, white on the
  dark theme, with the accent on its icon and edge. A new accent picks its colors to fit these rules.
- **What differs between light and dark is decided in the theme** (`AzColors` and the accents),
  opacities included: no component or screen writes `if (isDark)` to choose how it looks.
- **Spacing, borders and press feedback are tokens too.** Gaps and padding come from `AzSpacing`
  (a 2 dp scale, `hairline` to `xxLarge`), border widths from `AzStroke`, and how much a pressed
  element shrinks from `AzMotion.PRESS_*` (surfaces barely, small targets more). A screen never
  writes `spacedBy(16.dp)` or `pressScale(interaction, 0.98f)`.
- **Light and dark themes**, both first-class. The theme follows the system by default and can be
  forced to Light or Dark in Settings.
- **Always animated.** Screens enter with staggered fade/slide (`Modifier.azEntrance`), state
  changes cross-fade (`AnimatedContent`), buttons scale on press (`Modifier.pressScale`), dialogs
  and toasts spring in, the next point pulses. Marking an injection celebrates it: confetti, the
  mascot jumps, a toast with *Undo*. Motion is quick and purposeful.
- **The mascot** is Azucarillo, a sugar cube with a face, drawn in code (`Mascot`), with moods
  for happy, cheering (something to do) and celebrating.
- **Building blocks** (`core:designsystem/component`): `AzScreen`, `AzTopBar`, `AzCard`,
  `AzButton`, `AzIconButton`, `AzSwitch`, `AzSwitchRow`, `AzSegmented`, `AzDialog`,
  `AzToastHost`, `AzTimeStepper`, `AzListRow`, `AzTextField`, `AzProgressBar`, `AzSpinner`,
  `AzText`, `AzIcon`, `SectionHeader`, `Mascot`, `Confetti`, `AzDropButton`; and in `core:bodymap`,
  `BodyMap`, `SiteTemplate` and `HandsMap`. Add a new component there rather than styling one-offs inside a feature.
- **One background.** `MainActivity` draws a single `AzBackground` behind the navigation and
  screens (`AzScreen`) are transparent, so transitions never show a seam or the window.
- **Glows** use `Modifier.glow` (a blurred drop shadow), never `Modifier.shadow`.
- Icons come from `material-icons-extended` (just vector shapes), tinted through `AzIcon`.
- **Previews.** Every screen's stateless content, its dialogs and every public component of
  `core:designsystem` and `core:bodymap` has previews in light and dark (`@PreviewLightDark`), one
  per meaningful state (empty, with data, error…). Small private pieces are seen inside their
  screen's preview. Previews are private, sit beside the composable, are named
  `<Composable>Preview` or `<Composable><State>Preview`, and wrap their content in
  `AzPreviewScreen` (a screen: the theme and the background, since screens are transparent) or
  `AzPreviewColumn` (components, stacked). They show made-up data, never the
  child's: `PreviewRotation` in `core:rotation` for injections, rotation and meal plan,
  `PreviewFingers` beside it for the blood sugar checks, and the
  file's own private values for a feature's state.
