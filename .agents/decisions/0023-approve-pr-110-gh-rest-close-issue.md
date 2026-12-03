# 0023 — Approve PR #110: `close-issue` in gh-rest.sh and issue closing in run-task

- Date: 2026-12-03
- Trigger: approve-pr
- Task: none (step 1 of record 0022)
- Branch: `chore/gh-rest-close-issue`
- PR: #110
- Approved head: fd266197de5d0c6fcb8a04e7343d18d7c0adf536
- Status: Approved by staff engineer

## Question

Does PR #110 implement step 1 of record 0022 (a `close-issue` subcommand in
`scripts/gh-rest.sh` and a "close the issue if still open" step in the
`/run-task` done reconciliation) and nothing else, without weakening a guard,
so that it can merge through the gate?

Reviewed: `git diff origin/main...fd26619` (3 files, +137/−1), two commits:

- `02de28b feat(agents): add close-issue to gh-rest and close done issues in run-task`
  - `scripts/gh-rest.sh` (+10): usage line, output contract
    `close-issue {"number","state"}`, and the subcommand: requires `<n>`;
    optional `--comment-file <file>` validated exactly (2 args, flag name,
    file exists) and posted with `-F body=@file`; then
    `PATCH issues/<n>` with `state=closed`, `state_reason=completed`,
    `--jq '{number, state}'`.
  - `.claude/skills/run-task/SKILL.md` (+3/−1): in step 4, after marking a
    merged task `done`, close its issue with `gh-rest.sh close-issue <n>` if
    still open, linking record 0022.
- `fd26619 chore(agents): record the staff engineer's release decision for v0.5.0 and v0.6.0`
  adds record 0022 unchanged.

Checks of the head (`scripts/gh-rest.sh checks fd26619`): "Build and test" and
"Mutation testing" in progress, "End-to-end tests" queued; none red.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve | Matches 0022 exactly; unblocks the release steps 2–5; small, closed-set change | Checks still pending (the gate still requires them green before merge) | Revert commit |
| Reject and ask for more (e.g. numeric validation of `<n>`, refusing PR numbers) | Slightly stricter wrapper | No other subcommand validates numbers; scope beyond 0022; delays the release for no money or consistency gain | — |

## How banks and production ledgers do it

Change tickets are closed against the merged change they shipped, with a link
from ticket to change, as part of release sign-off (change management under
DORA ICT risk rules, internal audit trails). Tooling that automates this is a
narrow, audited interface: one action, one effect, documented output, so the
trail from ticket to commit stays verifiable. Closing as "completed" (not
"not planned") is the tracker equivalent of marking the change item delivered.

## Decision

**Approve.**

- Scope matches record 0022 exactly: one subcommand, the documented contract
  `{"number","state"}`, the header updated, and a few lines in the run-task
  skill. The wrapper stays a closed set; nothing else changes.
- No guard is weakened: the `human-approved` refusal, the base-must-be-`main`
  refusal and the absence of a merge subcommand are untouched; no threshold,
  test, gate, path guard or evaluator change.
- The implementation follows the existing idioms (`comment` uses the same
  `-F body=@file` and argument check; `close-milestone` the same `PATCH` +
  `{number, state}`). `set -euo pipefail` makes a failed comment abort before
  closing, which is the safe order.
- Noted, not blocking: `issues/<n>` also accepts a PR number, so
  `close-issue` on a PR would close (not merge) it. Same exposure exists
  already for `comment`/`label`; closing a PR is reversible and moves no money
  or state of record. Not worth extra scope here.
- Checks are pending, not red; the gate still requires "Build and test" green
  before the merge.

## Consequences

1. Apply the `staff-approved` label to PR #110 referencing this record; let
   the gate merge it once the head checks are green. If any check turns red
   or the head changes from `fd26619`, this approval lapses; ask again.
2. After merge, continue with record 0022 steps 2–5 (close #81, #88, #89,
   #90, #91, #104, #105 with `Done in #<PR> (merged).`, verify, close
   milestones 8 and 9, push the annotated tags at the phase-close commits).

## Protected paths

- `scripts/gh-rest.sh`
- `.claude/skills/run-task/SKILL.md`
