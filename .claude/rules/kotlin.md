---
paths:
  - "**/*.kt"
  - "**/*.kts"
---

# Kotlin code

What [code.md](general/code.md) says, in Kotlin. The package is `es.enylrad.azucarillo`, and public APIs have KDoc.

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
- **A number's name** is a design token, a private constant at the bottom of the file (`UPPER_CASE`
  for `Float`/`Int`, `PascalCase` for `Dp`/`Sp`, as `private val ThumbSize = 22.dp`), or a platform
  API that already means it (`ChronoField.MINUTE_OF_DAY`, `minusWeeks(1)`, `DEFAULT_BUFFER_SIZE`). A
  constant gets a KDoc when its name can't say why it has that value. Numbers that are data stay
  data: the coordinates of a drawing, the default meal times, a parameter's default value, an
  entrance's stagger index.
- **Modern, typed APIs:** `kotlin.time.Duration` instead of millisecond `Long` overloads, KTX
  helpers (`toDrawable()`), lambda `Modifier.offset {}` for animated values, the SplashScreen API.
- **Unused imports.** ktlint's `no-unused-imports` (turned on in `.editorconfig`) only matches names: an
  import whose name also appears elsewhere, such as a named argument (`size = ...`), slips past it.
  Run Android Studio's Optimize Imports on the changed files before committing. No unused parameters
  or code are left behind either.
- **An error only the IDE shows** (Android Studio's bundled Kotlin older than the project's) is
  explained, not hidden with `@OptIn`.
