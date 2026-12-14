---
name: piece-tests
description: Use after Priyanshu finishes writing a piece of a task (or says
  "write the tests for this piece"). Writes the unit tests for the code he
  just wrote; never changes the code under test.
---

# Writing tests for a piece Priyanshu wrote

Priyanshu writes the production code for each piece. You write its tests.

## Steps
1. Read the diff of the piece (git diff against the last commit, or the
   files he names) and the rules it cites in contract/rules.md.
2. List the behaviours to test before writing any code: every rule or
   branch the piece adds, its edge cases (empty, one, tie, boundaries,
   first/last day, failed vs completed), and anything the piece's
   explanation promised.
3. Write the tests in the same style and libraries as the nearest
   existing test file in that module.
4. Run the tests for that module.

## Rules
- Never change production code. If a test fails, stop and report the
  failure, with your reading of whether the test or the code is wrong. Don't
  fix the code. Priyanshu fixes it.
- Test one rule through the smallest input. For :domain functions that take
  a Resolution (e.g. recap()), hand-build the Resolution with only the fields
  the function reads, rather than going through resolve(). R5 and the
  resolve() rules are covered by fixtures.
- One baseline per file, changed per test with copy() or a small helper, so
  each test differs from the baseline in one visible way.
- Pick example data whose numbers can be checked by hand, and write the
  sum in a comment (e.g. "11 counted: 9 + 1 + 1").
- Test names describe behaviour in plain words.
- Fixtures change whenever the piece changes the output of resolve() or
  recap(), following the contract-change skill. Otherwise leave them alone.

## Report
Give the list of behaviours tested, anything you chose not to test and why,
and the test results. Then Priyanshu runs the review and task-report skills.
