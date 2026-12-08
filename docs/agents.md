# How LedgerFlow was built with agents

LedgerFlow is developed by an AI coding agent working through a fixed,
auditable flow. This page describes that flow as it is, including where it is
weaker than a team of people. The rules themselves live in
[`AUTONOMY.md`](../AUTONOMY.md) and [`CLAUDE.md`](../CLAUDE.md); this page
explains them and links to real evidence.

## The per-task flow

One task is one GitHub issue, one branch and one pull request
([ADR 0005](adr/0005-git-flow-and-merge-strategy.md)). `/run-task` drives it:

1. Reconcile: look at open PRs, mark merged tasks `done`, pick the next ready
   task from `.agents/tasks.json`.
2. Read the task's `brief.md` (goal, acceptance criteria, scope, protected
   paths) and branch from `origin/main`.
3. Implement with atomic Conventional Commits, guided by the project skills
   in `.claude/skills/` (hexagonal layout, testing, persistence, Kafka).
4. `test-runner` runs the build and returns only a compact JSON summary.
5. `evaluator` reviews the diff against the brief, the ADRs and the skills in
   a clean context and writes `.agents/tasks/<id>/review-N.json`. At most 3
   rounds.
6. One `chore(agents)` bookkeeping commit, then push and open the PR.
7. The Autonomy gate merges it (rebase merge, linear history) once checks are
   green and the approval path is satisfied.

Every phase starts with a plan PR (briefs and ADRs) and ends with a
phase-close PR and a tag; see "End of phase" in `AUTONOMY.md`.

## Who does what

| Role | What it does | What it cannot do |
|------|--------------|-------------------|
| Main agent | Single writer of `tasks.json` and `progress.md`; implements, commits, opens PRs | Merge, push to `main`, add `human-approved` |
| `test-runner` | Runs the build, returns JSON | Edit code |
| `evaluator` | Independent review per task, verdict `approve` or `request_changes` | Edit production code |
| `staff-engineer` | Owner-level decisions and approvals; writes a record per decision | Act on secrets, accounts or real data (it escalates) |
| Autonomy gate | CI check that decides whether a PR may auto-merge | Be bypassed by the agent |

## Evaluator

The evaluator reads the branch diff with no memory of how it was written. Its
verdict is bound to a commit: approval holds only for the reviewed SHA, and
later commits may touch `.agents/` only. Review evidence includes CI job
results when a check cannot run in the cloud VM; records
[0031](../.agents/decisions/0031-t042-ci-evidence-for-docker-only-review.md)
and
[0033](../.agents/decisions/0033-ci-build-evidence-when-local-run-is-docker-bound.md)
show that rule being applied.

## Staff-engineer records

Judgment calls that an owner would make go to the `staff-engineer` subagent,
which weighs options against the project goal and writes one file in
[`.agents/decisions/`](../.agents/decisions/). Examples:

- Delegating approvals:
  [0003](../.agents/decisions/0003-owner-delegates-all-approvals.md).
- A rejection and the later approval of the same PR:
  [0011](../.agents/decisions/0011-reject-pr-100-head-55c3f74-unreviewed-e2e-stack.md),
  [0012](../.agents/decisions/0012-approve-pr-100-saga-risk-step.md)
  (PR #100).
- Descoping a phase item:
  [0013](../.agents/decisions/0013-close-phase-8-descope-notification-service.md).
- Rules for pushing flow branches:
  [0020](../.agents/decisions/0020-flow-branch-push-rules.md).
- Handling a gate that did not start:
  [0024](../.agents/decisions/0024-gate-pull-request-target-policy.md).
- Planning the showcase phase:
  [0029](../.agents/decisions/0029-plan-phase-10-showcase.md) (plan PR #114).

An approval record names the PR and the approved head SHA. Any new push voids
it.

## Autonomy gate and protected paths

[`.agents/protected-paths.txt`](../.agents/protected-paths.txt) lists what
the agent may not change on its own: CI workflows, existing POMs, the build
wrapper, architecture rules, applied Liquibase changesets, and the flow
itself (`AUTONOMY.md`, `.claude/**`, the guard scripts). Three layers read it:

- a `PreToolUse` hook blocks undeclared edits (it does not see edits made
  through the shell);
- `.github/CODEOWNERS` is generated from the list;
- the Autonomy gate workflow (`.github/workflows/autonomy-gate.yml`) fails a
  PR that touches a protected path without the `staff-approved` label, and
  that label needs a committed record and is removed by every push. The gate
  is the real barrier.

PRs #111 (allow rebase force-push, record
[0027](../.agents/decisions/0027-approve-pr-111-allow-rebase-force-push.md)) and
#119 (start the full stack, record
[0032](../.agents/decisions/0032-approve-pr-119-t042-start-full-stack.md))
went through this path.

## Limits

- **One model family writes, reviews and approves.** The evaluator and staff
  engineer are separate runs with separate context, but they are not
  independent people. Record 0003 states that there is no human four-eyes.
- **`human-approved` stays the owner's.** It is an optional mark added in the
  GitHub UI. The agent never adds or removes it. Without it nothing blocks a
  merge, so it adds assurance only when the owner chooses to use it.
- **Identity mode B.** The agent calls GitHub as the owner's account, so
  GitHub cannot tell the agent's actions from the owner's. The protection
  against misuse is policy, deny rules and the gate, not account separation.
- **The owner still owns** repository settings (branch protection, the
  `pull_request_target` policy of record 0024), secrets, the cloud
  environment, and anything involving real data or payments. The flow stops
  and raises a `needs-human` issue for these.
- **Some evidence comes from CI, not the cloud VM.** Docker-bound tests do
  not run in the agent's environment, so review relies on CI results.
- Agents make mistakes: the flow exists to catch them (see the rejection in
  record 0011), not to prevent them.

All data in the repository is fictitious.
