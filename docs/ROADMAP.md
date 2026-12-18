# Roadmap

What comes next and what is put off. A pull request marks its own work and adds its link.

**State:** `[ ]` not started · `[x]` built; its link says whether it is merged. **Level** is the effort the work is done
with, explained in [the workflow](WORKFLOW.md#effort).

## Rules that are checked

The rules of this repository were only written down. This work makes them shorter, and makes something fail when they
are broken. Nothing in it changes what the app shows.

### The way of working

| State | Work | Level | Done when |
| --- | --- | --- | --- |
| `[x]` | `CLAUDE.md` split into documents · [#62](https://github.com/enylrad/Azucarillo/pull/62) | medium | Every rule is in one place |
| `[x]` | The general rules and the way of working | medium | A new session can work from what the repository says |
| `[x]` | Guards for Claude, for commits and for the main branches · [#63](https://github.com/enylrad/Azucarillo/pull/63) | high | A wrong message, or a push to `develop`, does not get through |

### Architecture

| State | Work | Level | Done when |
| --- | --- | --- | --- |
| `[ ]` | Who may use what, the glossary and the first decisions, in `docs/adr/` | extra | Each reason comes from the code, a commit or the owner |
| `[ ]` | `quality/`: tests of the architecture, where `LocalizationTest` moves too | extra | Each rule fires when it is broken |
| `[ ]` | `quality/`: broken links and incomplete decisions | high | Neither gets through |
| `[ ]` | `quality/`: hidden debt | high | A pending note, a check silenced without a reason and a test that does not run are refused |

The tests of the architecture watch that:

1. A feature only shows its `*Navigation.kt` and the composables made to be embedded, which are in a list.
2. `core` does not use features.
3. `model/` does not know Compose, Android or the network, and `data/` does not know Compose.
4. Only `core:sync` uses Firebase, and only `core:update` opens connections.
5. Only `core:designsystem` writes raw colors, and nothing uses Material components, except the icons.

### Strictness

| State | Work | Level | Done when |
| --- | --- | --- | --- |
| `[ ]` | Warnings of the compiler and Android Lint as errors | high | A warning stops the build |
| `[ ]` | Simpler code where it is too complex, starting with `core:update` | extra | It behaves the same |
| `[ ]` | detekt, with a reason for each exception | high | It finds nothing, without a baseline |

### Coverage

The 80% is for `model/`, `data/`, view models and geometry. Composables, drawings, `di/` and generated code have no
figure. The classes that only call Android or Firebase, and decide nothing, go in a short list with their reason.

| State | Work | Level |
| --- | --- | --- |
| `[ ]` | Measuring it, with the list of packages that are still below | high |
| `[ ]` | The data of `core:rotation`, sharing its stand-ins with the features | extra |
| `[ ]` | Firestore behind an interface in `core:sync`. The documents, the keys and the access rules stay the same | max |
| `[ ]` | `SyncRepository`, with two phones over a made-up server | extra |
| `[ ]` | Backups | extra |
| `[ ]` | Updates | high |
| `[ ]` | Reminders and preferences | high |
| `[ ]` | View models of home, sites, fingers and the editor | high |
| `[ ]` | View models of history, settings, pairing and updates | high |

**Done when** no package is below 80% and one that falls below stops the build.

## Accepted debt

What is put off on purpose. An entry leaves when it is paid.

| What | Why | Since | Until |
| --- | --- | --- | --- |
| Coverage is not measured, and several packages have no tests | They are written one package at a time | 2026-12-18 | The coverage work above ends |
