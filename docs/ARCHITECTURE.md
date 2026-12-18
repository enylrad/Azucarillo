# Architecture

How Azucarillo is built and where each thing goes. The reasons behind what is surprising are in the
[decisions](adr/README.md), and the names in the [glossary](GLOSSARY.md).

## The idea

Two rotations say where the next use goes: one per body zone for the injections, and one for the fingers of the blood
sugar check. Their rules are pure Kotlin in `core:rotation/model`, and the rest shows them, stores them or shares them.

```
child's phone    screen ──► ViewModel ──► repository ──► rotation rules ──► Room and DataStore
                                              │
                                              ├──► backup file, where the family chose
                                              └──► sealed documents in Firestore
                                                          │
parent's phone   screen, only looking ◄── its own copy ◄──┘
```

## The modules

Split by feature, with the shared build setup in the convention plugins of `build-logic`.

```
app/                 Assembles the app: Application, MainActivity, nav graph, DI for AppInfo, signing.
build-logic/         azucarillo.android.application / .library / .compose / .feature,
                     azucarillo.hilt, azucarillo.jvm.library. Shared build settings go here.
core/backup          Backups to files the user picks: the versioned JSON format, export/import
                     and the daily automatic copy into a chosen folder (keeps the newest 7).
core/bodymap         Compose drawings: the body map, the two templates, site marks and names.
core/common          Pure Kotlin (no Android): AppInfo, version comparison, plain helpers.
core/crypto          TokenCipher: seals stored credentials with an Android Keystore key.
core/designsystem    Theme, reusable components, mascot and confetti. No business logic.
core/preferences     The user's app-wide choices (theme, role, a parent's alerts).
core/reminders       Meal alarms: the child's reminders and a parent's missed-injection alerts,
                     their notification channels, boot/time-change receivers.
core/rotation        The rotation model (zones, sites, fingers, order, meals, history) and its data:
                     DataStore for cursors, turned-off points and meal plan; Room for injections.
core/sync            Sharing with the parents' phones: end-to-end encryption, the pairing code,
                     and the Firestore sync (the child's phone uploads, a parent's mirrors).
core/ui              UI helpers shared by features, such as UiText.
core/update          The updater's model and data: GitHub Releases, download, PackageInstaller.
feature/home         Start destination: today's meals, zone picker, next injection, "Done" button.
feature/fingers      Blood sugar checks: the next finger on the two hands and its "Done" button, and
                     the setup: turn fingers on or off, choose the next one, start over.
feature/sites        Injection points: turn points on or off, choose the next one, start over.
feature/pairing      Sharing with the parents: the first-run choice (child's phone or a parent's),
                     the child's QR and "My parents" block in Settings, a parent's scanner.
feature/history      Control: a map tab (body and templates colored by recency) and a history
                     tab by month. The blood sugar checks' history, with the hands as its map,
                     shares everything else with it (`HistoryContent`, `HistoryViewModel`).
feature/editor       The dialogs to fix or delete a recorded injection (embedded by home and control) or
                     a blood sugar check (embedded by its history).
feature/settings     Settings: points, reminders, theme, language, version, backup, the updater
                     block.
feature/update       Updater UI: the update dialog and the Settings block.
```

## Who may use what

1. **Dependencies point inwards:** `app` → `feature:*` → `core:*`. The core does not use features, and nothing uses
   `app`.
2. **A feature only shows its `*Navigation.kt` and the composables made to be embedded.** Everything else is
   `internal`, so the compiler hides it from the other modules.
3. **`model/` does not know Compose, Android or the network**, and `data/` does not know Compose.
4. **Only `core:sync` uses Firebase, and only `core:update` opens connections.** Nothing else talks to a server.
5. **Only `core:designsystem` writes raw colors**, and nobody uses Material components, except the icons
   ([0001](adr/0001-components-of-its-own.md)).

These are the composables made to be embedded, and who embeds them:

| Composable | Of | Embedded by |
| --- | --- | --- |
| `InjectionEditor` | `feature:editor` | `feature:home`, `feature:history` |
| `MeasurementEditor` | `feature:editor` | `feature:history` |
| `FollowingNote` | `feature:pairing` | `feature:home` |
| `SharingSettingsSection` | `feature:pairing` | `feature:settings` |
| `UpdateSettingsSection` | `feature:update` | `feature:settings` |
| `PairingGate` | `feature:pairing` | `app` |
| `UpdateDialogHost` | `feature:update` | `app` |

## What lives in one place

- **The rotation rules, in `core:rotation/model`**: order, skipping turned-off points, undo, suggested meal, streaks.
  Screens never re-implement them.
- **Template geometry, in `core:bodymap/TemplateGeometry`.** The home, sites and control screens all draw from it, so a
  point is always in the same place. The fingertips' places live only in `core:bodymap/HandGeometry`: palms facing the
  child, left hand on the left, thumbs outwards.
- **A finger is never a `Zone` or a `Site`** ([0004](adr/0004-a-finger-is-not-an-injection-point.md)). Both rotations
  share their rules through `Round`.
- **Versions, in `gradle/libs.versions.toml`.** `minSdk` is 26 (Android 8): guard newer APIs with
  `Build.VERSION.SDK_INT` checks.

## Inside a module

| Folder | Holds |
| --- | --- |
| `model/` | Pure types and rules |
| `data/` | What it reads or keeps: repositories, stores, tables |
| `ui/`, or a folder per screen | The ViewModel and its composables |
| `di/` | The Hilt module that binds its interfaces |

- **Screens** follow route → stateless content: the public/route composable gets its ViewModel with `hiltViewModel()`
  and passes plain state and callbacks to a private content composable, which is the one previews use
  ([Design → Previews](DESIGN.md)).
- **ViewModels** expose `StateFlow` or Compose state and take events; they never hold a `Context` and return text as
  `UiText` or resource ids, not as built strings.
- **Navigation** is type-safe: each feature declares `@Serializable` routes and a `NavGraphBuilder.<name>Screen(...)`
  extension plus `NavController.navigateTo<Name>()`, and `app/navigation/AzucarilloNavHost.kt` wires them.
- **Dependency injection** is Hilt with KSP. Interfaces are bound in the module that implements them.

## Where each thing goes

| Need | Where |
| --- | --- |
| A rule about which point comes next, or about meals | `core:rotation/model`, with its tests |
| Something drawn over the body, a template or the hands | `core:bodymap` |
| A color, a shared measure, a timing or a component | `core:designsystem` |
| Something to remember about the user's choices | `core:preferences` |
| A new kind of data about the child | `core:rotation`, and then the backup format and `SyncDocuments`, which have to keep reading the old one |
| Something a notification says | `core:reminders` |
| A screen | Its feature, or a new one |

## Adding a feature module

1. Create `feature/<name>/build.gradle.kts`:
   ```kotlin
   plugins { alias(libs.plugins.azucarillo.android.feature) }
   android { namespace = "es.enylrad.azucarillo.feature.<name>" }
   ```
2. `include(":feature:<name>")` in `settings.gradle.kts` and add it to `app/build.gradle.kts`.
3. Code under `src/main/kotlin/es/enylrad/azucarillo/feature/<name>/`, with `<Name>Navigation.kt`.
4. Strings in `src/main/res/values/strings.xml`, `values-es/strings.xml` and `values-ca/strings.xml`.
5. Register its screen in `AzucarilloNavHost`.
