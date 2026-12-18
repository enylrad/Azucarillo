# Instructions for AI agents

The rules are in [CLAUDE.md](CLAUDE.md), about this project, and in `.claude/rules/general/`, about any:
[working.md](.claude/rules/general/working.md), [code.md](.claude/rules/general/code.md),
[tests.md](.claude/rules/general/tests.md), [git.md](.claude/rules/general/git.md) and
[decisions.md](.claude/rules/general/decisions.md). Read them before changing
anything, then the documents your task needs. Before writing Kotlin or a text, read
[kotlin.md](.claude/rules/kotlin.md) or [strings.md](.claude/rules/strings.md). With any assistant, these hold:

- Never skip the git hooks, push to `develop` or `master`, or approve or merge a pull request: the owner does.
- No co-author or AI attribution lines in commits or pull requests.
- No real data about the child anywhere in the repository, its issues or its screenshots.
- Never publish a release without asking the owner: it is installed on the child's phone.
- The rotation rules live in `core:rotation/model` and the template geometry in `core:bodymap/TemplateGeometry`; never
  duplicate them in a screen.
