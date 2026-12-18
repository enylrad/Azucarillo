# Instructions for AI agents

The rules for working on this repository start in [CLAUDE.md](CLAUDE.md), which says which document has
each of the rest. Read it before making any change, then what your task needs, and follow it. Before
writing Kotlin or a text, read [kotlin.md](.claude/rules/kotlin.md) or [strings.md](.claude/rules/strings.md).

The essentials:

- Start every change on a new `feature/<name>` branch from `develop`; it reaches `develop` through
  a pull request. Never commit to `develop` or `master` directly.
- Everything about code is in English: code, comments, commits (Conventional Commits), branches,
  pull requests and docs. No `Co-Authored-By` or any AI attribution in commits or pull requests.
- Pull requests are reviewable in one sitting (one topic, about 400 hand-written lines) and fill in
  the template. The owner approves and merges every pull request; AI assistants never do.
- User-visible text goes to string resources in English (`values`), Spanish (`values-es`) and
  Valencian (`values-ca`).
- The rotation rules live in `core:rotation/model` and the template geometry in
  `core:bodymap/TemplateGeometry`; never duplicate them in a screen.
- Ask the owner before publishing a release. Releases come from `master` through
  `scripts/publish-release.ps1`, which keeps every release but the APK only on the newest three.
