# Working on Azucarillo

Rules for anyone, people or AI assistants, changing this repository. Claude Code loads this file on
its own; other tools read `AGENTS.md`, which points here.

## Purpose

Azucarillo is an Android app for children with type 1 diabetes. It tells the child, very
visually, **where the next insulin injection goes**, following the paper rotation templates the
family's diabetes team gave them:

- **Two templates.** The abdomen template has two lobes with 7 points each (left and right of the
  navel). The thigh template has 7 points and is used once per leg, **and the same template is
  used for the arms**.
- **Three zones, each with its own rotation:** tummy, arms and legs. The child picks the zone; only
  that zone moves on when an injection is marked.
- **Order:** 1 left, 1 right, 2 left, 2 right… 7 right, then back to 1 left. Points turned off in
  the settings are skipped automatically.
- **The rotation only moves** when "Done, I've injected!" is pressed, and that can be undone for a
  few seconds.
- **Five injections a day,** one per meal (breakfast, morning snack, lunch, afternoon snack,
  dinner), each with an optional reminder at a configurable time.
- **Body view "as you see yourself in a mirror":** the child's left is on the left of the screen,
  with big LEFT/RIGHT labels.
- **Control:** a body map and history of where and when each injection was done, colored by how
  recently each point was used.
- **Blood sugar checks:** a second rotation, apart from the injections, says which finger to prick:
  index left, index right, then the middle, ring and little fingers and the thumb. It follows the
  same rules (fingers can be turned off, marking can be undone) but neither rotation moves the
  other, and a check counts for no meal. It records the finger and the time, never the reading, and
  has its own map and history, apart from Control.

Constraints that shape every feature:

- **The user is a child.** Text is short, big and friendly; the next step is always obvious;
  mistakes are easy to undo. Never anything that could mislead about *where* to inject: when in
  doubt, show the body and the template together.
- **Private: no server can read the data.** No accounts, no analytics. The only network calls
  are the updater reading GitHub Releases and, once the family pairs a parent's phone, sharing
  through Firestore, **end-to-end encrypted**: the child's phone seals every document with a
  family key that travels only in the pairing QR, so Firebase only ever holds ciphertext. Phones
  sign in anonymously. Backups are files the user picks with the system picker; the app never
  uploads them.
- **Never medical advice.** The app follows the family's templates and choices; it never suggests
  doses, sites outside the templates or treatment changes. The fingers come from no template: the
  family and their diabetes team decide which ones stay on.
- **Original artwork only.** The body, templates and mascot are drawn in code; never copy the
  artwork or branding of the printed templates.

## Branches

| Branch | Holds | Who writes to it |
| --- | --- | --- |
| `master` | Released versions only. Every commit on it is a tagged release. | Release merges from `develop`. |
| `develop` | The next version, always building and with tests passing. Default branch on GitHub. | Merged pull requests. |
| `feature/<name>` | One feature or fix in progress, branched from `develop`. | The developer. |

- **Every change starts as a new branch** from an up-to-date `develop`:
  ```
  git checkout develop
  git pull
  git checkout -b feature/<short-kebab-name>      # fix/<name> for bug fixes
  ```
- **Never commit directly to `develop` or `master`.** The repository's ruleset blocks it: a branch
  reaches `develop` through a pull request, once CI passes and the owner has reviewed it.
  ```
  git push -u origin feature/<name>
  gh pr create --base develop          # fill in the template; --draft while it isn't ready
  ```
- **The review happens in the pull request, not locally.** When a piece of work is ready, AI
  assistants commit it, push its branch and open the pull request without waiting to be asked.
- **The owner approves and merges every pull request.** AI assistants answer review comments with
  new commits, pushed to the same branch; they never approve, merge or turn on auto-merge.
- `gh` must act as the `enylrad` account: `$env:GH_TOKEN = gh auth token -u enylrad`.
- Keep a branch focused: one feature, its tests and its strings. Unrelated refactors get their own
  branch.

### Pull requests

Every pull request is read line by line, so it has to be reviewable in one sitting:

