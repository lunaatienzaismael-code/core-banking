# 0048 — Deliver the post-1.0 issues #84 and #82 as non-task PRs; CODEOWNERS sync check in CI and verify.sh

- Date: 2026-12-15
- Trigger: owner-level decision (process)
- Task: none (issues #84 and #82, both labelled `human-approved` by the owner, not mapped to any task)
- Branch: ci/codeowners-sync-check
- Status: Decided by staff engineer

## Question

The owner accepted two open issues after the last roadmap phase closed
(`v1.0.0` tagged, record 0045; no open phase or milestone):

- #84: run `scripts/guard-paths.sh --check-codeowners` from
  `scripts/verify.sh` and/or CI (protected: `scripts/verify.sh`,
  `.github/workflows/**`);
- #82: declare `central` first in the root `pom.xml` `<repositories>`, before
  Confluent, and measure `dependency:go-offline` before and after (protected:
  `pom.xml`).

How are they delivered within `AUTONOMY.md`: (a) a plan PR adding T-046/T-047
in a new phase or maintenance milestone, with briefs that declare the
protected paths, then `/run-task`; or (b) direct non-task PRs whose protected
paths a staff-engineer record declares per branch, approved via `approve-pr`?
What files and records do the next steps need, and does #82's measurement
requirement change anything?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Plan PR `docs/plan-<slug>`: new "Phase 11 — Maintenance" (or a maintenance milestone), T-046/T-047 in `tasks.json`, briefs with `## Protected paths`, issues re-created per task, then `/run-task` | Evaluator review rounds and `review-N.json` for each change; full task bookkeeping | Invents a roadmap phase the spec has no use case for (goal 6). Three PRs (plan, two tasks) plus a phase-close and a release question for two small changes. `check-task-sync.sh` expects a `Phase <n> — …` milestone and issue titles `T-xxx — …`, so the two existing issues would have to be duplicated or retitled. The PRs still need `staff-approved` because they touch protected paths, so the evaluator verdict adds no merge path | Medium: a phase in the roadmap and in `tasks.json` that is hard to undo cleanly |
| **(b) Non-task PRs `ci/codeowners-sync-check` (Closes #84) and `build/central-before-confluent` (Closes #82), one record per branch declaring its protected paths, merged on `approve-pr` records** | Same route as the post-phase flow fixes #125 and #126 (records 0038–0042). One PR per issue, each small and reviewable. No `tasks.json`, milestone or roadmap churn; the owner's issues close by `Closes #N`. Every PR is still reviewed in full by the staff engineer against this record before `staff-approved` | No evaluator round or `review-N.json`; review rests on the `approve-pr` reading of the whole diff and green checks | High: each PR reverts on its own |
| (c) One combined non-task PR for both | One review | Mixes a CI guard with a dependency-resolution change; two issues, one PR breaks "one change, one PR" (ADR 0005) | High |

## How banks and production ledgers do it

Regulated change management (DORA ICT change management, ITIL) separates
**projects** (planned scope, budget, release train) from **standard and minor
changes** on a live system. A pre-approved, low-risk change, such as a pipeline
control or a repository-routing fix, goes through its own change record and
the normal four-eyes review on the exact version, not through a new project
phase. What makes it auditable is the change ticket (here the issue), the
approval bound to a commit (here the `approve-pr` record and `staff-approved`)
and the control evidence (CI). Separation of duties for repository
configuration is enforced by a control that fails the pipeline, not by
documentation: banks run CODEOWNERS or equivalent ownership checks as required
status checks, because a hook on a developer machine can be bypassed.

## Decision

**Option (b).** Two non-task PRs, one per issue, each from its own branch
created from `origin/main`, each with its own record declaring its protected
paths (this record for `ci/codeowners-sync-check`, record 0049 for
`build/central-before-confluent`).

Against the goal:

- Money (1): untouched by either change.
- Bank practice (2): these are minor changes to a released system, not a
  phase; option (a) dresses them up as a project.
- Consistency of the flow (3): #84 turns a documented rule (CODEOWNERS is
  generated from `.agents/protected-paths.txt`) into an enforced one; the
  required check is where it belongs.
- Reviewability (4): one issue, one branch, one PR, each a few lines; the
  `approve-pr` review reads the whole diff, as it did for #125 and #126.
- Later phases (5) and no speculative scope (6): no roadmap phase, milestone
  or task ids are invented. If a future phase is planned, T-046 stays the next
  free task id.

Scope of #84 (this branch):

1. `.github/workflows/ci.yml`: a step `CODEOWNERS in sync` in the existing
   **Build and test** job, before `Verify`, running
   `scripts/guard-paths.sh --check-codeowners`. It goes in the required job,
   not a new job, so it is enforced by branch protection without changing the
   required-check names. This is the real barrier.
2. `scripts/verify.sh`: run the same check right after the
   `stop_hook_active` early exit and **before** the "nothing outside
   `.agents/`, `docs/`, `*.md`" early exit, because
   `.agents/protected-paths.txt` lives under `.agents/`. On drift, exit 2 with
   the script's message on stderr so the agent regenerates `CODEOWNERS` in
   the same turn. It needs no Maven and costs milliseconds. Update the header
   comment of `verify.sh` to list it.
3. No change to `scripts/guard-paths.sh`, `.github/CODEOWNERS` or
   `.agents/protected-paths.txt`. If `--check-codeowners` fails on current
   `main`, stop and ask again (`undeclared-protected-path`) rather than widen
   this record.
4. Evidence in the PR body: the check passes on the branch, and fails (exit
   1, and `verify.sh` exit 2) on a throwaway local drift that is not
   committed.

## Consequences

For both PRs:

- No `tasks.json` entries, no milestone, no roadmap change, no new issues:
  the PRs close #84 and #82 with `Closes #N`, which `check-task-sync.sh` does
  not track (it checks only issues mapped to tasks).
- PR body from `.github/pull_request_template.md`, "Decisions" listing this
  record (and 0049 for #82). No `Verdict:` line is needed for the merge path:
  the gate merges non-task PRs on `staff-approved` only.
- Once checks on the head are green or pending, ask the staff engineer
  `approve-pr` with the PR number and head SHA; commit the approval record on
  the branch, push, wait for the gate run on the new head (record 0038), then
  add `staff-approved`.
- Append one line per merged PR to `.agents/progress.md` and regenerate
  `.agents/STATE.md` in the next `chore(agents)` bookkeeping commit, which
  rides on the next branch, never on `main`.
- No tag: these are post-release fixes. A `v1.0.1` would need its own
  `release` record and is not needed for a portfolio.
- `human-approved` on the issues stays the owner's mark; the agent neither
  adds nor removes it.
- No ADR is needed: neither change is an owner-level architectural decision.

## Protected paths

- `.github/workflows/ci.yml`
- `scripts/verify.sh`
