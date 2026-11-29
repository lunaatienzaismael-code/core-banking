# 0014 — Approve PR #102: close Phase 8 (UC5) and descope notification-service

- Date: 2026-11-29
- Trigger: approve-pr
- Task: none (phase-close PR for Phase 8)
- PR: #102
- Approved head: 895e254040b9d79f2f677bbd0750bd75d8f0d862
- Status: Approved by staff engineer

## Question

Can PR #102 (`chore/phase-8-close`, one commit `895e254 docs(roadmap): close
phase 8 and descope notification-service`) merge as the Phase 8 close PR?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve | Diff matches decision 0013 exactly; all Phase 8 tasks merged; bookkeeping consistent with GitHub; unblocks the `v0.5.0` release record and Phase 9 planning | None found | Full: docs and agent state only; a later PR can re-add the notification item with a UC |
| Reject | None: no finding to fix | Delays the phase close for no defect | n/a |

## How banks and production ledgers do it

A release or change-control close in a bank is a documentation and sign-off step:
the change log states what was delivered against the accepted requirements and
what was explicitly descoped, and the sign-off references the record that
authorised the cut. This PR does the same: the roadmap states delivery (UC5,
T-035..T-039) and the descoping, pointing at decision 0013.

## Decision

Approve. Review of the whole diff against origin/main (5 files, docs and agent
state only, no code, no guard touched):

- `docs/roadmap.md`: Phase 8 ticked and renamed to "Risk control (UC5)", with
  sub-items for ADR 0014 (exists, `docs/adr/0014-risk-assessment.md`) and
  T-035..T-039, plus the descoping line for `notification-service` referencing
  decision 0013. Matches 0013 "Consequences" item 1; no UC or AC added to
  `docs/spec.md`, as 0013 requires.
- `.agents/decisions/0013-close-phase-8-descope-notification-service.md`: the
  scope record, consistent with the goal order (spec is the scope source, UC6
  reconciliation is the higher-value money proof). I confirm it.
- `.agents/tasks.json`: only T-039 `in_review` -> `done`; PR #101 is `MERGED`
  on GitHub, so GitHub-owned `done` is respected. All Phase 8 tasks are `done`.
- `.agents/progress.md`: two appended lines, append-only kept.
- `.agents/STATE.md`: regenerated content consistent with the above (no open
  PRs, Phase 9 with no tasks planned yet).

Checks on the head (Autonomy gate, Build and test, End-to-end tests, Mutation
testing) are pending, none red; approval is valid only for this head and only if
they finish green, since `main` protection requires "Build and test".

No ADR needed: no architectural change.

## Consequences

The caller:

1. Lets the gate merge PR #102 (rebase merge) at head `895e254` once the checks
   are green; a new head needs a new approval.
2. After the merge, asks for a `release` record for tag `v0.5.0` and the Phase 8
   milestone close (milestone must have no open issue; tag must not exist).
3. Opens the Phase 9 (UC6) plan PR, per decision 0013.
