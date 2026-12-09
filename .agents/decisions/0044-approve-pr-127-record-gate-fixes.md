# 0044 — Approve PR #127: commit record 0043 and the progress lines for PRs #124–#126

- Date: 2026-12-09
- Trigger: approve-pr
- Task: none
- PR: #127
- Approved head: a011f2633f95483844468c0f0353755ef60e50de
- Status: Approved by staff engineer

## Question

PR #127 (`chore/record-gate-fixes`), head `a011f26`, is a non-task bookkeeping
PR. It has one commit and touches only `.agents/`:

- adds `.agents/decisions/0043-rerun-pr-126-build-on-registry-429.md`, the
  `ci-red` record that allowed one re-run of PR #126's "Build and test" after a
  Maven Central 429. It was not committed on PR #126, because a new head there
  would have dropped approval 0042;
- appends four lines to `.agents/progress.md` for PRs #124, #125 and #126,
  including the re-run note that record 0043 asks for.

May it merge?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve at `a011f26` | Puts the 0043 decision on `main`, so nothing the flow relies on lives only in a working tree (CLAUDE.md). Progress log catches up with GitHub | None found | Full: docs only, a later record or line can correct it |
| Reject | None: the diff is accurate and append-only | Leaves record 0043 off `main` and the log behind GitHub's state | n/a |

## How banks and production ledgers do it

Change records in regulated environments (DORA Art. 9, the EBA ICT guidelines)
must be complete and kept after the fact. A decision to re-execute a control is
filed with the change it covers. When the record could not be filed with the
change without invalidating that change's approval, it is filed right after as
a separate, append-only entry, and is not edited into the approved change.
This PR does that.

## Decision

**Approve at `a011f2633f95483844468c0f0353755ef60e50de`.**

- Diff (`git diff origin/main...a011f26`): 2 files, +94/−0. It only adds lines.
  No code, workflow, threshold, test, gate, path guard or evaluator file
  changes, so no guard is weakened.
- Record 0043 matches the decision I made on the `ci-red` trigger. Its
  sections are in the required order, and `0043` was the next free number
  after 0042. No existing record is overwritten.
- The progress lines are checked against GitHub. `pr-state` shows PRs #124,
  #125 and #126 as `MERGED`. The cited records (0038–0043) exist. The #126 note
  names 0043, as its Consequences ask. The lines follow the
  `date · scope · event · detail` format and are appended at the end.
- Checks on `a011f26`: "Autonomy gate", "End-to-end tests" and "Mutation
  testing" are in progress, and "Build and test" is queued. None is red, so
  approval is allowed. The gate merges only when the required checks are green.

## Consequences

- Push this record and add `staff-approved` after the head's gate run, as
  record 0038 orders. The record commit changes the head. The approval covers
  `a011f26` plus this record file only.
- If "Build and test" fails before compile on a registry error, apply record
  0043's boundary (one re-run, and a repeat counts toward option (d)). Any
  other red is a real red: fix it forward on a new head, which needs a new
  `approve-pr`.
