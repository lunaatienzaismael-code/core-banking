# 0039 — Approve PR #125: fix the gate approval race

- Date: 2026-12-09
- Trigger: approve-pr
- Task: none
- Branch: fix/gate-approval-race
- PR: #125
- Approved head: 07b07dbe520ebaaa93dee9e7aafc98a6c28707f8
- Status: Approved by staff engineer

## Question

Does PR #125 at head 07b07db implement record 0038 within its declared
protected paths, without weakening any guard, so that it may merge?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| **Approve** | The diff matches record 0038 hunk by hunk. It touches only the two declared protected paths plus the record itself. No guard is weakened. Checks are pending, none red | The new ordering is only exercised for real on the next approval after merge (the gate runs from the base branch) | High: revert the PR |
| Reject | None found: no finding against the brief or the guards | Leaves the race that blocked PR #124 in place | n/a |

## How banks and production ledgers do it

As in record 0038: maker/checker change control binds the checker's sign-off
to the exact version that the automated controls have already judged, and
control executions are keyed to the version they judge. This review is the
checker step on version 07b07db. Any later push invalidates it (the gate's
`synchronize` branch removes the label), so the approval cannot drift to
unreviewed content.

## Decision

**Approve.**

Diff `origin/main...07b07db`, three files:

- `.agents/decisions/0038-fix-gate-approval-race.md`: the decision record,
  unchanged from what was decided.
- `.claude/skills/run-task/SKILL.md`, step 7 "Approval": now commit, push,
  wait in this run for the Autonomy gate run on the new head to complete
  (`scripts/gh-rest.sh gate-runs <head>`), then label `staff-approved`. It
  includes the precision required by 0038: the gate's own expected `failure`
  does not block the label, any other red check does, and `startup_failure`
  is the `gate-startup-failure` stop. It cites record 0038. It matches the
  brief.
- `.github/workflows/autonomy-gate.yml`: the concurrency group is now
  `autonomy-gate-<pr number>-<head sha>`, `cancel-in-progress: true` is kept,
  and a comment explains why the group carries the head SHA. It matches the
  brief.

Guards: no guard is weakened. The trigger (`pull_request_target`, base-branch
workflow), the label stripping on `synchronize`, the record-at-head check,
thresholds, tests and the path guard are untouched. Same-head events still
collapse to the newest run. A stale-head run can no longer cancel the run that
judges the current head. It fails closed: the required check on the current
head comes only from a run on that head.

Checks on 07b07db: Build and test queued; Mutation testing, End-to-end tests
and the Autonomy gate in progress. None red, which meets the approval bar. The
gate needs auto-merge to wait for every required check to go green.

Goal ordering: money is not affected. Correct consistency improves: the race is
a lost update on the merge decision, and this removes it. The change is small,
reviewable and revertible.

## Consequences

- The caller commits this record (`.agents/` only) and pushes. It then applies
  the new ordering already: wait until the Autonomy gate run on the pushed
  head has completed (`scripts/gh-rest.sh gate-runs <head>`), then
  `scripts/gh-rest.sh label 125 staff-approved`. The record commit
  only touches `.agents/`, so the approval carries to that head.
- If any required check other than the gate's own expected failure goes red,
  do not label. Fix it forward and ask for approval again.
- No ADR needed.
