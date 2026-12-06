# 0023 — Approve PR #111: force-with-lease allows for flow branches

- Date: 2026-12-06
- Trigger: approve-pr
- Task: none
- Branch: chore/allow-rebase-force-push
- PR: #111
- Approved head: 34a7baffbfe80a720255943a5e7238e2203acaf0
- Status: Approved by staff engineer

## Question

Does PR #111 (head `34a7baf`) apply record 0022 as decided, with green or
pending checks and no unrecorded weakening of a guard, so it can merge?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve | The diff is exactly the record-0022 scope; completes records 0008/0020; checks pending, none red | Widens forced-push permission on flow branches (already decided in 0020/0022) | High: one-commit revert |
| Reject | None found on the merits | Blocks a decided, correctly applied change | High |

## How banks and production ledgers do it

Change control verifies that what is deployed equals what was approved, line
for line, and keeps protected targets enforced server-side. Here the approved
scope (record 0022) is compared to the diff; `main` remains protected by GitHub
branch protection (no force pushes, PR only, linear history), so the client-side
allow list is a convenience layer, not the barrier. A forced push with a lease
and an explicit expected SHA is a compare-and-swap, the same optimistic
concurrency control a ledger uses against lost updates.

## Decision

Approve. Findings against `git diff origin/main...34a7baf`:

- Two commits: `849e84e` adds record 0022 (bookkeeping), `34a7baf` adds to
  `permissions.allow` in `.claude/settings.json` exactly the eight lines
  `Bash(git push --force-with-lease=<type>/*)` for feat, fix, test, build,
  docs, chore, refactor, ci. No other line of the file changes; the file is
  valid JSON.
- Every deny is unchanged and keeps precedence: `origin main:*`,
  `origin HEAD:main:*`, `origin +*`, `--delete:*`, `*claude/*`, `* main`,
  `*:main`, `*:main *`, `gh pr merge:*`, the `gh api` merge and
  `human-approved` denies. No hook, threshold, test, gate, path guard or
  evaluator file is touched.
- Checks of the head: "Build and test", "End-to-end tests" and "Mutation
  testing" are `in_progress`; none is red. The gate must still require them
  green before merging.
- Authorship: the caller reports the owner made the settings edit by hand after
  the session classifier denied the agent's own edit of its permissions. That
  is the correct handling of a self-widening permission change; the content is
  what this review judges, and it matches 0022 exactly. The approval does not
  rest on the reported owner confirmation (record 0022 already authorized the
  change on its merits).
- Known residual, accepted in 0022 and unchanged here: the allow globs are
  broad (`*` after the type prefix), and a fully qualified `refs/heads/main`
  destination is not matched by the local denies; the same holds for the
  existing `-u origin <type>/*` allows. GitHub branch protection on `main` is
  the effective barrier. Not a blocker for this PR.

Goal 1: ledger and money untouched. Goal 2: grant equals approved scope;
server-side protection stays. Goal 3: lease-based compare-and-swap avoids lost
updates on branches. Goal 4: eight-line, single-file change. Goal 5: one
revert. Goal 6: no extra scope.

## Consequences

The caller now:

1. Applies `staff-approved` to PR #111 for head `34a7baf` only; any new push
   to the branch voids this approval and needs a new `approve-pr`.
2. Commits this record as `.agents/` bookkeeping. Because that commit changes
   the head, the caller either commits it on `main` after the merge (via a
   bookkeeping PR or the next task's reconciliation) or, if it lands on this
   branch, requests a new `approve-pr` for the new head.
3. Lets the gate rebase-merge only once all three checks are green; if any
   turns red, the approval does not cover it.

## Protected paths

- `.claude/settings.json`
