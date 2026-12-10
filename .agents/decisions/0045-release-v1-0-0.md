# 0045 — Release v1.0.0 (Phase 10, Showcase) and close milestone 10

- Date: 2026-12-10
- Trigger: release
- Task: none (release of Phase 10, milestone 10)
- Status: Approved by staff engineer

## Question

May the agent close milestone 10 (Phase 10 — Showcase) and create and push
the annotated tag `v1.0.0`? Which commit does the tag point at, and is
`v1.0.0` (not `v0.7.0`) the right version when `AUTONOMY.md` speaks of
`v0.X.0`?

Verified state (2026-12-10):

- Phase-close PR #124 (`chore/phase-10-close`, approved in 0037) is `MERGED`.
  It landed on `main` as two commits:
  `49da03a chore(agents): close phase 10 and mark T-045 done` and
  `0c9f8c8 chore(agents): record staff approval of PR 124`.
- The PR's final head `fa7f7b0` has the same tree as `0c9f8c8`
  (`7faed52`), and its check runs are all green: Autonomy gate, Build and
  test, Docker image, End-to-end tests, Mutation testing, Stack smoke test.
  The tree of `49da03a` equals the earlier head `f81096f`, whose CI runs were
  cancelled (superseded); it differs from `0c9f8c8` only by the record
  `.agents/decisions/0037-…md`.
- `main` has moved on since: `0c9f8c8..origin/main` carries post-phase gate and
  `gh-rest.sh` fixes (#125, #126, #127; records 0038–0044).
- Open issues on GitHub: #76, #82, #84, all with no milestone. None is in
  milestone 10.
- Tags on origin: `v0.1.0`..`v0.6.0`, all annotated, each at its phase-close
  commit (`v0.6.0` → `0f0d5af`). `v1.0.0` does not exist.
- `docs/roadmap.md` Phase 10 says "Tag `v1.0.0`"; record 0029 decided "Tag
  `v1.0.0`: yes, … target the phase-close commit, not a later `main` tip";
  record 0037 left the tag choice to this record.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| A. `v1.0.0` at `0c9f8c8` (last commit of the phase-close PR) | Bound to the exact tree CI built and passed in full (`fa7f7b0`'s tree); contains the phase's own approval record; excludes post-phase work | Not literally the "close phase" commit; one `.agents/` record later than it | Create-only; deletable before anyone consumes it |
| B. `v1.0.0` at `49da03a` (the "close phase 10" commit) | Matches the commit subject of earlier tag targets | Its tree never had a completed CI run (runs on `f81096f` were cancelled); misses the approval record that is part of the phase's audit trail | Same as A |
| C. `v1.0.0` at `origin/main` tip `0c5ec4e` | Newest flow fixes included | Ships post-phase changes under the Phase 10 version; breaks 0022/0029 precedent | Moving a pushed tag is a force operation |
| D. `v0.7.0` instead of `v1.0.0` | Literal reading of `AUTONOMY.md` ("`v0.X.0`") | Contradicts the roadmap and record 0029; Phase 10 is the last roadmap phase and completes the spec's scope (UC1–UC6 plus showcase), which is what a 1.0 signals | Cheap now, confusing later |

## How banks and production ledgers do it

In regulated change management (DORA ICT change management, typical bank
release boards) a release identifier is bound to one immutable, verified
build: the artifact that passed the pipeline is the one that is labelled, never
an untested neighbour with the same intent. Every change item it ships is
closed in the tracker before sign-off, and published release labels are never
retargeted. Semantic versioning (`1.0.0`) marks the first release whose
public scope is complete and stable; pre-1.0 numbers signal scope still in
flux. Core banking vendors follow the same convention: a GA (1.0) when the
contracted scope is delivered, minor versions before.

## Decision

**Approve: close milestone 10 and push the annotated tag `v1.0.0` at
`0c9f8c89dd62525a6223a70f29f66bdfb3727410` (option A).**

- Version: `v1.0.0`, not `v0.7.0`. The roadmap names it and record 0029
  decided it; the `v0.X.0` wording in `AUTONOMY.md` describes ordinary phases,
  and Phase 10 is the final phase that completes the spec's scope. This is a
  reading of the policy, not a change to it.
- Target: the last commit the phase-close PR landed. It is the intent of
  0022/0029 (the state that closed the phase's scope, not a later tip), and it
  is stronger than `49da03a` on the deciding criterion: its tree is exactly
  the tree whose full CI (build, e2e, mutation, Docker image, stack smoke)
  passed. The only difference from `49da03a` is an `.agents/` record, so no
  code or doc shipped differs between them. This refines 0022's "phase-close
  commit" to "last commit of the phase-close PR"; it supersedes nothing.
- Release rule met: PR #124 merged, milestone 10 has no open issue (the three
  open issues carry no milestone), the tag does not exist.
- No money logic is touched; no ADR is needed.

## Consequences

1. Immediately before acting, re-verify with `scripts/gh-rest.sh list-issues
   open` that no open issue has milestone 10, and with `git ls-remote --tags
   origin v1.0.0` that the tag is absent. If either check fails, stop and ask
   for a new `release` record.
2. `scripts/gh-rest.sh close-milestone 10`.
3. Create and push the annotated tag (create-only; this record authorizes no
   other tag operation):
   `git tag -a v1.0.0 0c9f8c89dd62525a6223a70f29f66bdfb3727410 -m "v1.0.0 — Phase 10: showcase"`
   then `git push origin refs/tags/v1.0.0`.
4. Append the release to `.agents/progress.md` and regenerate `STATE.md` in
   the next `chore(agents)` bookkeeping commit, with this record.
