# 0034 — Finalize a PR verdict over REST without drafts; one flow PR for the tool, the 0033 evidence rule and the run-task step

- Date: 2026-12-08
- Trigger: owner-level decision (flow design, protected paths)
- Task: none (follow-up of T-043, PR #120, and T-044, PR #121)
- Branch: chore/pr-verdict-and-ci-evidence
- Status: Decided by staff engineer

## Question

Record 0033 sends Docker-bound tasks through this path: push, open a **draft**
PR with `Verdict: CHANGES`, wait for CI, run the evaluator, then "set
`Verdict: APPROVE` in the body and mark the PR ready" (consequence 1.4). The
cloud agent cannot do that last step. T-043 (#120) and T-044 (#121) both got
stuck there, and a person finished each one by hand. The reasons:

- `scripts/gh-rest.sh` has no subcommand that edits a PR body or changes the
  draft state. The session classifier refused a raw `gh api` call, which was
  correct, and the agent did not work around it, which was also correct.
- GitHub REST cannot turn a draft into a ready PR. `PATCH /repos/{o}/{r}/pulls/{n}`
  accepts `title`, `body`, `state`, `base` and `maintainer_can_modify`, but not
  `draft`. The only way out of draft is the GraphQL mutation
  `markPullRequestReadyForReview`, and GraphQL is blocked in cloud sessions
  (header of `scripts/gh-rest.sh`).
- The 0033 policy amendment (`AUTONOMY.md` "Review evidence",
  `.claude/agents/evaluator.md`) was never written, and its branch does not exist.
- `/run-task` step 7 has no step that finalizes the verdict, and it opens
  `CHANGES` PRs as drafts, so a `review-exhausted` extension hits the same wall.

The questions:

1. How the verdict gets finalized: a new subcommand, guards, and whether draft
   PRs are needed at all.
2. How to split A (tool), B (0033 amendment), C (run-task step) into PRs.
3. Whether D (why `dockerd` did not start in the cloud session) needs a task now.

## Options

### Finalizing the verdict

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (1) Keep drafts. Add a GraphQL call for ready-for-review | Literal 0033 procedure | GraphQL is blocked in cloud sessions. Not feasible without widening permissions, and that is a guard change for convenience | n/a |
| (2) Keep drafts. The agent edits the verdict and a person marks the PR ready | No tool change for draft state | A human step on every Docker-bound task. That is what failed twice | Full |
| (3) **No draft on the step-7 path. Open a normal PR whose verdict line blocks the gate. Add `update-pr <pr> --verdict …` that rewrites only that line** | Fully REST. Draft was redundant: the gate already refuses any body without the exact `Verdict: APPROVE` line, and also checks that the latest `review-N.json` is `approve` on an ancestor of the head with only `.agents/` after it. Fixes the `review-exhausted` extension path too. Closed, narrow capability | A pending PR shows as "open" and not "draft" in the UI. A label or the body has to tell a reviewer it is not final | High: revert one subcommand and the skill text |
| (4) Generic `edit-pr-body --body-file` | Flexible | Lets the agent rewrite any part of the body, including claims about evidence. It is wider than the need, and the wrapper is meant to be a closed set (least privilege) | High |

### Guard on `update-pr`

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (g1) No guard. The gate is the only control | Single source of truth | The agent could write `APPROVE` before an approving review. The gate would still refuse the merge, but the body would be misleading | High |
| (g2) **The wrapper refuses `APPROVE` unless the latest `review-N.json` *at the PR head* has `verdict: approve`. The ancestry and `.agents/`-only checks stay in the gate** | Cheap, fail-closed check against a false body claim. No second copy of the gate's ancestry logic that could drift from it | Two places read `review-N.json` (one field each) | High |
| (g3) Copy the full gate check (ancestry, compare API, `.agents/`-only) into the wrapper | Strongest local check | Duplicates about 30 lines of the gate in a second language. Two controls drift apart, and drift is an audit finding in itself | Medium |

### Split

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (s1) Three PRs (A, B, C) | Each one is tiny | B and C edit the same procedure text (0033 item 2 says "draft PR first"), and A is useless without C. Three `approve-pr` rounds on overlapping lines, and in-between states where the policy names a path the tool cannot run | High |
| (s2) **One PR, three atomic commits (A, B, C)** | One coherent change: the rule, the tool that runs it, and the step that uses it. Still small (4 protected files, mostly text). One approval | A larger diff than any single one of (s1) | High: revert per commit |

## How banks and production ledgers do it

In regulated change management, the system that holds the merge (release)
decision checks the evidence itself. The ticket's status field is a
declaration, not the control. Segregation of duties then means the actor who
updates the status cannot also make it true. Here the gate is the control and
the `Verdict:` line is the declaration, so the declaration tool only needs
enough checking that it cannot lie outright (g2). It must not become a second
control that can disagree with the first (g3). Least privilege points the same
way: give a service account the one operation it needs, "set status", not
"edit record" (option 4). The same idea appears in payment flows. A pacs.002
status report says `PDNG` (pending) until settlement is confirmed, and that is
a different status from `RJCT`. Labelling pending evidence `CHANGES` mixes up
"not reviewed yet" with "reviewer rejected", and an auditor would flag that.

## Decision

**Option (3) with guard (g2), shipped as one PR (s2). D is not a task now.**

Against the goal:

- Goal 1 (money): no code, invariant or posting changes.
- Goal 2 (practice): the gate stays the only merge control. The agent gets
  one closed "set status" operation. Pending is reported as pending, not as
  rejected.
- Goal 3 (consistency): every guard stays in place. The gate still requires
  the exact `APPROVE` line, an `approve` review bound to an ancestor of the
  head, `.agents/`-only changes after it, green required checks, and no
  `needs-human`. The gate already re-runs on `edited` (`autonomy-gate.yml`
  `types`), so a body edit is judged at once. Drafts added no protection the
  gate does not already give.
- Goal 4 (reviewability): one PR with three atomic commits, each one revertible.
- Goal 5 and 6: no GraphQL, no permission widening, no new label, and no
  `review.schema.json` change.

### A — `scripts/gh-rest.sh update-pr` (commit 1)

- Usage: `scripts/gh-rest.sh update-pr <pr> --verdict APPROVE|CHANGES|PENDING`.
  No other flags. It edits nothing but the verdict line.
- It reads the body (`GET pulls/<pr>`). The body must contain **exactly one**
  line matching `^Verdict: (APPROVE|CHANGES|PENDING)\r?$`. Zero or several
  matches → exit 3 (refused). The script replaces that line and nothing else,
  then sends `PATCH pulls/<pr>` with the new `body`. If the line already has
  the requested value, it makes no call and returns the same output.
- It refuses (exit 3) when the PR is not `open`, or its base is not `main`.
- It refuses `--verdict APPROVE` (exit 3) unless all of these hold:
  - the head branch matches `<type>/T-xxx-<slug>`;
  - the latest `.agents/tasks/<T-xxx>/review-N.json` read at the PR's
    `head.sha` (contents API, highest `N`) has `"verdict": "approve"`.
  Ancestry and the `.agents/`-only rule are checked **only** by the gate.
  The header comment says so, and cites this record.
- Output: `{"number","verdict","changed":true|false}`. Exit codes follow the
  existing contract (0, 2, 3). Update the usage and output-contract header.
- `open-pr --draft` stays, because step 8 still uses it (below).

### B — the 0033 amendment (commit 2)

Write the amendment exactly as record 0033 "The amendment" says, in
`AUTONOMY.md` "Review evidence" and `.claude/agents/evaluator.md`, with one
change. Condition 2 reads "`absent` is not enough: the branch must be pushed
and its PR opened with `Verdict: PENDING` first", instead of "with a draft PR
first". Everything else in 0033's conditions 1 to 4 stands. In particular, CI
**Build and test** must be `success` on the head (not just pending), only
Docker-environment integration `error`s qualify, there is no quarantine or
skip, and there is no schema change. In `AUTONOMY.md` "What the agent does
without stopping", the allowed verdict lines become `Verdict: APPROVE`,
`Verdict: CHANGES` or `Verdict: PENDING`. Add one sentence: only `APPROVE` can
merge, and the line is changed only with `scripts/gh-rest.sh update-pr`.

### C — `/run-task` step 7 (commit 3)

In `.claude/skills/run-task/SKILL.md` step 7:

- Remove "with `--draft` when the verdict is `CHANGES`". Step-7 PRs are never
  drafts.
- Add the **evidence-pending path** (records 0031, 0033, 0034). When the
  local run fails only on Docker-environment errors, push and open the PR with
  `Verdict: PENDING`. Wait for the head's check runs (`checks <head>`), run the
  evaluator round with the CI evidence, then:
  - on `approve`, commit the bookkeeping (`.agents/` only), push, and run
    `update-pr <pr> --verdict APPROVE`;
  - on `request_changes`, follow the normal loop (max 3 rounds), then
    `update-pr <pr> --verdict CHANGES`.
- On a `review-exhausted` extension that ends in `approve`, run
  `update-pr <pr> --verdict APPROVE`. The PR is not a draft, so nothing else
  is needed.
- Step 8 (stop) keeps its draft PR. The work is handed to the owner, who can
  mark it ready. Say so in one line.

The `Verdict: PENDING` value needs no template change.
`.github/pull_request_template.md` has no verdict line of its own, because
step 7 writes it.

### D — `dockerd` at cloud session start

**Not a task now.** Three sessions in a row (T-042, T-043, T-044) had no
Docker, so this is a pattern. But the environment has failed this way before
(issue #76, `docs/development.md`), and with B merged the CI run is the
standing evidence. Another attempt would spend effort on the VM rather than the
product (goal 6). There is one cheap, non-speculative step, and the caller
does it in the next cloud session that hits this: copy the
`cloud-session-start:` docker line and the last lines of `/tmp/dockerd.log`
into the task's `progress.md` entry. If they show a fixable cause (for
example, `sudo -n` refused or the 30-second wait was too short), open a
`chore` task then, with that evidence in its brief.

## Consequences

The caller:

1. **#121 (T-044)**: no action from this record. The owner-session edit (body
   `Verdict: APPROVE`, marked ready, after checking that `review-2.json`
   approves `63075cc`, that only `.agents/` changed after it, and that CI is
   green) matches what (3) automates. The gate judges it as usual.
2. Branch `chore/pr-verdict-and-ci-evidence` from `main`. This supersedes the
   branch named in record 0033 (`chore/ci-build-evidence-docker-only`, never
   created). Commits:
   1. `chore(scripts): add gh-rest update-pr to set the PR verdict line` (A);
   2. `docs(agents): accept CI build evidence for Docker-only local failures` (B);
   3. `docs(agents): finalize the PR verdict without drafts in run-task` (C).
   Then commit this record (`chore(agents)`), push, and open a normal PR that
   links records 0033 and 0034.
3. Before asking for approval, run these by hand and paste a one-line result
   for each into the PR body:
   - `bash -n scripts/gh-rest.sh`;
   - `update-pr` on the new PR itself with `--verdict PENDING`, which must
     return `changed:false` if the body already says `PENDING`;
   - `--verdict APPROVE` on the same PR, which must exit 3 because it is not
     a task branch.
   Do not run it against a merged PR.
4. Request `approve-pr` on the head. The evaluator verdict alone cannot merge
   it (protected paths). On `approve`, commit the approval record and push,
   then add `staff-approved`.
5. Until that PR merges, any Docker-bound task follows record 0033's procedure
   with one change: open the PR non-draft with `Verdict: PENDING`. If the
   agent cannot edit the body yet, it stops with `needs-human` on the PR after
   the approving review, and it does not use raw `gh api`.
6. No ADR: this is flow policy, recorded here and in `AUTONOMY.md`. The
   product architecture is unchanged.

## Protected paths

- `scripts/gh-rest.sh`
- `AUTONOMY.md`
- `.claude/agents/evaluator.md`
- `.claude/skills/run-task/SKILL.md`
