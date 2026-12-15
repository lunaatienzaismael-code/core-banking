# 0050 — Reject PR #129 (CODEOWNERS sync check) at e5425db: duplicated header line in verify.sh

- Date: 2026-12-15
- Trigger: approve-pr
- Task: none (issue #84, record 0048)
- Branch: ci/codeowners-sync-check
- PR: #129
- Status: Rejected

## Question

Can PR #129 (`ci/codeowners-sync-check`, head
`e5425db44c8159ce940a9c6b4f2e7599df0f1b27`, Closes #84) merge on a
staff-engineer approval as the record 0048 non-task PR?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve `e5425db` as is | No extra push or CI cycle | Merges a guard script whose header documents the same exit rule twice; the approval would be bound to a head with a known defect | High, but the defect lands on `main` and needs another PR |
| **Reject, forward fix on the branch, ask `approve-pr` again on the new head** | One-line fix; the approved head is the clean one; the guard's documentation reads correctly | One more CI cycle | High |

## How banks and production ledgers do it

Four-eyes review in regulated change management approves an exact version:
a reviewer who finds a defect, however small, sends the change back rather
than approving it with a note, because the approval is the audit evidence
that the version deployed is the version reviewed. The fix is a new version
with its own approval (record 0038: the approval binds to the head SHA).

## Decision

**Reject `e5425db`.** The diff otherwise matches record 0048 exactly:

- Files changed: `.github/workflows/ci.yml`, `scripts/verify.sh` (both
  declared under 0048 `## Protected paths`) and record 0048 itself. No change
  to `scripts/guard-paths.sh`, `.github/CODEOWNERS`,
  `.agents/protected-paths.txt`, `AUTONOMY.md` or any threshold, test, gate
  or evaluator.
- `ci.yml`: step `CODEOWNERS in sync` in the required **Build and test** job,
  before `Verify`, running `scripts/guard-paths.sh --check-codeowners`; no new
  job, required-check names unchanged. Correct.
- `verify.sh`: the check runs after the `stop_hook_active` exit and before
  the `.agents/`/`docs/`/`*.md` early exit, stderr carries the script's
  message, exit 2 on drift. Correct and it strengthens a guard.
- PR body: template followed, `Closes #84`, record 0048 listed, drift test
  command given.

Finding (blocking for this head):

1. `scripts/verify.sh` lines 11–12: the new header bullet is duplicated:

   ```
   # - exit 2 when .github/CODEOWNERS drifted from .agents/protected-paths.txt;
   # - exit 2 when .github/CODEOWNERS drifted from .agents/protected-paths.txt;
   ```

   Keep one line. The script's header is its contract (the stop hook's exit
   rules); a duplicated rule reads as an editing slip in a guard file and is
   exactly what a technical reviewer notices (goal 4).

Checks on `e5425db` at review time: **Autonomy gate** `failure`, which is the
gate's expected failure on a protected-path PR without `staff-approved`
(record 0038), not a blocking red check; **Build and test**, **End-to-end
tests** and **Mutation testing** still `in_progress`. None of those would
have prevented approval; the rejection is for finding 1 only.

## Consequences

1. On `ci/codeowners-sync-check`, amend commit `a39ffff` (the branch is not
   merged; fixup + rebase, then force-push of this non-`main` branch is
   acceptable to keep each commit clean) **or** add a forward commit
   `ci: drop duplicated CODEOWNERS line in verify.sh header`. Prefer the
   amend so the `ci:` commit is atomic and clean (ADR 0005, no padding
   commits); this record authorizes that force-push of this branch only.
2. Commit this record on the branch with the fix, push, and ask
   `approve-pr` again with the new head SHA. Nothing else in the diff needs
   to change.
3. Do not add `staff-approved` to PR #129 at any head before a new approval
   record.
4. No ADR needed.
