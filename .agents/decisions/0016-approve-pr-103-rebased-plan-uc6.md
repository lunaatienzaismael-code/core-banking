# 0016 — Approve PR #103 on the rebased head: Phase 9 plan for UC6 reconciliation

- Date: 2026-11-30
- Trigger: approve-pr
- Task: none (plan PR for Phase 9: T-040, T-041)
- PR: #103
- Approved head: 69295455cedc93d575ee2970c2dfe39724cb1269
- Status: Approved by staff engineer

## Question

PR #103 was rebased per record 0015. Can the new head `6929545` merge? This
record supersedes the approval `0013-approve-pr-103-plan-uc6-reconciliation.md`
(at `7f13904`, approved head `e8b6ebe`), which was dropped from the branch by
record 0015 and never reached `main`.

Checked read-only:

- `origin/docs/plan-uc6-reconciliation` = `6929545`; `origin/main` =
  `c827436`. `git log origin/main..6929545` is exactly one commit,
  `docs(plan): plan UC6 reconciliation as T-040 and T-041`.
- `git diff origin/main...6929545`: the same seven files as `e8b6ebe`; no file
  under `.agents/decisions/` changes, so no duplicate record number lands.
- `git range-diff 807fb66..e8b6ebe origin/main..6929545`: differences only in
  `.agents/STATE.md` and `.agents/progress.md` context. `progress.md` is `+1`
  (`2026-11-29 · phase 9 · planned · UC6 → T-040..T-041`), appended after
  `main`'s lines, nothing rewritten. `STATE.md` matches the generator's output
  (2 todo, next ready T-040, PR #103 open, last events in order).
- `git diff e8b6ebe 6929545` on `.agents/tasks/`, `docs/adr/` is empty: the
  briefs T-040, T-041 and ADR 0015 are byte-identical to what 0013 reviewed.
  `tasks.json` keeps T-039 `done` from `main` and adds T-040, T-041 as `todo`.
- Checks on `6929545`: Build and test, End-to-end tests, Mutation testing
  green; Docker image in progress; Autonomy gate failure is the expected
  missing-label state, not a code check. None red on the build.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve `6929545`, carrying over 0013's review and binding interpretations | Content reviewed in 0013 is unchanged; conflict resolution matches 0015 exactly; checks green; the interpretations survive the dropped record | Docker image still running | High: docs and `.agents/` only |
| Wait for the Docker image check | Every check final | No code changed; the gate waits for required checks anyway | High |
| Reject | none found | No finding to justify it | High |

## How banks and production ledgers do it

In merge-queue change control an approval binds to the exact artefact that
ships; after a rebase with a conflict, the reviewer verifies that the delta
against the approved version is only the resolution (a range-diff), then
re-approves the new identifier. Evidence from the superseded approval is
carried forward explicitly, not by reference to an artefact that no longer
exists. The plan itself follows end-of-day reconciliation practice: a
read-only control that reports breaks (per-currency imbalance, aged payments
measured from the ISO 20022 acceptance date-time) for adjusting entries, never
edits history.

## Decision

**Approve PR #103 at head `69295455cedc93d575ee2970c2dfe39724cb1269`.** The
diff is the plan 0013 approved, plus a conflict resolution that is exactly the
one record 0015 prescribed: append-only log kept append-only, derived
`STATE.md` regenerated (goals 3, 4). No money logic, no guard, no protected
path outside 0015's list is touched (goal 1). Pending Docker image is not red.

Because 0013 is no longer on the branch, its binding interpretations are
restated here and remain what the evaluator reviews against:

1. **T-040, counter check**: "check that per-account counters equal their
   postings' sums only if cheap" is **out of scope** for T-040. It is not an
   AC of UC6; counters are kept equal inside the posting transaction
   (ADR 0009). The evaluator neither requires nor penalises it.
2. **T-041, age reference**: a payment's age is `now(Clock) - initiated_at`;
   exactly at the threshold is not stuck.
3. **Unplanned Phase 9 roadmap items** (OpenTelemetry, business metrics +
   Grafana dashboard, chaos test, k6 load test): option A of 0013 stands. A
   second Phase 9 plan PR adds ACs to `docs/spec.md`, the ADRs (new
   dependencies decided through a staff-engineer record) and briefs. A
   Phase 9 close PR will not be approved while they are neither done nor
   descoped by a later record.

## Consequences

- The caller commits record 0015 and this record as the branch's
  `chore(agents)` bookkeeping commit, with one `progress.md` line for the
  rebase and the approval, pushes, and adds `staff-approved` on that new
  head. Only `.agents/decisions/0015-*`, `.agents/decisions/0016-*` and
  `.agents/progress.md` (plus a regenerated `STATE.md`) may differ from
  `6929545`; any other change needs a new `approve-pr`.
- If `main` moves again before merge, the standing rebase authorization
  (record 0008) applies only if the rebase is clean; otherwise ask again.
- The PR body lists 0015 and 0016 under "Decisions" and drops the reference to
  the superseded 0013-approve-pr-103.
- T-040 and T-041 proceed as briefed with the interpretations above.
