# Working on Azucarillo

Azucarillo is an Android app that tells a child with type 1 diabetes where their next insulin injection goes.

This file is about Azucarillo, for anyone, people or AI assistants, who changes it. The rules that hold in any repository
of the owner (working together, code, tests, git) are in `.claude/rules/general/`. Claude Code loads both; with another
assistant, read them.

## Where things are

Read what the task needs, not everything.

| To | Read |
| --- | --- |
| Know what the app does | [docs/VISION.md](docs/VISION.md) |
| Name anything | [docs/GLOSSARY.md](docs/GLOSSARY.md), always |
| Decide where code goes, or add a module | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| Know why something is the way it is | [docs/adr/](docs/adr/README.md) |
| Build or change a screen or a component | [docs/DESIGN.md](docs/DESIGN.md) |
| Write Kotlin | [.claude/rules/kotlin.md](.claude/rules/kotlin.md) |
| Write or translate a text | [.claude/rules/strings.md](.claude/rules/strings.md) |
| Follow the process, build, test, or open a pull request | [docs/WORKFLOW.md](docs/WORKFLOW.md) |
| Know what comes next, or put something off | [docs/ROADMAP.md](docs/ROADMAP.md) |
| Publish a version, or handle a secret | [docs/RELEASING.md](docs/RELEASING.md) |
| Work on sharing, Firebase or the parents' phones | [docs/SHARING.md](docs/SHARING.md) |

Claude Code loads `kotlin.md` and `strings.md` on its own when a task touches Kotlin or a text.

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
- **Saved data must keep loading.** The rotation, turned-off points, meal plan and history must
  survive every update, and every backup file must keep importing (`BackupCodec`, format 1). If a
  stored format changes, read the old one too, and add a test; Room schema changes need a
  migration (schemas are exported to `core/rotation/schemas`).

## What is particular here

- Branches start from `develop`: `feature/<name>`, or `fix/`, `docs/`, `build/` or `release/<version>`.
  `master` holds released versions only, and every commit on it is a tagged release.
- Pull requests into `develop` are squashed; releases reach `master` with a merge commit. A release is installed on the
  child's phone by the app itself, so **always ask the owner before publishing one**.
- The product speaks English, Spanish and Valencian.
- Only the emulator `Test_Phone` is used, and nothing is installed on a real phone without asking first.
- `gh` must act as the `enylrad` account: `$env:GH_TOKEN = gh auth token -u enylrad`.
- **Never commit** `keystore.properties`, `keystore/`, `local.properties`, tokens or other secrets.
