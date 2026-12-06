# 0028 — Approve PR #111 after rebase and record renumbering

- Date: 2026-12-06
- Trigger: approve-pr
- Task: none
- PR: #111
- Approved head: 352610c2c8ed2d599ce55b614f5b6e9b153a4a92
- Status: Approved by staff engineer

## Question

PR #111 was approved at head `d0e2672` (record 0027, then numbered 0023). After
PR #110 merged, the branch was rebased onto `origin/main` and one commit
renumbered this PR's records 0022 to 0026 and 0023 to 0027, as record 0025
asked. Does the new head `352610c` still carry exactly the approved scope, with
no record-number collision and no red check on the code, so it can merge?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve `352610c` | Range-diff is identical; the only new commit is a pure rename plus number references; scope unchanged from records 0026/0027 | None found on the merits | High: one-commit revert |
| Reject and ask for another rebase or split | None: there is nothing to fix | Blocks a decided, correctly applied change and loops the flow | High |

## How banks and production ledgers do it

Change control approves an exact artifact, so any change to it after approval
(here a rebase and a renumbering) needs a fresh check that the delivered change
still equals the approved one; a mechanical, content-preserving transformation is
re-approved on that evidence rather than re-reviewed from scratch. Record
identifiers work like ledger journal numbers: unique, gap-tolerant, never reused,
so a collision is fixed by renumbering forward, not by overwriting.

## Decision

Approve. Findings:

- Remote head: `git ls-remote` shows `chore/allow-rebase-force-push` at
  `352610c2c8ed2d599ce55b614f5b6e9b153a4a92`; its parent chain sits on
  `origin/main` (`8dedb9e`).
- `git range-diff d0e2672~3..d0e2672 origin/main..352610c~1`: all three
  commits `=` (849e84e→932b953, 34a7baf→b827fc6, d0e2672→aadebae). The rebase
  changed nothing.
- `git diff -M 352610c~1 352610c`: two renames (0022→0026 at 96 % similarity,
  0023→0027 at 85 %); every changed line is a record number in a title or a
  cross-reference. The historical heads cited inside 0027 (`34a7baf`, its
  `Approved head`) are left as they were, which is correct: they describe what
  that record judged.
- `git diff origin/main...352610c`: exactly records 0026 and 0027 plus the eight
  `Bash(git push --force-with-lease=<type>/*)` allows in `.claude/settings.json`,
  the record-0026 scope. No guard is weakened beyond what 0020/0026 decided.
- Numbers: `main` holds 0001–0023; open PR #112 holds 0024 and 0025; this PR
  holds 0026 and 0027; no other remote branch adds records. No collision; this
  record takes 0028.
- Checks of `352610c`: "Build and test", "End-to-end tests" and "Mutation
  testing" in progress, none red. "Autonomy gate" is `failure`, and that is the
  gate waiting for this approval, not a defect: the PR touches a protected path
  (`.claude/settings.json`) and carries no `staff-approved` label with a record
  for this head yet. It re-runs on the `labeled` event and judges this record.
  The approval does not cover any other red; if "Build and test", "End-to-end
  tests" or "Mutation testing" ends red, the gate must not merge and the flow
  goes through `ci-red`.

## Consequences

The caller now:

1. Commits this record as a `chore(agents)` bookkeeping commit on the PR
   branch and pushes it, as with record 0027 (`aadebae`). That commit only adds
   this file; this approval covers it. Any other change to the head needs a
   fresh `approve-pr`.
2. Adds `staff-approved` to PR #111 (`scripts/gh-rest.sh label 111
   staff-approved`); the gate re-runs and enables auto-merge once the required
   checks of the head are green.
3. If any check other than the gate ends red, does not override it: `ci-red`.
