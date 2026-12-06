# 0030 — Approve PR #114: plan Phase 10 (Showcase)

- Date: 2026-12-06
- Trigger: approve-pr
- Task: none
- PR: #114
- Approved head: 78b9d91b085462012c913a56950ed3bbdec8ba14
- Status: Approved by staff engineer

## Question

Can PR #114 (`docs/plan-phase-10-showcase`), the plan PR that record 0029
asked for, be approved at head `78b9d91`? A plan PR cannot merge on an
evaluator verdict (AUTONOMY.md), so it needs `staff-approved`.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve | Diff matches record 0029 exactly; unblocks T-042..T-045 and the path to `v1.0.0` | None found | High: briefs and `tasks.json` entries are edited field by field before work starts |
| Reject | None: no finding to fix | Stalls the last phase for nothing | n/a |

## How banks and production ledgers do it

Change control approves a release plan (scope, deliverables, what is
descoped and why) before the work items are opened, and checks that every
deliverable has a verification step. Here that maps to: each brief has
criteria with evidence, and the installation procedure (one-command start)
is verified by a CI run rather than by a statement in a README.

## Decision

**Approve.** Review of `git diff origin/main...78b9d91` (9 files, 2 commits:
the record 0029 commit and the plan commit):

- **Matches record 0029.** Four enabling tasks, `use_case: null`, phase 10,
  starting at T-042: one-command start (`build`), diagrams (`docs`), agents
  page (`docs`), final README (`docs`, depends on the other three). The
  T-042 brief lists `.github/workflows/**` under `## Protected paths`, limits
  the CI change to a new smoke job and keeps existing jobs and thresholds
  unchanged. No `/plan-feature` run, `docs/spec.md` untouched.
- **Money and consistency (goal 1, 3).** No code. T-043 requires the real
  saga (outbox, Kafka, inbox, risk, reservation, posting, compensation) and
  the invariants as stated in ADRs 0004 and 0009; T-045 B1 restates them.
- **Reviewability (goal 4).** Every criterion is checkable: T-042 B3 is a CI
  job running exactly the quoted command with health checks on all three
  services; T-045 B3 must quote that command verbatim. Checked against the
  repo: the three Dockerfiles exist and Redis is already in the compose file,
  so B1 needs no service changes.
- **Schema.** New `tasks.json` entries satisfy `tasks.schema.json` (required
  fields, enums, `acceptance_criteria: []` allowed for enabling work, branch
  names in briefs match the pattern for their type).
- **Roadmap.** The demo GIF is descoped to "optional and unscheduled" with a
  pointer to 0029, not deleted; "one-command start proven by a CI smoke job"
  is added. Tag `v1.0.0` kept.
- **Bookkeeping.** One append-only `progress.md` line; `STATE.md` consistent
  with it (4 todo, next ready T-042).
- **Guards.** No protected path is changed in this PR (checked against
  `.agents/protected-paths.txt`); no threshold, test, gate or evaluator touched.
- **Checks of the head.** "Build and test", "End-to-end tests", "Mutation
  testing" and "Autonomy gate" are pending (in progress), none red.

Non-blocking note for the planner: T-042 says `scripts/` for an optional
wrapper; the wrapper must be a new file, since several existing `scripts/*`
files are protected and are not declared in the brief.

## Consequences

- Commit this record on the branch, push, then add `staff-approved`; the gate
  merges once the checks of the new head are green. If any check turns red,
  this approval does not cover it.
- List records 0029 and 0030 under "Decisions" in the PR body.
- After merge: create milestone "Phase 10 — Showcase" and issues for
  T-042..T-045, then `/run-task` starts T-042.
