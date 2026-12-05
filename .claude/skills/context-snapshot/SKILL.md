---
name: context-snapshot
description: Use when Priyanshu asks for context on a screen or feature to take to the planning chat ("context for the recap", "snapshot of Today"). Writes one read-only markdown file; changes no code.
---

# Context snapshot

Output: one markdown file, `docs/context/<feature>-context.md` (or where
Priyanshu says). It is a snapshot for reading, not a spec. **Change no code,
rules, or fixtures.** Note the branch and commit it was taken from at the top.

## Sections

1. **Header.** Feature, date, branch, commit hash.
2. **Source, verbatim.** Every relevant file in full, each in a fenced block
   with its path: screen, UI state, ViewModel, repository accessor, the
   `:domain` model/engine code it reads, and their tests. Don't trim or
   paraphrase.
3. **Rules, verbatim.** The relevant `rules.md` sections, copied whole, with
   their R-numbers.
4. **Signatures.** For shared components (`ui/components/`), theme tokens and
   engine functions involved: just the signatures/declarations, with path.
5. **Design vs code.** For each design in `docs/design/<screen>/`: what it
   shows, and whether the code provides the data for it. A table works:
   design element | data needed | where it comes from today | gap.
6. **Odd things.** Anything surprising found while gathering: stale comments,
   rule logic in `:app`, dead code, mismatches with `rules.md` or `STATUS.md`.
   Report only; don't fix.

## Checks

- Every path in the file exists at the stated commit.
- Verbatim means verbatim: copy from the file, don't retype.
- Tell Priyanshu the file path when done. Commit it only if asked.
