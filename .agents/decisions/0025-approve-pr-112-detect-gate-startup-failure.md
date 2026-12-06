# 0025 — Approve PR #112: stop the flow when the Autonomy gate does not start

- Date: 2026-12-06
- Trigger: approve-pr
- Task: none
- Branch: chore/detect-gate-startup-failure
- PR: #112
- Approved head: 6d1877305eef99b007d29d0f0bd7e05928354d89
- Status: Approved by staff engineer

## Question

Does PR #112 (head `6d18773`) apply record 0024 faithfully: a read-only
`gate-runs` subcommand in `scripts/gh-rest.sh`, the `gate-startup-failure`
stop in the `run-task` and `status` skills, the stop condition in
`AUTONOMY.md` and the runbook in `docs/development.md`, without weakening a
guard and with no red check?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve | Diff matches record 0024 point by point; turns a silent stall into an explicit `needs-human` stop; only adds a read | Flow now depends on one more API read (workflow runs) | High: revert the four commits |
| Reject | None found on the merits | Leaves the flow able to stall silently on the next GitHub policy change | n/a |

## How banks and production ledgers do it

As recorded in 0024: a control that did not run is an incident distinct from
a control that said no, and it must raise an alert instead of blocking
silently (the pacs.002 RJCT vs. never-processed distinction). Runbooks name the
platform control by identifier and say how to recreate it; only the owner of
the control changes it (segregation of duties).

## Decision

**Approve head `6d1877305eef99b007d29d0f0bd7e05928354d89`.** Review against
record 0024:

- `scripts/gh-rest.sh gate-runs <sha>`: one `GET` on
  `actions/workflows/autonomy-gate.yml/runs?head_sha=<sha>`, argument count
  checked, output `[{"id","event","status","conclusion","created_at"}]`
  documented in the header's output contract. Read-only; no write, no settings
  endpoint. GitHub returns workflow runs newest first, which is what the
  skills rely on.
- `run-task`: "Gate did not start" is the first case for an open flow PR and
  also applies while waiting for the gate after a rebase carry-over. It stops
  as step 8 and says it is not a staff-engineer question and must not
  re-trigger, merge or touch settings. The "Never over a red check" rule is
  kept unchanged.
- `status`: `gate-runs` added to `allowed-tools` (read-only subcommand only)
  and the report line.
- `AUTONOMY.md`: new stop condition worded like `push-denied`; it adds a stop
  and removes none.
- `docs/development.md`: policy 25002, its scope, recreation (owner only),
  symptom and recovery (close/reopen), and the rename caveat.
- Scope stays on the gate workflow (option (g) of 0024 not taken). The four
  feature commits plus the record commit are atomic and conventional.

No guard is weakened. Thresholds, tests, the gate script and workflow, the
path guard and the evaluator are all unchanged. The only permission widening
is one read-only subcommand in `/status`'s allow-list, and record 0024
requested it. Checks of the head are pending (Autonomy gate in progress,
Build and test queued, E2E and mutation in progress), none red. Goal 1 is not
touched because the PR contains no ledger code.

**Duplicate record numbers (PRs #110 and #111).** Both branches add
`0022-*` and `0023-*` with different slugs: #110 has `0022-release-v0-5-0-and-v0-6-0`
and `0023-approve-pr-110-gh-rest-close-issue`, and #111 has
`0022-allow-rebase-force-push` and `0023-approve-pr-111-allow-rebase-force-push`.
No file collides, so Git merges both cleanly, but the numbering stops being a
unique key and references like "record 0022" become ambiguous. This needs a
follow-up. Renumbering an unmerged record is a rename and not an overwrite,
so the rule against overwriting records still holds:

- If either PR is still unmerged, rebase it and rename its two records to the
  next free numbers after everything on main and in open PRs. Today 0024 and
  0025 are taken, so use 0026 and 0027. Update every in-repo reference to
  them, such as the PR body "Decisions" list, `run-task`/`AUTONOMY.md` links
  and the `- Task`/self-references inside the record. The renamed head then
  needs a fresh `approve-pr` per record 0008/0016 (a different commit set).
- If both are already merged, open one `chore(agents)` PR that renames the
  later-merged pair (#111's if both merged) to the next free numbers and fixes
  references. That PR touches only `.agents/decisions/` and its references.
- Prevention: the caller picks `<nnnn>` as the next free number across `main`
  **and** all open flow branches, not only the local checkout. This record
  takes 0025 for that reason.

## Consequences

The caller now:

1. Commits this record on `chore/detect-gate-startup-failure` (or as the
   bookkeeping the flow uses) and sets `staff-approved` on PR #112 for head
   `6d18773`. The gate's auto-merge proceeds once checks are green. A new head
   needs a new `approve-pr` unless record 0008's range-diff carry-over applies.
2. Opens the renumbering follow-up for #110/#111 described above.