- **About 400 hand-written changed lines at most.** Room schemas (`core/rotation/schemas`),
  `firebase/test/package-lock.json`, `release-notes/` and the `values-es`/`values-ca` copies of new
  strings don't count. When a change will go past that, plan the split before writing it.
- **GitHub collapses the Room schemas and `firebase/test/package-lock.json`** in the diff
  (`.gitattributes`). Open the lockfile whenever it changes: a swapped dependency hides there.
- **One topic per pull request.** Mechanical changes (formatting, renames, moves, version bumps)
  go in a pull request of their own.
- **Stack only when needed:** a pull request is based on another one's branch only when it can't
  build without it; anything else, such as the topics of a review round, goes against `develop`, and
  what fits in one pull request isn't split into a chain. A stack is merged in order: `core:*` model
  and its tests → `data` → the `feature:*` screen.
- **`develop` takes squash merges only**, so a merged branch's commits aren't in `develop`'s
  history and the next pull request of the stack shows them again. When one is merged, AI assistants
  merge `develop` into the next branch, up the stack, and push; no branch is rebased.
- **Every commit builds on its own** and does one thing; after review, changes go in as new commits.
- **The description is the template** (`.github/pull_request_template.md`), filled in: what and
  why, how to review it, how it was tested, screenshots when the change shows,
  and the line for the release notes. Never `gh pr create --fill`.
- **A new or changed screen or component carries its previews** (see *Design → Previews*): a pull
  request that adds or changes one adds or updates them, in light and dark.
- **Screenshots only when a change shows:** a pull request that changes what a screen shows carries
  that screen in light and in dark, with a *before* only if the screen already existed. Previews
  cover its other states. They are taken on the emulator with sample data (never the child's real
  data) and go in the *Screenshots* table. `gh` can't upload images, so an AI assistant takes
  them, opens the pull request as a draft and hands the files to the owner to drag into the table;
  it stays a draft until they are there.

## Commits

