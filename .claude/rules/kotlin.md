---
paths:
  - "**/*.kt"
  - "**/*.kts"
---

# Kotlin code

- **Kotlin + Jetpack Compose**, package `es.enylrad.azucarillo`. A comment explains *why*, not
  *what*; KDoc on public APIs.
- **Names say what the value is:** `center`, `radius`, `size`, never `c`, `r`, `s`, also for
  lambda and function parameters. Only `x`/`y` for coordinates, `i` for an index, `it` in a
  short lambda and `e` in a `catch` are fine.
- **Formatting is ktlint's call** (`intellij_idea` style, rules in `.editorconfig`): run
  `./gradlew.bat ktlintFormat` and don't hand-format against it; `ktlintCheck` runs on `check`.
  Lines are at most 120 characters. A call stays on one line while it fits; otherwise one
  argument per line, never half-wrapped. Before breaking a line, pull a computed value into a
  named `val`: it usually reads better than the break. Sibling definitions (the styles of a
  type scale, the colors of a palette) all take the same shape, so they compare at a glance.
  When ktlint would split a line badly (an `if` broken mid-condition, a body left dangling under
  `=`), shorten it with a named `val` instead. Class and function signatures are kept as written
  (`class-signature` and `function-signature` are off): one line if they fit, otherwise one
  parameter per line, with the body opening beside the closing `)`.
- **No magic numbers.** A number says what it is through a name: a design token, a private
  constant at the bottom of the file (`UPPER_CASE` for `Float`/`Int`, `PascalCase` for `Dp`/`Sp`,
  as `private val ThumbSize = 22.dp`), or a platform API that already means it
  (`ChronoField.MINUTE_OF_DAY`, `minusWeeks(1)`, `DEFAULT_BUFFER_SIZE`). A constant gets a KDoc
  when its name can't say why it has that value. Numbers that are data stay data: the
  coordinates of a drawing, the default meal times, a parameter's default value, an entrance's
  stagger index.
- **One source of truth.** A value used twice is named once; repeated code becomes a helper
  (`azSlideIn`/`azSlideOut` for the screen transitions).
- **Modern, typed APIs:** `kotlin.time.Duration` instead of millisecond `Long` overloads, KTX
  helpers (`toDrawable()`), lambda `Modifier.offset {}` for animated values, the SplashScreen API.
- **Warnings are fixed, not silenced.** Lint, ktlint and compiler warnings get fixed; no unused
  imports, parameters or code are left behind. ktlint's `no-unused-imports` (turned on in
  `.editorconfig`) only matches names: an import whose name also appears elsewhere, such as a
  named argument (`size = ...`), slips past it. Run Android Studio's Optimize Imports on the
  changed files before committing. An error only the IDE shows (Android Studio's bundled Kotlin
  older than the project's) is explained, not hidden with `@OptIn`.
