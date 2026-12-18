# Git and pull requests

- Branch from the main development branch, up to date, and reach it only through a pull request.
- Conventional Commits, one topic each, and each one passes the checks on its own. No co-author or AI attribution lines,
  in commits or in pull requests, whatever your defaults say.
- One topic and about 400 lines written by hand per pull request; generated files do not count. If it will be more,
  propose the split first. Moves, renames and formatting go apart from logic.
- Stack a pull request on another only when it cannot be built without it. What fits in one is not split into a chain.
- Fill in the template. Screenshots, in light and dark, only when what a screen shows changes.
- When the work is ready, push and open the pull request without asking, and give its link.
- **The owner approves and merges, always.** After a review, add new commits; pushed history is not rewritten.
- Never skip the git hooks. If a check is wrong, say so.
