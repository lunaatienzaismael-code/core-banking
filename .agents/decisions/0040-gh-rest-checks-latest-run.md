# 0040 — `gh-rest.sh checks` returns the newest check run per name

- Date: 2026-12-09
- Trigger: undeclared-protected-path
- Task: none
- Branch: fix/gate-checks-latest-run
- Status: Decided by staff engineer

## Question

Since record 0038, every staff-approved PR has two Autonomy gate check runs on
its head. The first is the expected `failure`, from the push of the approval
record before the label. The second is the `success` that follows the label.
PR #125, head 0043a60, shows both: run 48386948612 `failure` and run
48387050949 `success`. `scripts/gh-rest.sh checks <sha>` returns every check
run of the commit. Its consumers read every entry: `run-task` step 0.2 ("Red
checks on H") and step 7, the `status` skill, the evaluator and the staff
engineer. A resumed run can therefore see the superseded `failure` and treat
an approved PR that is waiting for CI as red. It would then start a fix attempt
or raise `ci-red` for nothing. The owner asked for a fix: only
`scripts/gh-rest.sh` changes, so that `checks` returns the newest check run
per name (highest check run id) in the same output shape, and the contract
comment says so. Go, and which protected paths?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| **A. `checks` returns the newest run per name (proposed)** | Matches what GitHub's required-status evaluation uses (the latest run per check name). One place, same output shape, so no consumer changes. A newer `in_progress` run correctly hides an older `success` | Loses the history of superseded runs in this subcommand (still available via `gate-runs` and the GitHub UI) | High: one jq/python filter |
| B. Teach every consumer to ignore superseded runs | Keeps the raw list | Four consumers, prose rules in skills, easy to get wrong again. Not deterministic | Medium |
| C. Special-case the gate's expected failure by name | Small | Hides a real gate failure if a later run never comes. Encodes one workflow's quirk instead of the general rule. Weakens a guard | Medium, and it weakens a guard |
| D. Add a new `checks-latest` subcommand | Keeps the old behaviour | Every consumer has to switch, and the raw form has no consumer that wants it | High |

## How banks and production ledgers do it

Control dashboards in core banking release management and payment operations
report the current state of each control on the version under release. Each
control is keyed by its identity, and the latest execution supersedes earlier
ones. The audit trail keeps the earlier executions, but they are not read as
the live status. GitHub branch protection applies the same rule: the newest
check run per name decides. The trade-off is that a status view hides history.
That is acceptable when the history stays reachable elsewhere, here through
`gate-runs`, the record and the GitHub UI.

## Decision

**Option A, as proposed.**

- Money: not affected. No ledger code changes.
- Correct consistency (goal 3): the status query must reflect the current
  state of each check. A superseded `failure` read as current is a stale read
  that triggers a spurious action. Keying by name and taking the highest
  check run id matches GitHub's own evaluation. Check run ids are monotonic,
  so this does not depend on clock comparisons.
- Guard: this does not weaken one. A red check stays red when it is the
  newest run for its name, and a newer pending run shows as pending, not as
  green. The gate itself and branch protection are unchanged.
- Reviewability: one subcommand and one contract line. The output shape is
  unchanged, so `run-task`, `status`, the evaluator and the staff engineer
  need no edits.
- Precision for the implementation: group by `name` across all pages. The
  current `--paginate --jq` emits one line per run, so the reduction has to
  run after `array` (for example in the same python step), not per page.
  Sort by name so the output is deterministic. Keep `id` out of the output
  unless it is needed, so the shape stays `[{"name","status","conclusion"}]`.

## Consequences

- On `fix/gate-checks-latest-run`, edit only `scripts/gh-rest.sh`:
  - in the `checks` subcommand, include `id` in the jq projection, reduce the
    full paginated list to the highest-`id` run per `name`, and emit
    `[{"name","status","conclusion"}]`.
  - in the contract comment, `checks` says "newest check run per name
    (highest id), as GitHub's required checks use; superseded runs are
    dropped (record 0040)".
- Commit as `fix(agents): …` and cite this record, record 0038 and PR #125
  (runs 48386948612 / 48387050949) in the PR body.
- The PR touches a protected path, so it needs `approve-pr` from the staff
  engineer. Follow the record 0038 ordering for its approval: commit the
  record, push, wait for the gate run on the new head, then label.
- No ADR: this repairs a tooling query within the existing policy.

## Protected paths

- `scripts/gh-rest.sh`
