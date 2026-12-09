# 0041 — Reject PR #126 (`gh-rest.sh checks` newest run per name) at 94b7420

- Date: 2026-12-09
- Trigger: approve-pr
- Task: none
- Branch: fix/gate-checks-latest-run
- PR: #126
- Status: Rejected

## Question

PR #126 implements record 0040 on `scripts/gh-rest.sh`, a protected path that
record 0040 declared. Does head 94b742037cec438b5768bdb3d080ca43a6837b2e match
record 0040, and can it be approved?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| A. Approve as is | Merges now. The reduction is functionally correct | Does not match record 0040: the output is not sorted by name, so its order depends on the order GitHub returns check runs in. Approving it means accepting a deviation from the record with no reason for it | High |
| **B. Reject, one-line fix** | Output is fully deterministic, as record 0040 requires. The fix is trivial and stays in the same commit scope | One more push and one more gate run | High |

## How banks and production ledgers do it

A control report that release management reads must be reproducible: the same
inputs give byte-identical output. Then it can be diffed, asserted in a test
and compared between runs. Ordering by the control's key is the usual way to
get that. The cost is small: the report is sorted once.

## Decision

**Reject (option B).** The checks of the head are pending, not red, and the
change does not weaken a guard: a red check stays red when it is the newest
run for its name, and a newer pending run hides an older success. Reduction
across all pages is correct: every `--paginate --jq` line goes into a single
python process, and the highest check-run `id` per `name` wins. The output
shape is `[{"name","status","conclusion"}]`, unchanged. The contract comment
matches record 0040.

Finding (does not match record 0040, "Decision"): *"Sort by name so the output
is deterministic."* `latest_per_name` emits `latest.values()` in dict
insertion order, so the order depends on the order of the GitHub API response.
Goal 4 (deterministic, testable) and the record both require a stable order.

## Consequences

- On `fix/gate-checks-latest-run`, in `latest_per_name`, emit the runs sorted
  by name, for example `for r in sorted(latest.values(), key=lambda r: r["name"])`.
  Do not make any other change. Amend `94b7420`, or add a forward
  `fix(agents): …` commit. A forward commit is preferred; it needs no force-push.
- Push, then request `approve-pr` again with the new head. Follow the record
  0038 ordering: commit the approval record, push, wait for the head's gate
  run, then label.
- No ADR needed.

## Protected paths

- `scripts/gh-rest.sh`
