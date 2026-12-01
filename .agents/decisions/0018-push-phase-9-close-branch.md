# 0018 — Push chore/phase-9-close and open the Phase 9 phase-close PR

- Date: 2026-12-01
- Trigger: owner-level decision (push of a flow branch outside the session's designated branch)
- Task: none (Phase 9 close, decision 0017)
- Status: Decided by staff engineer

## Question

Local branch `chore/phase-9-close` is 2 commits ahead of `origin/main`
(`53e4f2c` T-041 `done` bookkeeping, `d82db72` roadmap Phase 9 close per
decision 0017), based on the current `origin/main` (`1381506`). The cloud
session's own instructions say to push only to `claude/confident-brown-6d8xjn`,
and a push there was denied by the permission classifier. `/run-task` and
`AUTONOMY.md` ("End of phase") say to push the flow branch and open the
phase-close PR with `scripts/gh-rest.sh`; the gate merges it only with
`staff-approved`. The user said: "if the staff engineer authorizes it, go
ahead". Does the staff engineer authorize pushing `chore/phase-9-close` to
`origin` (no force, not `main`) and opening the phase-close PR?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Authorize: plain push of `chore/phase-9-close`, open the phase-close PR | Follows the flow's branch naming and `AUTONOMY.md` "End of phase" exactly; the PR is reviewed and merged only through the gate with a separate `approve-pr` record; no protected path, no force, no `main` | Pushes a branch other than the one the session instructions name | High: an unmerged remote branch and PR can be closed and deleted |
| (b) Push the same commits to `claude/confident-brown-6d8xjn` and open the PR from there | Matches the session's designated branch | Branch name breaks the `<type>/<slug>` convention the flow and history rely on; that push was already denied, so it does not unblock anything | High |
| (c) Do not push; stop and leave the phase-close for the owner | No action outside the session instructions | The flow waits on the owner, which decision 0003 removes; Phase 9 cannot close and the Phase 10 plan stalls | High |

## How banks and production ledgers do it

Change control in banks separates *who may propose* a change from *who may
put it into production*. Raising a change request on a feature branch is a
low-risk, routinely allowed act; the control sits at the merge into the
production line (four-eyes approval, audit trail, protected branch). Here the
same shape holds: pushing a non-`main` branch is proposing; `main` stays
protected by branch protection, the required CI check and the Autonomy gate,
and the merge still needs its own `approve-pr` record bound to the head SHA.

## Decision

Option (a). On the project's own policy this push needs no special
authorization: `AUTONOMY.md` lists pushing the flow branch and opening the PR
among the things the agent does without stopping, and "End of phase" requires
a phase-close PR. The branch touches no protected path
(`.agents/STATE.md`, `.agents/progress.md`, `.agents/tasks.json`,
`.agents/decisions/0017-…`, `docs/roadmap.md`), carries no money or ledger
change (goal 1 unaffected), is a plain fast-forward push of an unmerged branch
(no force, not `main`), and the real control, the gate plus a separate
`approve-pr` record, is untouched (goals 3 and 4). It keeps the readable
branch-per-PR history (goal 5). Option (c) contradicts decision 0003; option
(b) breaks the naming convention and is already denied.

Limit of this record: it decides the project question. It is not consent
toward the session's permission system and does not override it. The user's
own message ("if the staff engineer authorizes it, go ahead") is what, with
this record, covers the push. If the permission classifier denies the push
again, the agent must not work around it (other remote, other tool, other
branch name, API upload of the tree): it stops and asks the user to permit
the push in the permission prompt.

## Consequences

The caller now:

1. Pushes `chore/phase-9-close` to `origin` with a plain `git push -u origin
   chore/phase-9-close` (no `--force`, no `main`).
2. Opens the phase-close PR with `scripts/gh-rest.sh`, body from
   `.github/pull_request_template.md`, listing decisions 0017 and 0018 under
   "Decisions". This record is committed on the branch before the PR is
   approved (bookkeeping commit under `.agents/`).
3. Asks the staff engineer for `approve-pr` on the PR head; only after that
   record is committed and pushed does it add `staff-approved`. The gate
   merges.
4. If the push is denied again: stops, does not retry by another route, and
   asks the user to allow it.
