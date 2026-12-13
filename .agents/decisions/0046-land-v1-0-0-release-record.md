# 0046 — Land the v1.0.0 release record on main after the owner pushed the tag

- Date: 2026-12-13
- Trigger: owner-level decision (release bookkeeping)
- Task: none (release of Phase 10, milestone 10)
- Status: Decided by staff engineer

## Question

The annotated tag `v1.0.0` is now on origin (tag object `f75e957`, peeled to
`0c9f8c89dd62525a6223a70f29f66bdfb3727410`), pushed by the owner after the
agent's push failed. The branch `origin/chore/release-v1-0-0` (head
`9e61294`, one commit on top of `origin/main` `0c5ec4e`, no PR) holds record
0045 (the release approval), one `progress.md` line saying the tag push was
pending, and a regenerated `STATE.md`. None of it is on `main`. What happens
to that branch?

Verified state (2026-12-13):

- `0c9f8c8` is an ancestor of `origin/main`; the remote tag is annotated and
  targets exactly the commit record 0045 approved (option A there).
- `origin/main` is still `0c5ec4e`, so the branch needs no rebase.
- Highest record on `origin/main` is 0044; 0045 exists only on the branch.
- No open PR.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Open a PR from the branch as it is | Lands 0045, the authority for the tag | `main` would end on a "pending" tag push that is no longer true; no record of who pushed the tag | Reversible by a later commit |
| (b) Delete the branch | Nothing to review | The approval behind a published release tag never reaches `main`: the audit trail has a gap (0044 → no 0045), and the release is missing from `progress.md` | Branch can be restored only from a local ref |
| (c) Add one forward commit to the branch (this record, a follow-up `progress.md` line, a regenerated `STATE.md`), then open the PR and send it to `approve-pr` | Full trail on `main`: approval (0045), its execution by the owner (0046), the progress log stays append-only and true; no history rewrite | One more commit to review | Reversible by a later commit |

## How banks and production ledgers do it

In regulated change management (DORA ICT change management, bank change
boards) every production release carries its approval and its execution
record in the system of record, including who executed it when the executor
differs from the planned one. Records are append-only: a step that failed is
not erased; a later entry records the completion. This is the same rule as a
ledger correction: post a new entry, never edit the old one.

## Decision

**Option (c).** Record 0045 must reach `main`: it is the approval behind a
published tag, and leaving it on a branch breaks the decision trail. It is not
rewritten (records are never overwritten, and its content is still correct:
target, version and milestone close are what happened). The fact that the
owner pushed the tag is recorded here, and `progress.md` gets a new line
instead of an edit to the "pending" line, which is true as history. A forward
commit on the unmerged branch is preferred over a force-push or a fresh
branch. No money logic and no guard is touched; no ADR is needed.

## Consequences

1. On `chore/release-v1-0-0` (at `9e61294`), add one `chore(agents)` commit
   with: this record; the `progress.md` line
   `2026-12-13 · release · done · tag v1.0.0 pushed by the owner at 0c9f8c8 (annotated; records 0045, 0046)`;
   `STATE.md` regenerated with `scripts/state.sh`. Do not edit record 0045 or
   the existing progress line.
2. Push the branch (fast-forward, no force) and open a PR to `main` following
   the PR template; no issue to close.
3. Call the staff engineer with `approve-pr` on that PR and head; merge per
   the gate on approval.
4. No tag operation: `v1.0.0` stays where it is.
5. After merge, the branch may be deleted.
