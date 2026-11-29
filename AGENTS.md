# Instructions for AI agents

The rules for working on this repository (branches, commits, releases, architecture, strings,
build and test) are in [CLAUDE.md](CLAUDE.md). Read it before making any change and follow it.

The essentials:

- Start every change on a new `feature/<name>` branch from `develop`; it reaches `develop` through
  a pull request. Never commit to `develop` or `master` directly.
- English for code, comments and commits (Conventional Commits). No `Co-Authored-By` or any AI
  attribution in commits or pull requests.
- User-visible text goes to string resources in English (`values`) and Spanish (`values-es`).
- The rotation rules live in `core:rotation/model` and the template geometry in
  `core:bodymap/TemplateGeometry`; never duplicate them in a screen.
- Ask the owner before publishing a release. Releases come from `master` through
  `scripts/publish-release.ps1`, which keeps only the newest three.
