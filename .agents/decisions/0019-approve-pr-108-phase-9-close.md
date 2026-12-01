# 0019 — Approve PR #108: close Phase 9 (UC6) and descope unspecified ops items

- Date: 2026-12-01
- Trigger: approve-pr
- Task: none (phase-close PR for Phase 9)
- PR: #108
- Approved head: b99596c2258148ffb03f0268295eb565c8194991
- Status: Approved by staff engineer

## Question

Can PR #108 (`chore/phase-9-close`, three commits: `53e4f2c chore(agents):
mark T-041 done after PR #107 merged`, `d82db72 docs(roadmap): close phase 9
and descope unspecified ops items`, `b99596c chore(agents): record staff
approval to push the phase 9 close branch`) merge as the Phase 9 close PR?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve | Diff matches decision 0017 "Consequences" item 2 exactly; both Phase 9 tasks merged; bookkeeping consistent with GitHub; no protected path, no code; unblocks the `v0.6.0` release record and the Phase 10 plan | None found | Full: docs and agent state only; any descoped item can return as a new UC with ACs |
| Reject | None: no finding to fix | Delays the phase close for no defect | n/a |

## How banks and production ledgers do it

A change-control close in a bank is a documentation and sign-off step: the
change log states what was delivered against accepted requirements and what was
explicitly descoped, and the sign-off cites the record that authorised the cut.
Here the roadmap states delivery (ADR 0015 end-of-day reconciliation, T-040 and
T-041) and the descoping, pointing at decision 0017; the sign-off is this
record, bound to the head SHA (four-eyes at the merge into the production line).

## Decision

Approve. Review of the whole diff against `origin/main` (6 files, docs and agent
state only, no code, no guard touched):

- `docs/roadmap.md`: Phase 9 ticked, the description narrowed to end-of-day
  controls, a ticked sub-item for ADR 0015 and T-040/T-041, and a plain
  (no-checkbox) descoping line for OpenTelemetry, metrics + Grafana, the chaos
  test and k6, citing decision 0017 and noting metrics would build on the
  ADR 0015 report events. Matches 0017 item 2; the reconciliation job is
  recorded as delivered, not descoped; `docs/spec.md` is untouched, as 0017
  requires. Tag `v0.6.0` stays named.
- `.agents/decisions/0017-…`: the scope record; consistent with decision 0013
  and the goal order. I confirm it.
- `.agents/decisions/0018-…`: the push authorization for this branch; it keeps
  the permission system and the merge control untouched. I confirm it.
- `.agents/tasks.json`: only T-041 `in_review` -> `done`; PR #107 is `MERGED`
  on GitHub, so GitHub-owned `done` is respected. T-040 and T-041, the only
  Phase 9 tasks, are both `done`.
- `.agents/progress.md`: one appended line, append-only kept.
- `.agents/STATE.md`: regenerated content consistent with the above (Phase 10,
  no tasks planned, no open PRs besides this one at generation time).
- Protected paths: none of the six files matches `.agents/protected-paths.txt`.

Checks on the head (Autonomy gate, Build and test, End-to-end tests, Mutation
testing) are pending, none red; approval is valid only for this head and only if
they finish green, since `main` protection requires "Build and test".

No ADR needed: no architectural change.

## Consequences

The caller:

1. Commits this record in an `.agents/`-only `chore(agents)` commit on
   `chore/phase-9-close`, pushes, then adds `staff-approved`; the gate merges
   (rebase merge) once the checks are green. The approved content is that of
   head `b99596c`; the only later change allowed is this record. Any other new
   commit needs a new approval.
2. After the merge, asks for a `release` record for tag `v0.6.0` and the
   Phase 9 milestone close (milestone with no open issue; tag must not exist).
3. Opens the Phase 10 (Showcase) plan PR from `main`, per decision 0017 item 3.
