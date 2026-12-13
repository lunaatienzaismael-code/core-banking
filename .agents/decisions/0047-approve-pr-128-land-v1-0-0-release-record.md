# 0047 — Approve PR #128: land the v1.0.0 release record

- Date: 2026-12-13
- Trigger: approve-pr
- Task: none (release bookkeeping, Phase 10, milestone 10)
- PR: #128
- Approved head: 97c29b6128985f125c8bb35d6492e71504ba8113
- Status: Approved by staff engineer

## Question

May PR #128 (`chore/release-v1-0-0` → `main`, head `97c29b6`) merge? It is
meant to apply record 0046: keep `9e61294` (record 0045, the "pending" progress
line, `STATE.md`) and add one forward `chore(agents)` commit with record 0046,
a new progress line saying the owner pushed the tag, and a regenerated
`STATE.md`.

Verified state (2026-12-13):

- `git diff origin/main...97c29b6`: 4 files, all under `.agents/`:
  `decisions/0045-release-v1-0-0.md` (new), `decisions/0046-land-v1-0-0-release-record.md`
  (new), `progress.md` (+2 lines, appended only), `STATE.md` (the "Last
  events" block, generated).
- `97c29b6` alone touches only 0046, one `progress.md` line and `STATE.md`;
  it does not edit record 0045 or the earlier "pending" line, as 0046 required.
  The new progress line matches the text 0046 prescribed, word for word.
- Two commits on top of `origin/main` `0c5ec4e`; no merge commit, no rewrite,
  no force-push needed.
- Remote tag `v1.0.0` is annotated (`f75e957`) and peels to
  `0c9f8c89dd62525a6223a70f29f66bdfb3727410`, the target 0045 approved. The PR
  performs no tag operation.
- Check runs of the head (Autonomy gate, Build and test, End-to-end tests,
  Mutation testing): all `in_progress`, none red.
- PR body follows the template; it states "Closes: none" (no issue) and that
  the evaluator verdict is not applicable (non-task PR).

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve at `97c29b6` | Diff is exactly what 0046 prescribed; closes the 0044 → 0045 gap in the decision trail; append-only history kept | None material; checks still pending | Reversible by a later commit |
| Reject | None: no finding to fix | Leaves the approval behind a published tag off `main` | Trivial |

## How banks and production ledgers do it

Change management under DORA and bank change boards keeps the approval and
the execution record of every production release in the system of record,
append-only: a failed step stays, and a later entry records its completion
and who executed it. Merging this PR is that later entry.

## Decision

**Approve PR #128 at `97c29b6128985f125c8bb35d6492e71504ba8113`.** The diff
matches record 0046 exactly, touches only `.agents/` bookkeeping, weakens no
guard (no threshold, test, gate, path guard or evaluator change), touches no
money logic and no protected path, and keeps the records and the progress log
append-only. Checks are pending, not red. No ADR is needed.

## Consequences

1. Commit this record on the branch only if the gate requires the approval
   record on the PR; otherwise land it in the next `chore(agents)` commit. If it
   is added to the branch, the new head needs its own green-or-pending checks;
   the approval covers that head only if the added commit is this record alone.
2. Merge by the gate's auto-merge (rebase) once the head's required checks are
   green; if any check turns red, do not merge and come back with `ci-red`.
3. No tag operation; `v1.0.0` stays at `0c9f8c8`. The branch may be deleted
   after merge.
