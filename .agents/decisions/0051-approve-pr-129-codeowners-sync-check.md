# 0051 — Approve PR #129 (CODEOWNERS sync check) at 4e89ec5

- Date: 2026-12-15
- Trigger: approve-pr
- Task: none (issue #84, record 0048)
- Branch: ci/codeowners-sync-check
- PR: #129
- Approved head: 4e89ec5716fd1b563a285ad6a8c1a647933d1bcd
- Status: Approved by staff engineer

## Question

Record 0050 rejected PR #129 at `e5425db` for one finding: a duplicated
header bullet in `scripts/verify.sh`. The branch now carries a forward-fix
commit, head `4e89ec5716fd1b563a285ad6a8c1a647933d1bcd`. Can the PR merge on
a staff-engineer approval as the record 0048 non-task PR?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| **Approve `4e89ec5`** | The only finding of 0050 is fixed; the diff matches record 0048; the change strengthens a guard | The fix is a separate one-line commit instead of an amend of `a39ffff` | High: the PR reverts on its own |
| Reject again and ask for the amend + force-push | One fewer commit in `main` history | Another CI cycle and a force-push for a cosmetic history preference that 0050 explicitly allowed either way; a forward fix is preferred over a force-push when one exists | High |

## How banks and production ledgers do it

Four-eyes change approval binds to an exact version (record 0038): the
reviewer re-reads the whole change at the new version, not only the delta,
and the approval names the version that may be deployed. Fixing a finding
with an additional, visible change is the normal audit-friendly route;
rewriting already-reviewed history is the exception.

## Decision

**Approve `4e89ec5`.** Full diff `origin/main...4e89ec5` re-read against
record 0048:

- Commits: `a39ffff` (ci: CODEOWNERS sync check), `e5425db` (record 0048),
  `4e89ec5` (drop the duplicated header line, plus record 0050).
- Files: `.github/workflows/ci.yml` and `scripts/verify.sh` (both declared
  under 0048 `## Protected paths`), records 0048 and 0050. Nothing else; no
  change to `scripts/guard-paths.sh`, `.github/CODEOWNERS`,
  `.agents/protected-paths.txt`, `AUTONOMY.md`, thresholds, tests, the gate
  or the evaluator.
- `ci.yml`: step `CODEOWNERS in sync` in the required **Build and test** job,
  before `Verify`; no new job, required-check names unchanged.
- `verify.sh`: the header now lists the CODEOWNERS rule once (line 11); the
  check runs after the `stop_hook_active` exit and before the
  `.agents/`/`docs/`/`*.md` early exit, exits 2 on drift. It strengthens a
  guard; it weakens none.
- 0050 finding 1 is resolved. 0050 preferred an amend but explicitly allowed
  the forward commit; the forward fix avoids a force-push and is accepted.

Checks on `4e89ec5` at review time: **Autonomy gate** `in_progress` (it is
expected to fail until `staff-approved` is applied, record 0038). **Build and
test**, **End-to-end tests** and **Mutation testing** have not reported yet:
they are pending, not red. This approval does not cover a red check: if any
of them ends red, the merge does not happen and a new `approve-pr` is needed
on the fixed head.

## Consequences

1. Apply `staff-approved` to PR #129 for head `4e89ec5716fd1b563a285ad6a8c1a647933d1bcd`
   only. Any new push voids this approval.
2. Let the gate's auto-merge (rebase) land it once **Build and test** and the
   other required checks are green; do not merge over a red check.
3. Commit this record on `main` with the next bookkeeping (or on the branch
   only if it is pushed before the approval is applied, which would change
   the head and void it: prefer `main`).
4. Issue #84 closes via `Closes #84`. No ADR needed.
