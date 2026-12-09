# 0042 — Approve PR #126 (`gh-rest.sh checks` newest run per name) at 77e6190

- Date: 2026-12-09
- Trigger: approve-pr
- Task: none
- Branch: fix/gate-checks-latest-run
- PR: #126
- Approved head: 77e61904cb75cc2eb5f8bf377518927009e6aaf4
- Status: Approved by staff engineer

## Question

Record 0041 rejected PR #126 at 94b7420 because the output was not sorted by
name. A forward commit (`fix(agents): sort gh-rest checks output by name`) now
sorts it. Does head 77e61904cb75cc2eb5f8bf377518927009e6aaf4 match records
0040 and 0041, and can it be approved?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| **A. Approve** | The diff matches record 0040 and applies the one fix from record 0041. Output is deterministic | None found | High: one helper in a tooling script |
| B. Reject again | None: no finding is open | Delays a correct fix to the status query that the gate flow depends on | High |

## How banks and production ledgers do it

A control report used for release decisions must reflect the current state of
each control (here, the newest run per check name, as GitHub's required checks
use) and must be reproducible: the same inputs give the same output. Production
teams key it on the control's identity and order it by that key. Then it can be
diffed and asserted. This diff now does both.

## Decision

**Approve (option A).**

- Checks of the head: `Autonomy gate` is `in_progress`, and no check is red.
  Pending is allowed.
- Scope: `git diff origin/main...77e6190` changes only `scripts/gh-rest.sh`
  (the protected path declared in records 0040 and 0041) and adds records
  0040 and 0041. Nothing else.
- Record 0040: `id` is projected in jq. Every paginated line goes into one
  python reduction, and the highest `id` per `name` wins. The output shape
  stays `[{"name","status","conclusion"}]`, without `id`. The contract comment
  carries the wording record 0040 requires.
- Record 0041: `latest_per_name` emits `sorted(latest.values(), key=name)`.
  The helper comment says "sorted by name". No other change was made, and the
  fix is a forward commit, so no force-push is needed.
- Guard: not weakened. A red check stays red when it is the newest run for
  its name, and a newer pending run shows as pending, not green. The gate and
  branch protection are unchanged.
- Money and consistency invariants: not affected.

## Consequences

- Follow the record 0038 ordering. Commit this record on
  `fix/gate-checks-latest-run`, push, wait for the gate run on the new head,
  then apply the approval label so the gate auto-merges (rebase merge).
- The record commit changes the head, and it only adds this file under
  `.agents/decisions/`. This approval covers that head, as long as the only
  change on top of 77e6190 is this record.
- No ADR needed.

## Protected paths

- `scripts/gh-rest.sh`
