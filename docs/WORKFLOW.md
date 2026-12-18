# Workflow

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
