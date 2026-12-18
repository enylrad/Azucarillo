import assert from 'node:assert/strict'
import { describe, test } from 'node:test'
import { commitMessageProblems } from './commit-message.ts'

const LONGEST = `feat: ${'a'.repeat(66)}`

describe('commit messages', () => {
  const accepted = [
    'feat(home): show the body next to the template',
    'fix!: skip a turned-off point that was the next one',
    'chore(release): 0.2.0',
    "Merge branch 'develop' into feature/history-map",
    `Merge remote-tracking branch 'origin/develop' into feature/${'a'.repeat(30)}`,
    'docs: describe the release flow\n\nWhy, in the body.',
    '# Written by git\nfeat: draw the hands\n# Co-authored-by: lines git shows are not part of it\n',
    'docs: say why commits carry no co-authored-by: lines',
    LONGEST,
    `${LONGEST} (#57)`,
  ]
  for (const message of accepted) {
    test(`accepts ${JSON.stringify(message)}`, () => assert.deepEqual(commitMessageProblems(message), []))
  }

  const refused: [message: string, reason: string][] = [
    ['', 'type(scope): summary'],
    ['Draw the hands', 'type(scope): summary'],
    ['feat: Draw the hands', 'type(scope): summary'],
    ['feat(bodymap): draw the hands.', 'type(scope): summary'],
    ['update: draw the hands', 'type(scope): summary'],
    ['Last Merge of the day', 'type(scope): summary'],
    ['fixes #12', 'type(scope): summary'],
    ['# only a comment', 'type(scope): summary'],
    [`${LONGEST}a`, 'longer than 72'],
    [`${LONGEST}a (#57)`, 'longer than 72'],
    ['feat: draw the hands\n\nCo-Authored-By: Someone <someone@example.com>', 'attribution'],
    ['feat: draw the hands\n\nGenerated with the help of Claude', 'attribution'],
  ]
  for (const [message, reason] of refused) {
    test(`refuses ${JSON.stringify(message)}`, () => {
      const problems = commitMessageProblems(message)
      assert.equal(problems.length, 1)
      assert.ok(problems[0]?.includes(reason), problems[0])
    })
  }
})
