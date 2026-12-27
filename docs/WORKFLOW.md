# Workflow

How a change goes from an idea to `develop`, so that the last one is as good as the first.

## Sessions

**One session per pull request, and a different one to review it.** Every message sends the whole conversation again: a
long session spends more and answers worse.

| Situation | Do |
| --- | --- |
| Correcting the same pull request, context under 50% | Stay |
| Another pull request | New session |
| Two failed corrections of the same thing | New session, saying what was tried |
| The conversation was compacted | Finish the step, then a new session |

Anything a new session needs to know must be in the repository: if it is only in a conversation, it does not exist.

## Effort

The [roadmap](ROADMAP.md) says the effort level of each piece of work, and the session is set to it before starting.
Work that is not there takes it from this table.

| Level | For |
| --- | --- |
| medium | Copying, adapting and documenting with clear rules |
| high | Building something already decided: Gradle, screens, ordinary tests |
| extra | Logic with many cases, reminders, backups, and ordinary reviews |
| max | What is expensive to undo: stored data and its migrations, encryption and sharing, where to inject |

In configuration files, extra is written `xhigh`.

## The cycle of a change

1. **Plan.** What changes and how it is split. What is not clear is asked before writing code.
2. **Build.** The model with its tests, the data, and the screens with their previews. A fix starts with a test that
   fails without it.
3. **Self-check.** Every check, the app used as the child and as a parent would, and the whole diff read again.
4. **Open the pull request**, with the documents updated in it.
5. **Review** in another session, which reads but does not edit.
6. **Correct** with new commits. The owner approves and merges.

A review looks, in this order, for: something that could mislead about where to inject; stored data that would stop
loading; data that could leave the phone unencrypted; a case that was not considered; a responsibility in the wrong
place; code that could be simpler. Each finding says its file, what would go wrong and whether it blocks.

## Checks

| Moment | What is checked |
| --- | --- |
| Claude runs a command | It does not skip the hooks, rewrite pushed history, push to the main branches, approve or merge |
| `git commit` | The branch, the message, and the style of the Kotlin code |
| `git push` | The branch, that nothing is left uncommitted, the tests, the rules of `quality/`, ktlint, Android Lint and the debug build. If only documents change, just the guards' tests |
| Pull request | All of it again, on a clean machine, with its title and the Firestore rules tests. It cannot be merged without it |

The hooks are in `.githooks/` and need [Node.js](https://nodejs.org) 24. Turn them on once per clone:

```
git config core.hooksPath .githooks
```

If a push takes more than 3 minutes, what is slow moves to the pull request.

**On GitHub** they run as CI (`.github/workflows/ci.yml`, job `checks`) on every pull request, whatever its base, and on
every push to `develop` and `master`. A ruleset on both branches requires a pull request and a green `checks`, and blocks
force pushes and deletion; `develop` only allows squash merges and `master` only merge commits. It requires no approval,
since GitHub doesn't let the author approve their own pull request: the owner reads and merges every one.

The repository is public and takes issues, but no outside pull requests for now (`CONTRIBUTING.md`): pull requests are
limited to collaborators, and wiki, projects and discussions are off. Issues use the two forms in
`.github/ISSUE_TEMPLATE` (blank issues are off), both warning that issues are public and must carry no real data about
the child.

## Pull requests

What [git.md](../.claude/rules/general/git.md) doesn't say, because it is about this repository:

- **What doesn't count** towards the 400 lines: Room schemas (`core/rotation/schemas`),
  `firebase/test/package-lock.json`, `release-notes/` and the `values-es`/`values-ca` copies of new strings.
- **GitHub collapses the Room schemas and `firebase/test/package-lock.json`** in the diff (`.gitattributes`). Open the
  lockfile whenever it changes: a swapped dependency hides there.
- **`develop` takes squash merges only**, and the title of the pull request is the commit that stays.
- **A stack** is merged in order: `core:*` model and its tests → `data` → the `feature:*` screen. After a squash merge
  the next pull request shows the merged commits again, so AI assistants merge `develop` into the next branch, up the
  stack, and push; no branch is rebased.
- **Screenshots** have a *before* only if the screen already existed, and previews cover its other states. They are taken
  on the emulator with sample data, never the child's real data. `gh` can't upload images: an AI assistant uploads them
  through the owner's browser, or opens the pull request as a draft and hands the files over.
- **Never `gh pr create --fill`**: the description is the template, filled in. It is a draft while it isn't ready.

## Commits

- **Types:** `feat`, `fix`, `refactor`, `perf`, `docs`, `test`, `build`, `ci`, `chore`, `revert`.
- **Scopes** (optional): a module or area, such as `app`, `rotation`, `bodymap`, `reminders`, `home`, `sites`, `history`,
  `settings`, `update`, `designsystem`, `i18n`, `release`.
- **Summary:** lowercase, imperative ("add", not "added"), no final period, 72 characters at most.
- **Body** (optional): plain technical prose that explains what changed and why, wrapped at 72 characters.

```
feat(home): show the body next to the template
fix(rotation): skip a turned-off point that was the next one
docs: describe the release flow
chore(release): 0.2.0
```

## Build and test

Gradle needs Android Studio's JDK:

```
export JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"     # Git Bash
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"     # PowerShell
```

- **Everything a push checks with Gradle:** `./gradlew.bat check :app:assembleDebug`.
- **Unit tests:** `./gradlew.bat testDebugUnitTest :core:common:test`.
- **The rules of the repository:** `./gradlew.bat :quality:test`. They read every file that git tracks or would track,
  and say the file, what it uses and the rule it breaks.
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

Changes to the rotation, the templates or the body map are also checked on the emulator: the highlighted side and point
must match the child's real left and right.

## Documents

| Document | When it changes |
| --- | --- |
| `CLAUDE.md` and `.claude/rules` | A rule was missing, or is not needed any more |
| `docs/VISION.md` | The owner changes what Azucarillo is for |
| `docs/ARCHITECTURE.md`, `docs/DESIGN.md` | In the pull request that changes the architecture or the look |
| `docs/GLOSSARY.md` | A concept appears |
| `docs/adr/` | With the decision. Never rewritten: superseded |
| `docs/ROADMAP.md` | In every pull request that finishes a piece of work, and when something is put off |
| `docs/WORKFLOW.md` | Something in the process failed |
| `docs/RELEASING.md`, `docs/SHARING.md` | How to publish, or how sharing works, changes |

`.claude/rules/general/` names nothing of this repository, so it can be copied to another. A new rule goes there only if
it would be true with another language and another product.
