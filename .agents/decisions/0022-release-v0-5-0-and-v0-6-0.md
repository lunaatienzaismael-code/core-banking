# 0022 — Release v0.5.0 (Phase 8) and v0.6.0 (Phase 9) after closing their done issues

- Date: 2026-12-03
- Trigger: release
- Task: none (releases of Phase 8, milestone 8, and Phase 9, milestone 9)
- Branch: `chore/gh-rest-close-issue`
- Status: Approved by staff engineer

## Question

May the agent close milestone 8 (Phase 8 — Risk and notifications, UC5) and
milestone 9 (Phase 9 — Operations and resilience, UC6) and push the tags
`v0.5.0` and `v0.6.0`? Must the issues still open in those milestones be
closed first, and which commit does each tag point at?

Verified state (2026-12-03):

- Phase-close PRs merged: #102 (approved in 0014) landed on `main` as
  `58ee30d docs(roadmap): close phase 8 and descope notification-service`;
  #108 (approved in 0019) landed as
  `0f0d5af docs(roadmap): close phase 9 and descope unspecified ops items`.
  Both PR heads had "Build and test", "End-to-end tests", "Mutation testing"
  and "Docker image" green (`f8b6acf`, `e7eb88c`).
- Tags on origin: `v0.1.0`..`v0.4.0` only; `v0.5.0` and `v0.6.0` do not exist.
- Every task of both phases is `done` in `tasks.json` with a merged PR, but
  their issues are still **open** on GitHub although each PR body says
  `Closes #N`:

  | Milestone | Issue | Task | Merged PR |
  |---|---|---|---|
  | 8 | #81 | T-034 | #85 |
  | 8 | #88 | T-036 | #96 |
  | 8 | #89 | T-037 | #99 |
  | 8 | #90 | T-038 | #100 |
  | 8 | #91 | T-039 | #101 |
  | 9 | #104 | T-040 | #106 |
  | 9 | #105 | T-041 | #107 |

  Note #81 (T-034) is in milestone 8 too; the question listed only #88–#91.
- `scripts/gh-rest.sh`, the only GitHub channel of the flow, has no subcommand
  that closes an issue, and it is a protected path.
- Previous tags are annotated and point at the phase-close commit of their
  phase (`v0.4.0` → `5bdd6cb chore(agents): close phase 7`), not at the tip of
  `main` at release time.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| A. Close the milestones and tag now, leave the issues open | Fastest | Breaks the release rule ("milestone has no open issue"); GitHub shows done work as open, contradicting "GitHub owns `done`"; a reviewer sees a closed milestone with open issues | Easy to fix later, but the release record would be false when written |
| B. Close the 7 issues first (completed, comment linking the merged PR), via a new `close-issue` subcommand in `gh-rest.sh`; then close the milestones and push both tags at the phase-close commits | Issue tracker matches the merged history; the rule holds; the subcommand is small, closed-set, reviewable | One small protected-path PR before the release | Fully reversible (reopen issues, delete tags before anyone consumes them) |
| C. Ask the owner to close the issues by hand | No code change | The flow waits for the owner, which this role exists to avoid; it recurs every phase | — |
| D. Tag both releases at the current `origin/main` (`68c0eee`) | One commit to reason about | `v0.5.0` would contain Phase 9 code and flow changes; two tags on one tree say nothing; breaks the precedent of v0.1.0–v0.4.0 | Moving a pushed tag is a force operation; avoid |

## How banks and production ledgers do it

A release in a regulated shop is a change-management record: the release
identifier is bound to an exact, immutable build (one commit, one artifact),
and the release is signed off only when every change item it ships is closed
in the tracker with a link to its merged change (the audit trail an internal
auditor or a DORA ICT change-management review walks from ticket to commit to
artifact). Tickets left open against a shipped release are an audit finding,
not a cosmetic issue. Release tags are never retargeted after publication;
each version maps to the state that closed its scope, which is why a phase
release points at its phase-close commit and not at a later tip that already
carries the next phase's work.

## Decision

**Option B.** The issues must be closed before the milestones are closed and
before the tags are pushed.

- Integrity of the audit trail comes before speed: "GitHub owns `done`" and
  the release rule ("milestone has no open issue") are both violated by
  option A, and option C stalls the flow on the owner every phase.
- Tag targets follow the established precedent and the release practice above:
  - `v0.5.0` → `58ee30d324cb3381f11897193c9f55fdbf4586f6` (`58ee30d docs(roadmap): close phase 8 and descope
    notification-service`), annotated, message
    `v0.5.0 — Phase 8: risk control (UC5)`.
  - `v0.6.0` → `0f0d5afac5bd791c3ad43bd64f93fdd4a375ee72` (`0f0d5af docs(roadmap): close phase 9 and descope
    unspecified ops items`), annotated, message
    `v0.6.0 — Phase 9: operations and reconciliation (UC6)`.
  Not `origin/main`: its tip (`68c0eee`) carries post-phase flow changes
  (#109), and tagging it for v0.5.0 would ship Phase 9 under the Phase 8
  version.
- This record lets branch `chore/gh-rest-close-issue` edit `scripts/gh-rest.sh`
  to add one subcommand, `close-issue <n> [--comment-file <file>]`, that
  optionally comments and then `PATCH`es the issue to `state=closed`,
  `state_reason=completed`, returning `{"number","state"}` per the output
  contract (document it in the header). Nothing else in the wrapper changes;
  it stays a closed set.
- Probable root cause, to confirm, not to fix in this branch: the gate enables
  auto-merge with `github.token`, and merges performed under that token do not
  run the closing-keyword automation reliably (#87, merged otherwise, did
  close). The durable fix is that `/run-task`'s reconciliation, when it marks a
  task `done` from a merged PR, closes the task's issue if it is still open.
  That is a `.claude/**` change; it belongs in the same branch only if it is a
  few lines in `.claude/skills/run-task/SKILL.md`, and it is declared below.

## Consequences

1. Branch `chore/gh-rest-close-issue`: add the `close-issue` subcommand to
   `scripts/gh-rest.sh`; add to `.claude/skills/run-task/SKILL.md` the step
   "close the issue if still open" in the done reconciliation. Open the PR,
   request `approve-pr` from the staff engineer (protected paths), merge via
   the gate.
2. With the merged wrapper, close #81, #88, #89, #90, #91, #104, #105, each
   with a one-line comment `Done in #<PR> (merged).` using the table above.
3. Confirm with `scripts/gh-rest.sh list-issues open` that no issue remains in
   milestones 8 and 9; only then `close-milestone 8` and `close-milestone 9`.
4. Create and push the annotated tags `v0.5.0` at `58ee30d` and `v0.6.0` at
   `0f0d5af` (create-only; this record authorizes creating these two tags, not
   moving any existing tag). Verify neither exists on origin immediately before
   pushing.
5. Append the release to `.agents/progress.md` and regenerate `STATE.md` in
   the next bookkeeping commit.

If any step 2–3 check fails (an issue cannot be closed, or a milestone still
reports open issues), stop before tagging and ask for a new `release` record.

## Protected paths

- `scripts/gh-rest.sh`
- `.claude/skills/run-task/SKILL.md`
