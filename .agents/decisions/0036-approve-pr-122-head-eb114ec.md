# 0036 — Approve PR #122 at head eb114ec

- Date: 2026-12-08
- Trigger: approve-pr
- Task: none
- PR: #122
- Approved head: eb114ec8e9883dfdca37aa0efbef68caf903b7b3
- Status: Approved by staff engineer

## Question

Record 0035 rejected PR #122 at head c51e7f4 only because End-to-end tests was
red (a Maven Central fetch failing in the image build), and said the content
verdict carries over to a new head if `git diff c51e7f4 eb114ec` touches only
`.agents/`. Can PR #122 be approved at head eb114ec?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve eb114ec | All functional checks green on the exact head; delta since the reviewed content is bookkeeping only (`.agents/`), as 0035 required | None found | High: a forward PR can amend the scripts or docs |
| Reject again / re-review in full | Maximal caution | Re-reviews content already judged sound in 0035; no new code to review | n/a |

## How banks and production ledgers do it

Change management in regulated shops approves a specific build artefact: the
approval binds to the exact revision whose pipeline ran green, and a
documentation-only delta on top of an already reviewed change does not reopen
the technical review (four-eyes on the code, evidence on the exact SHA). That
is what this record does: the approval names the head SHA, and the CI evidence
is from that same SHA.

## Decision

Approve. Verified:

- `git diff --stat c51e7f4 eb114ec` touches only
  `.agents/decisions/0035-reject-pr-122-head-c51e7f4-red-e2e.md` (new) and one
  appended line in `.agents/progress.md` (the T-044 note, append-only kept). The
  condition set in record 0035 holds, so its content verdict carries over.
- Checks on eb114ec: Build and test, End-to-end tests, Mutation testing, Docker
  image and Stack smoke test all `success`. Autonomy gate is `failure` only for
  the missing approval, which this record supplies.
- No guard is weakened by the delta: no threshold, test, gate, path guard or
  evaluator change in the new commit.

Against the goal: no money logic is touched; the change improves reviewability
and evidence discipline (the verdict binds to the reviewed SHA).

## Consequences

- Commit this record on `chore/pr-verdict-and-ci-evidence` (`.agents/` only) and
  push. Because pushing changes the head, the caller may treat this approval as
  carrying over to the new head under the same rule as 0035: the delta from
  eb114ec must touch only `.agents/` and the new head's checks must be green or
  pending (never red) for the gate to auto-merge.
- No ADR needed.
