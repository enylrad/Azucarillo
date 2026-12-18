# Architecture

Multi-module, split by feature, with the shared build setup in `build-logic` convention plugins.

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

Rules:

- **Dependencies point inwards.** `app` → `feature:*` → `core:*`. Core modules never depend on
  features; nothing depends on `app`. A feature may use another feature only through a public
  composable meant to be embedded (as `feature:settings` does with `UpdateSettingsSection`,
  and home and control with `InjectionEditor`).
- **Inside a module, layers by package:** `model/` (pure types and logic), `data/` (I/O,
  repositories), `ui/` or a screen package (ViewModel + composables). `data` never imports UI.
- **A finger is never a `Zone` or a `Site`.** Fingertips have their own types, so nothing that
  records an injection can offer one; both rotations share their rules through `Round`.
- **The rotation rules live only in `core:rotation/model`** (pure Kotlin, fully unit-tested):
  order, skipping turned-off points, undo, suggested meal, streaks. Screens never re-implement them.
- **Template geometry lives only in `core:bodymap/TemplateGeometry`.** The home, sites and control
  screens all draw from it, so a point is always in the same place. The fingertips' places live only
  in `core:bodymap/HandGeometry`: palms facing the child, left hand on the left, thumbs outwards.
- **Screens** follow route → stateless content: the public/route composable gets its ViewModel
  with `hiltViewModel()` and passes plain state and callbacks to a private content composable,
  which is the one previews and tests use. Every content composable has previews ([Design → Previews](DESIGN.md)).
- **ViewModels** expose `StateFlow` or Compose state and take events; they never hold a `Context`
  and return text as `UiText` or resource ids, not as built strings.
- **Navigation** is type-safe: each feature declares `@Serializable` routes and a
  `NavGraphBuilder.<name>Screen(...)` extension plus `NavController.navigateTo<Name>()`, and
  `app/navigation/AzucarilloNavHost.kt` wires them.
- **DI** is Hilt with KSP. Bind interfaces in a `di/` Hilt module of the module that implements
  them.
- **Versions** live only in `gradle/libs.versions.toml`. `minSdk` is 26 (Android 8): guard newer
  APIs with `Build.VERSION.SDK_INT` checks.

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
