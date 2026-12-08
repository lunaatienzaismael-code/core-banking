# 0035 — Reject PR #122 at head c51e7f4: End-to-end tests red (infrastructure)

- Date: 2026-12-08
- Trigger: approve-pr
- Task: none
- Branch: chore/pr-verdict-and-ci-evidence
- PR: #122
- Status: Rejected

## Question

Can PR #122 (record 0034 and the 0033 amendment: `gh-rest.sh update-pr`,
`AUTONOMY.md` and `evaluator.md` "Review evidence", `/run-task` step 7 and
step 0.2) be approved at head `c51e7f40aa3795927b98051d501b6f88cb515c6a`?
Two additions beyond the literal record need a judgment, and the caller asks
whether anything follows from T-044's review-2 evidence.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve `c51e7f4` now | Content is correct; the red is infrastructure | Breaks the rule "never approve a red head" and sets the precedent this very PR tightens (evidence bound to a commit) | Merge reverts by PR only |
| Reject `c51e7f4`, approve a new head once its checks are not red | Keeps the rule exact; costs one CI run | One more approval round | Fully reversible |
| Ask for content changes | None needed | Churn without a finding | n/a |

## How banks and production ledgers do it

Change management in regulated institutions (the change-approval controls that
DORA Art. 9 and the EBA ICT guidelines expect) approves a change against the
evidence attached to that exact build. A failed pipeline stage is not waived
because it "looks like infrastructure"; it is re-run, and the approval names
the build that passed. The trade-off is one more cycle for an audit trail with
no exceptions in it.

## Decision

**Reject this head; the content is approvable.**

Checks of `c51e7f4` (`scripts/gh-rest.sh checks`): **End-to-end tests is
`failure`** (job 147620998678). "Build and test" and "Mutation testing" are in
progress. The Autonomy gate runs are red or cancelled only because no
approval is recorded yet. The e2e failure is infrastructure: the
`ledger-service` image build failed because `wget` could not fetch
`apache-maven-3.9.11-bin.tar.gz` from Maven Central during
`dependency:go-offline`. No test ran. A diff that touches only docs and one
shell script cannot cause this. Still, the policy says never approve a red
head, and this PR is the one that makes review evidence stricter. Approving
it on a red check would undercut the rule it adds (goal 3, goal 4).

The content review found nothing to fix:

- **`update-pr` (2124379)** matches 0034 A. It accepts only `--verdict
  APPROVE|CHANGES|PENDING`. It requires exactly one
  `^Verdict: (APPROVE|CHANGES|PENDING)\r?$` line and keeps the `\r`. It refuses
  a PR that is not open or whose base is not `main`. It makes no PATCH when
  nothing changes. It refuses APPROVE unless the branch is `<type>/T-xxx-` and
  the highest `review-N.json` at `head.sha` says `approve`. Exit codes 0, 2 and
  3 and the header contract are updated. The gate (`scripts/autonomy-gate.sh`)
  still requires the exact `Verdict: APPROVE` line and an `approve` review, so
  `PENDING` cannot merge. No guard is weakened.
- **The 0033 amendment (e094551)** matches 0033 with 0034's change ("opened
  with `Verdict: PENDING` first"). Build and test must be `success`; only
  Docker-environment integration `error`s qualify; there is no quarantine and
  no schema change.
- **Addition (1): CI evidence in `summary`.** This is not beyond the record.
  It is 0033 condition 4, which 0034 B kept: `test_run` has
  `additionalProperties: false`, and the schema stays unchanged. Accepted.
- **Addition (2): Recovery case in step 0.2** for a task PR with
  `Verdict: PENDING` whose checks on H have all completed. Accepted. Without
  it, a session that dies after opening the PR leaves the PR in "Otherwise →
  waiting" forever (a liveness gap, not a safety one). The case only resumes
  the evaluator round and `update-pr`. It grants no merge and defers a red
  check to the red case. It is in scope because the PENDING state is new in
  this PR.
- **Record 0034 (c51e7f4)** is committed verbatim.

**T-044 (for awareness).** `review-2.json` approved head `63075cc` with
`test_run.commit` `d02728d`. `d02728d..63075cc` also touches `docs/agents.md`,
so that local run is not bound to the reviewed SHA. It did not meet the old
rule ("commit equal to head") either, and under the amended rule it does not
qualify: condition 1 needs `test-summary.json` for the reviewed SHA. Nothing
needs undoing. The change was docs-only, CI Build and test and End-to-end
tests were `success` on `63075cc`, and the PR is merged. Reverting would add
no safety (goal 5). What follows: the amended `evaluator.md` now names the
conditions explicitly, so the evaluator must `request_changes` in that case.
The caller notes the T-044 miss in `progress.md` with this record's path. If
the evaluator flags the same kind of miss again, the growth rule applies (an
evaluator check or a `review-defects.sh` type). One occurrence does not
justify new infrastructure (goal 6).

## Consequences

- Commit this record on `chore/pr-verdict-and-ci-evidence` (`.agents/` only)
  and push. The new head starts a fresh CI run, so no empty commit and no
  forced re-run are needed.
- When the new head's checks are green or pending, and End-to-end tests is not
  `failure`, ask again with `trigger: approve-pr`, PR #122 and the new head.
  Name this record. The content verdict above carries over if
  `git diff c51e7f4 <new head>` touches only `.agents/`.
- If End-to-end tests fails again on the same Maven Central fetch, that is a
  CI-infrastructure problem (a Docker build with no retry or cache for the
  Maven distribution). Raise it as `ci-red` with the log line. Do not waive it.
- Append the T-044 note to `.agents/progress.md`.
