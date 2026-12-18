# Working on Azucarillo

Rules for anyone, people or AI assistants, changing this repository. Claude Code loads this file on
its own; other tools read `AGENTS.md`, which points here.

Azucarillo is an Android app that tells a child with type 1 diabetes where their next insulin injection goes.

## Where things are

Read what the task needs, not everything.

| To | Read |
| --- | --- |
| Know what the app does | [docs/VISION.md](docs/VISION.md) |
| Decide where code goes, or add a module | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| Build or change a screen or a component | [docs/DESIGN.md](docs/DESIGN.md) |
| Write Kotlin | [.claude/rules/kotlin.md](.claude/rules/kotlin.md) |
| Write or translate a text | [.claude/rules/strings.md](.claude/rules/strings.md) |
| Build, test or know what is checked | [docs/WORKFLOW.md](docs/WORKFLOW.md) |
| Publish a version, or handle a secret | [docs/RELEASING.md](docs/RELEASING.md) |
| Work on sharing, Firebase or the parents' phones | [docs/SHARING.md](docs/SHARING.md) |

Claude Code loads the two files of `.claude/rules` on its own when a task touches Kotlin or a text.

## Constraints that shape every feature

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

## Always

- **Everything about code is in English:** identifiers, comments, commits, branch names, pull
  requests and the repository's docs and templates. Only the translated user-facing strings are in
  other languages.
- **When something is fixed, sweep the whole project** for the same pattern before calling it
  done.
- **Saved data must keep loading.** The rotation, turned-off points, meal plan and history must
  survive every update, and every backup file must keep importing (`BackupCodec`, format 1). If a
  stored format changes, read the old one too, and add a test; Room schema changes need a
  migration (schemas are exported to `core/rotation/schemas`).
- **Never commit** `keystore.properties`, `keystore/`, `local.properties`, tokens or other secrets.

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
- **A new or changed screen or component carries its previews** (see [Design → Previews](docs/DESIGN.md)): a pull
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
