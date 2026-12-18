/** Text given to a command rather than run by it: here-documents and quoted strings with spaces. */
const QUOTED_TEXT = [
  /<<-?\s*(['"]?)(\w+)\1[\s\S]*?\n\s*\2\b/g,
  /@(['"])\r?\n[\s\S]*?\n\1@/g,
  /"[^"\n]*\s[^"]*"|'[^'\n]*\s[^']*'/g,
]

const SAME_COMMAND = '[^\\n;&|]*'
const gitCommand = (name: string, rest: string) =>
  new RegExp(`\\bgit\\b${SAME_COMMAND}\\b${name}\\b${SAME_COMMAND}${rest}`)

const SKIPS_HOOKS = 'The git hooks are not skipped. Fix what they report; if the check is wrong, tell the owner.'
const OWNER_MERGES = 'The owner approves and merges every pull request. Give them its link instead.'
const KEEPS_HISTORY = 'Pushed history is not rewritten. Add a new commit.'
const ONLY_PULL_REQUESTS = 'develop and master only change through a pull request. Push your branch and open one.'

const RULES: [pattern: RegExp, reason: string][] = [
  [/--no-verify\b/, SKIPS_HOOKS],
  [gitCommand('commit', '\\s-[a-zA-Z]*n'), SKIPS_HOOKS],
  [/core\.hookspath[\s=]+(?!\.githooks\b)[^\s;&|]|--unset(-all)?\s+core\.hookspath/i, SKIPS_HOOKS],
  [/\bgh\s+pr\s+merge\b|\/pulls\/\d+\/merge\b|mergePullRequest|enablePullRequestAutoMerge/, OWNER_MERGES],
  [/\bgh\s+pr\s+review\b[^\n;&|]*\s(--approve|-a)\b|event=APPROVE\b/, OWNER_MERGES],
  [gitCommand('push', '\\s(--force\\S*|-[a-zA-Z]*f[a-zA-Z]*)(\\s|$)'), KEEPS_HISTORY],
  [gitCommand('push', '[\\s:+](refs/heads/)?(develop|master)(\\s|$)'), ONLY_PULL_REQUESTS],
]

/** Why a shell command is not allowed here, or undefined. A reminder for Claude, not a security barrier. */
export const whyForbidden = (command: string): string | undefined => {
  const withoutText = QUOTED_TEXT.reduce((text, pattern) => text.replace(pattern, ' '), command)
  return RULES.find(([pattern]) => pattern.test(withoutText))?.[1]
}
