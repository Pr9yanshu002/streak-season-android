---
name: review
description: Use when asked to review a change, a piece, a commit range, or a whole branch against main. Produces a numbered findings list; changes no code.
---

# Review

Read the diff (`git diff main...HEAD`, or the range asked for) and the brief in
`docs/tasks/` if there is one. Read surrounding code where the diff alone
isn't enough. **Change no code** — Priyanshu chooses what gets fixed.

## Checklist

1. No rule logic in `:app` — rule outcomes come from `:domain`.
2. No clock read in `:domain` (`LocalDate.now()`, `System.currentTimeMillis()`,
   `Clock.system…`): `now` is a parameter.
3. `:domain` has no Android imports.
4. Every write bumps `updated_at`; nothing is hard-deleted (`deleted_at`).
   Unique-index tables (entries, days, milestones) use the
   `ON CONFLICT … DO UPDATE … SET deleted_at = NULL` upsert.
5. User-facing copy unchanged unless the brief says so.
6. Plurals right ("1 day", "2 days").
7. Dates and number formats use the device locale, read at call time — not
   cached in a top-level `val` at file load.
8. New composables have light and dark previews (`@PreviewLightDark`).
9. New logic has tests.
10. Matches `rules.md` (cite R-numbers) and `CLAUDE.md` style: no abstraction
    without a current use, plain-language comments.

Also look for plain bugs: wrong state, crashes, races, off-by-one dates.

## Output

A numbered list, most severe first. Each finding:

```
N. [severity] path/to/File.kt:LINE — what is wrong.
   Why it matters / when it happens. Suggested fix (one line).
```

Severity: **bug** (wrong behaviour or crash), **rule** (breaks `rules.md` or a
CLAUDE.md hard rule), **gap** (missing test/preview/plural), **nit**.
End with what was checked and found fine, and anything not checked.
