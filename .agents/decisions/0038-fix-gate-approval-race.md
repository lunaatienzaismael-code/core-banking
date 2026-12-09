# 0038 — Fix the gate approval race: label after the head's gate run, per-head concurrency

- Date: 2026-12-09
- Trigger: undeclared-protected-path
- Task: none
- Branch: fix/gate-approval-race
- Status: Decided by staff engineer

## Question

On PR #124 (phase-10 close) the agent pushed its approval record commit
fa7f7b0 at 19:08:58 and labelled `staff-approved` at 19:09:01, as step 7
"Approval" of `run-task` says (commit, push, "only then" label). Two Autonomy
gate runs started in the same second in concurrency group
`autonomy-gate-<pr>` with `cancel-in-progress: true`. The `labeled` run, whose
event payload still carried the old head f81096f, passed and enabled
auto-merge. The `synchronize` run on the real head fa7f7b0 (run 48138627815)
was cancelled by it. The required check on the head was `cancelled`, so the PR
stayed BLOCKED and the flow stopped correctly. Had the `synchronize` run won,
it would have removed `staff-approved` (`scripts/autonomy-gate.sh`, the
`action == "synchronize"` branch) and failed. Either order is wrong. The owner
unblocked it by hand.

Should the owner-requested fix go ahead with the proposed scope? That means
(1) `run-task` step 7 waits for the gate run on the new head before labelling,
and (2) the gate's concurrency group is keyed by PR and head SHA. If so, which
protected paths may the branch edit?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| A. Skill only: wait for the gate run on the new head, then label | Removes the race at its source (the `synchronize` run finishes before the approval event exists). Same rule step 0.2.5 already uses for the rebase carry-over, and for the "any `!`" path ("commit, push, wait for the gate run, label") | The workflow is still fragile: any event with a stale payload (an `edited`, a manual label, GitHub's delayed payloads) can still cancel the judgement of the current head | High: one bullet |
| B. Workflow only: concurrency group `autonomy-gate-<pr>-<head sha>` | A stale-head event can no longer cancel the current head's run. Same-head events still collapse to the newest | Leaves the ordering bug: a `synchronize` run that finishes after the label removes it and fails the head, which means a stop on every approval | High: one line |
| **C. A + B (proposed)** | Fixes the ordering, and fixes the stale-event cancellation as defence in depth. Both are small and reviewable. No new stop reason, no change to `AUTONOMY.md` | Two protected files in one PR | High: revert the PR |
| D. Drop `cancel-in-progress` (queue the runs) | Every event is judged | GitHub keeps only one pending run per group and cancels the others anyway, so it does not guarantee the current head's run survives. Slower | High |
| E. The gate re-labels or re-triggers itself after a cancelled run | Self-healing | The gate would grant itself an approval mark, which breaks the "approval is an external act" guard. Re-triggering is already forbidden (record 0024) | Medium, and it weakens a guard |

## How banks and production ledgers do it

Four-eyes release controls in core banking change management (and maker/checker
on payment release, e.g. dual authorisation before a SEPA batch is released)
bind the approval to the exact version that was checked. They also order the
steps strictly: automated controls complete on the final version first, and
only then is the checker's sign-off recorded against that version. An
approval that can land before the controls on the version it covers have run,
or that a stale event can override, is a control-design defect, not an
operator error. The usual remedy is the one proposed. The sign-off waits for
the control result on the exact version (option A). Control executions are
keyed to the version they judge, so a newer judgement is never discarded by an
older one (option B). The trade-off is a few seconds of latency per approval
for a deterministic, auditable sequence.

## Decision

**Option C, with the scope as proposed plus one precision in the skill text.**

- Money: not affected. No ledger code changes.
- Correct consistency (goal 3): this is a lost-update race on the merge
  decision. A judgement about head N was overwritten by an event about head
  N-1. Keying the run by head SHA makes each judgement idempotent per version.
  Waiting before labelling makes the order deterministic. Both are needed:
  B alone leaves the label-removal ordering bug, and A alone leaves stale-event
  cancellation open.
- No guard weakened: the gate still runs from the base branch
  (`pull_request_target`), `synchronize` still strips approvals, and the
  record-at-head check is unchanged. A stale-payload run that passes cannot
  turn a wrong head green: its check run belongs to the stale SHA, and the
  script reads the PR's labels and the record at the head it fetches. The
  required check on the current head still comes only from a run on that head.
  If a stale `labeled` run were the only pass, the head's check would stay red
  and the PR would fail closed.
- Reviewability and reversibility: two small hunks, revertible.

Precision for the skill bullet. While the agent waits, the gate run on the new
head is expected to **fail** (protected path or non-task PR, no label yet).
That expected gate failure is not "a red check" in the sense of "never over a
red check". Any other red check on the new head blocks the label: fix it
first, as in step 0.2. A `startup_failure` in `gate-runs <new head>` while
waiting is the `gate-startup-failure` stop (record 0024). Do not re-trigger.
After labelling, the flow does not label again in a loop. If the `labeled`
run's check on the head does not pass, the existing recovery and stop paths
apply.

No `AUTONOMY.md` change: no new stop reason or permission.

## Consequences

- On `fix/gate-approval-race`, edit only:
  - `.claude/skills/run-task/SKILL.md`, step 7 "Approval" bullet: commit
    the record, push, wait in this run until the Autonomy gate run on the new
    head has completed (`scripts/gh-rest.sh gate-runs <head>`), then
    `gh-rest.sh label <pr> staff-approved`. Add the precision above (the
    gate's own expected failure is not a blocking red check, other red checks
    are, and `startup_failure` is the `gate-startup-failure` stop).
  - `.github/workflows/autonomy-gate.yml`: `concurrency.group:
    autonomy-gate-${{ github.event.pull_request.number }}-${{
    github.event.pull_request.head.sha }}`. Keep `cancel-in-progress: true`
    and update the comment to say why the group carries the head SHA.
- One `fix(agents)` or `ci` Conventional Commit per file is fine. The PR body
  cites this record and the PR #124 incident (run 48138627815).
- The PR touches protected paths, so it needs `approve-pr` from the staff
  engineer. The gate runs from the base branch, so this PR is judged by the
  old workflow. Apply the new ordering to this PR's own approval already:
  commit the record, push, wait for the gate run on the new head, then label.
- No ADR: this repairs the gate's mechanics within the existing policy
  (records 0008 and 0024), and adds no new architectural decision.

## Protected paths

- `.claude/skills/run-task/SKILL.md`
- `.github/workflows/autonomy-gate.yml`