- English only, [Conventional Commits](https://www.conventionalcommits.org): `type(scope): summary`.
- **Types:** `feat`, `fix`, `refactor`, `perf`, `docs`, `test`, `build`, `ci`, `chore`.
- **Scopes** (optional): a module or area, such as `app`, `rotation`, `bodymap`, `reminders`,
  `home`, `sites`, `history`, `settings`, `update`, `designsystem`, `i18n`, `release`.
- **Summary:** lowercase, imperative ("add", not "added"), no final period, 72 characters at most.
- **Body** (optional): plain technical prose that explains what changed and why, wrapped at 72
  characters.
- **One commit per logical change.** Don't mix a feature with an unrelated refactor.
- **No attribution lines.** No `Co-Authored-By`, no "Generated with…", no mention of an AI tool, in
  commits or pull requests.
- Commit and push finished work to its own branch without asking. Never rewrite pushed
  history unless the owner asks for it.

Examples:

```
feat(home): show the body next to the template
fix(rotation): skip a turned-off point that was the next one
docs: describe the release flow
chore(release): 0.2.0
```

## Versions and releases

**One release per batch of work.** Features land in `develop` and ship together; don't release
after every pull request. **Always ask the owner before publishing**: a release is installed on
the child's phone by the in-app updater.

Steps, once the owner agrees:

1. **Version**, on a `release/<versionName>` branch from `develop`. In `app/build.gradle.kts`, add 1
   to `versionCode` and raise `versionName`:
   - minor (`0.1.0` → `0.2.0`) for new features;
   - patch (`0.2.0` → `0.2.1`) for fixes only.
2. **Notes.** Write `release-notes/<versionName>.md`, the text of the update dialog and of the
   GitHub release. It has an `## EN`, an `## ES` and an `## CA` section (the app shows the one
   matching its language), each with one bullet per user-visible change as `- **Topic**: what changed.`,
   short and written for the person using the app.
3. **Check.** Tests and the release build pass (see *Build and test*).
4. **Commit** `chore(release): <versionName>` and open a pull request into `develop`; the owner
   reviews and merges it.
5. **Into master through a pull request, then tag.** The ruleset blocks direct pushes to `master`
   too, so the release goes in as a pull request from `develop`, which the owner merges:
   ```
   gh pr create --base master --head develop --title "chore(release): <versionName>"
   ```
   Once it's merged, tag the merge commit and push the tag:
   ```
   git checkout master
   git pull
   git tag v<versionName>
   git push origin v<versionName>
   git checkout develop
   ```
6. **Publish**, in PowerShell from the repository root, with `master` checked out at the tag:
   ```
   git checkout v<versionName>
   $env:GH_TOKEN = gh auth token -u enylrad
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts\publish-release.ps1
   git checkout develop
   ```
   The script runs the tests, builds the signed APK, installs and opens it on an emulator (AVD
   `Test_Phone`, never a real phone), creates the GitHub release with the APK and the notes, and
   then **removes the APK from every release older than the newest three**: the releases, their
   notes and tags stay, as the version history. It refuses to run
   if the tag isn't pushed, `HEAD` isn't the tag, the tag isn't on `master`, or the tree has
   changes.
   - **Start the emulator first.** If the script has to boot it, it can hang.
   - **Run it as its own `powershell` process, without redirecting its output.** It sets
     `$ErrorActionPreference = "Stop"`, and Gradle prints a harmless "Failed connection handshake"
     on stderr; inside another session or with `2>` that line becomes a fatal error.
7. **Confirm:** `gh release list -R enylrad/Azucarillo` shows the new release as *Latest* with the
   APK, and only the newest three still have one. Close the emulator with `adb emu kill`.

The first install on the child's phone is by hand (the APK from the release). From then on the
in-app updater does it: the repository is public, so it reads the releases without any token.

### Secrets

What each credential is, where it lives, and what someone holding it could do. None is ever in
the repository.

| Secret | Lives in | If it leaks |
| --- | --- | --- |
| Signing keystore | `keystore/` and `keystore.properties`, on the owner's PC and its backup. | APKs that install over Azucarillo as updates. Can't be revoked: guard it. |
| Family key (in the pairing QR) | The family's phones, sealed with `TokenCipher` in `datastore/sync.preferences_pb`. | Reading that child's shared records. Revoke it with "New code" on the child's phone. |
| `app/google-services.json` | The owner's PC, next to the keystore. | Not a secret by itself (it names the Firebase project); access is enforced by the rules and the encryption. Kept out of the repository anyway. |

Losing the keystore means no later version can be installed over the current one, so the owner
keeps a backup of `keystore/` and `keystore.properties`.

Phone stores that hold a credential are left out of Android backups (`backup_rules.xml`,
`data_extraction_rules.xml`); keep it that way for any new one, and seal it with `TokenCipher`.
**Nothing goes to Google's cloud backup**: the app's own backup files keep the data. The rotation
and the injection history do travel in a device-to-device transfer (cable or Wi-Fi, local), so a
new phone set up from the old one keeps them. The automatic
backup's folder permission (`datastore/backup.preferences_pb`) is left out too: it doesn't survive
a reinstall. So is the updater's store (`datastore/updater.preferences_pb`), which only tracks this
install's checks; versions before 0.5.0 kept a GitHub token there, deleted on the first start.

### Firebase (sharing with the parents' phones)

`core:sync` shares the child's data through Firestore; its access rules are in
`firebase/firestore.rules` and `firebase.json` points the CLI at them.

- **Without `app/google-services.json` the app builds the same** with sharing unavailable, so
  tests and debug builds don't need it. The release build for the child's phone needs it.
- **Setting up** (once, done with the Firebase CLI logged in as the owner): create the project
  and the Android app (`firebase projects:create`, `firebase apps:create android ... --package-name
  es.enylrad.azucarillo`), save the app's config to `app/google-services.json` (`firebase
  apps:sdkconfig`), point `.firebaserc` at the project (neither file is committed), and run
  `firebase deploy --only auth,firestore:rules`. `firebase.json` turns on anonymous sign-in and, on
  the first deploy, creates Firestore in `eur3` (Europe; it can't be moved later). Right after
  creating a project that deploy fails with a 403 for a few minutes while the Firestore API
  switches on.
- **Rules change → test them** in the emulator (Java from Android Studio on the `PATH`):
  ```
  firebase emulators:exec --only firestore --project demo-azucarillo "npm --prefix firebase/test test"
  ```
  Run `npm ci` in `firebase/test` first. CI runs these tests on every pull request too. Deploying
  the rules is publishing: ask the owner.
- **Trying sharing on two emulators** without a Firebase project: start the local emulators
  (`firebase emulators:start --only firestore,auth --project demo-azucarillo`), build with
  `./gradlew.bat :app:assembleDebug -Pazucarillo.firebaseEmulator=127.0.0.1`, and on each
  emulator run `adb reverse tcp:9099 tcp:9099` and `adb reverse tcp:8080 tcp:8080`. Apps can't
  use `10.0.2.2` here: they go out through the emulator's Wi-Fi, which doesn't reach the PC. A
  debug build shows a field to paste the pairing code (`azucarillo://pair?...`) instead of
  scanning it.
- **A parent's phone only looks** (`SyncRepository.parentMode`): its data is a mirror of the
  child's, so home, control and settings hide every action that changes it, and the child's meal
  reminders don't ring there. Unlinking deletes the mirror, and so does starting a parent's phone
  that follows no family (restored from a backup, which never carries the family key).
- **A parent's phone warns about a missed injection** (`MealReminders`, Settings → Alerts): an
  alarm at each of the child's meal times plus the parent's wait (30, 60 or 90 minutes) fetches
  the latest data, then notifies if that meal still has no injection. It runs on the parent's
  phone, so no server ever sees the data or needs a key.
- **Every linked phone sees the others**, and a parent's phone notifies when a new one links, so
  a phone nobody expected doesn't go unnoticed. The fix for an unknown one is "New code".
- Shared documents are the backup format split by month (`SyncDocuments`), so the "saved data
  must keep loading" rule covers them too.

## Architecture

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
  which is the one previews and tests use. Every content composable has previews (*Design →
  Previews*).
- **ViewModels** expose `StateFlow` or Compose state and take events; they never hold a `Context`
  and return text as `UiText` or resource ids, not as built strings.
- **Navigation** is type-safe: each feature declares `@Serializable` routes and a
  `NavGraphBuilder.<name>Screen(...)` extension plus `NavController.navigateTo<Name>()`, and
  `app/navigation/AzucarilloNavHost.kt` wires them.
- **DI** is Hilt with KSP. Bind interfaces in a `di/` Hilt module of the module that implements
  them.
- **Versions** live only in `gradle/libs.versions.toml`. `minSdk` is 26 (Android 8): guard newer
  APIs with `Build.VERSION.SDK_INT` checks.

### Adding a feature module

1. Create `feature/<name>/build.gradle.kts`:
   ```kotlin
   plugins { alias(libs.plugins.azucarillo.android.feature) }
   android { namespace = "es.enylrad.azucarillo.feature.<name>" }
   ```
2. `include(":feature:<name>")` in `settings.gradle.kts` and add it to `app/build.gradle.kts`.
3. Code under `src/main/kotlin/es/enylrad/azucarillo/feature/<name>/`, with `<Name>Navigation.kt`.
4. Strings in `src/main/res/values/strings.xml`, `values-es/strings.xml` and `values-ca/strings.xml`.
5. Register its screen in `AzucarilloNavHost`.

## Design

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

## Code and text

- **Kotlin + Jetpack Compose**, package `es.enylrad.azucarillo`. A comment explains *why*, not
  *what*; KDoc on public APIs.
- **Everything about code is in English:** identifiers, comments, commits, branch names, pull
  requests and the repository's docs and templates. Only the translated user-facing strings are in
  other languages.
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
- **When something is fixed, sweep the whole project** for the same pattern before calling it
  done.
- **Strings.** All user-visible text lives in string resources of the module that shows it:
  - `res/values/strings.xml` in English, the default;
  - `res/values-es/strings.xml` in Spanish;
  - `res/values-ca/strings.xml` in Valencian, under the Catalan code `ca` (Android lists it as
    "Català"): Valencian forms (*punxada, xiquet, este, eixir*), not central Catalan.

  All three have exactly the same keys. Counted values use `<plurals>`. Text that must not be
  translated gets `translatable="false"` (such as the app name). Meal names follow Spain:
  *desayuno, almuerzo, comida, merienda, cena* and *desdejuni, esmorzar, dinar, berenar, sopar*.
  Apostrophes are escaped (`l\'app`). The mascot's bubble on home must fit on one line in every
  language.
- **Language** is not chosen inside the app: Android's per-app language setting does it
  (`generateLocaleConfig` in `app/build.gradle.kts`), and Settings links to that system page on
  Android 13+. A new language means a new `values-xx` folder in every module and adding it to
  `localeFilters`.
- **`LocalizationTest`** (in `:app`) fails when a key is missing in any language or when Spanish
  or Valencian text appears in Kotlin sources under `src/main`.
- **Saved data must keep loading.** The rotation, turned-off points, meal plan and history must
  survive every update, and every backup file must keep importing (`BackupCodec`, format 1). If a
  stored format changes, read the old one too, and add a test; Room schema changes need a
  migration (schemas are exported to `core/rotation/schemas`).
- **Never commit** `keystore.properties`, `keystore/`, `local.properties`, tokens or other secrets.

## Build and test

Gradle needs Android Studio's JDK:

```
export JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"     # Git Bash
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"     # PowerShell
```

- **Unit tests:** `./gradlew.bat testDebugUnitTest :core:common:test`.
- **Room migration tests:** `./gradlew.bat :core:rotation:connectedDebugAndroidTest`, with
  `ANDROID_SERIAL` set to the emulator's (`emulator-5554`) so no real phone is touched. They need
  a device, so neither the hooks nor CI run them: run them whenever the schema changes.
- **Code style:** `./gradlew.bat ktlintCheck`; `./gradlew.bat ktlintFormat` fixes it.
- **Android Lint:** `./gradlew.bat lintDebug`. Errors fail the build; fix them, never with a baseline.
- **Debug build:** `./gradlew.bat :app:assembleDebug`.
- **Release build:** `./gradlew.bat :app:assembleRelease` →
  `app/build/outputs/apk/release/app-release.apk`.
- **Smoke test without publishing:** `scripts\publish-release.ps1 -SmokeTestOnly`.
- A debug build can't be installed over a release build (different signatures): uninstall first.

**Git hooks** in `.githooks/` stop what would break `develop`: `pre-commit` runs `ktlintCheck`
when Kotlin is staged, and `pre-push` runs the unit tests, `ktlintCheck`, `lintDebug` and
`assembleDebug`. Turn them on once per clone:

```
git config core.hooksPath .githooks
```

**On GitHub** the same checks, plus the Firestore rules tests in the emulator, run as CI
(`.github/workflows/ci.yml`, job `checks`) on every pull request, whatever its base, and on every
push to `develop` and `master`. A ruleset on both branches requires a pull request and a green
`checks`, and blocks force pushes and deletion; `develop` only allows squash merges and `master`
only merge commits. It requires no approval, since GitHub doesn't
let the author approve their own pull request: the owner reads and merges every one. The repository is
public and takes issues, but no outside pull requests for now (`CONTRIBUTING.md`): pull requests are
limited to collaborators, and wiki, projects and discussions are off. Issues use the two forms in
`.github/ISSUE_TEMPLATE` (blank issues are off), both warning that issues are public and must carry
no real data about the child.

Before opening a pull request, the unit tests and `assembleDebug` pass. Changes to the rotation,
templates or body map are also checked on the emulator: the highlighted side and point must match
the child's real left and right.
