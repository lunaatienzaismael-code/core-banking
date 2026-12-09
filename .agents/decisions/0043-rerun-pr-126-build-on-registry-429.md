# 0043 — PR #126: one re-run of "Build and test" after a Maven Central 429

- Date: 2026-12-09
- Trigger: ci-red
- Task: none
- PR: #126
- Status: Decided by staff engineer

## Question

PR #126 (`fix/gate-checks-latest-run`), head
`9164b2b955bab6f1fd4a5d0450564e4800bc48fe`, is staff-approved (record 0042) and
its Autonomy gate is green. "Build and test" in CI run 48394879602 failed
before any module compiled: the failed-job log shows
`[FATAL] Non-resolvable parent POM ... spring-boot-starter-parent:pom:4.1.1 ...
from/to central (https://repo.maven.apache.org/maven2): status code: 429,
reason phrase: Too Many Requests`. "Docker image" and "Stack smoke test" were
skipped because they depend on it. "End-to-end tests" and "Mutation testing"
on the same head resolved the same parent and passed. The diff
(`git diff origin/main...9164b2b`) touches only `scripts/gh-rest.sh` and
`.agents/decisions/0040`–`0042`; no Maven input changed.

Records 0031, 0032 and 0033 say "no re-run to get a green". May the agent
re-run the failed jobs of run 48394879602 once, or must it do something else?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) `gh run rerun 48394879602 --failed`, once | Same SHA, so the approval in 0042 and the `staff-approved` label stay valid. Re-runs "Build and test" and its skipped dependents ("Docker image", "Stack smoke test"), so the full required set gets real evidence on the approved head. One CI cycle | Uses a re-run, which earlier records ruled out. It needs a clear boundary so it does not become "re-run until green" | Full: a re-run only adds evidence; nothing merges unless the check turns green |
| (b) Empty commit to start a fresh run | No re-run at all | Padding commit (CLAUDE.md: "no padding commits") in a rebase-merged history that stays on `main`. New head drops the label and needs a new `approve-pr` round for zero content change | Low: the commit lands on `main` for good |
| (c) Wait and do nothing, or block the PR | No policy question | The PR is correct and approved. Blocking it for a registry outage is not a result about the code | Full, but stalls a fix the gate itself needs |
| (d) Add a Maven mirror or retry config to CI now | Would stop future 429s | New infrastructure on one occurrence (goal 6), and it changes a guarded CI path inside an unrelated PR | Medium: needs its own PR and approval |

## How banks and production ledgers do it

Regulated change management (DORA Art. 9, the EBA ICT and security risk
guidelines) ties approval to evidence for the exact build. It separates a
**control failure** (a test or check that ran and said no) from an
**execution failure** (the control never ran because a dependency was
unavailable). A control failure is never re-run away. It is investigated and
fixed forward. An execution failure is re-executed, and the record says why.
Record 0035 already states this: an infrastructure failure "is re-run, and the
approval names the build that passed". Production teams also pin or mirror
artifact repositories (Nexus or Artifactory in front of Central) to remove the
external dependency. That is a later investment, made when the problem repeats.

## Decision

**(a): one re-run of the failed jobs of run 48394879602.**

- Goals 1 and 3 are untouched. No ledger code and no Maven input is in the diff.
  "Build and test" will still have to pass `./mvnw -B verify` on this exact SHA
  before the gate can merge. Nothing is waived.
- Consistency with 0031, 0032 and 0033: their "no re-run to get a green" is
  about a control that ran and failed (test failures, a red build). Here the
  control never ran. Maven aborted while resolving the parent POM, and no test
  executed. The same head resolved that same POM in two other jobs, which
  confirms that the failure was a transient fault on the registry side.
  Re-executing a control that never ran is not overriding a red result. 0035
  already accepted this for a Maven Central fetch failure, and this record
  stays consistent with it. 0035 used a new head only because a record commit
  was being pushed anyway.
- (b) is worse on goal 4: an empty commit lands on `main` for good, and it costs
  a second approval for no change. (d) is speculative scope on one
  occurrence in this PR.

Boundary, so this does not become a precedent for retrying until green:

1. Only `gh run rerun 48394879602 --failed`: the CI workflow, not the Autonomy
   gate. Do not use `--debug`, and do not re-run jobs that passed.
2. **Once.** The condition is that the failure happened before any compile or
   test step and the log names an external fetch error (HTTP 429/5xx,
   connection reset or timeout to a registry).
3. If the re-run fails for **any** other reason (compile, test, coverage,
   Spotless, smoke test), it is a real red. Do not re-run again. Fix forward
   on a new head, which needs a new `approve-pr` round.
4. If the re-run hits the same registry error again, do not re-run a second
   time. Return `ci-red` and name this record. Two consecutive 429s are then
   the trigger to consider option (d).

## Consequences

- Run `gh run rerun 48394879602 --failed` once. Do not push and do not relabel.
- Approval 0042 stays valid for head `9164b2b`. The gate auto-merges only when
  "Build and test", "Docker image" and "Stack smoke test" are green on that SHA.
- Note this record's path in `.agents/progress.md`, next to the PR #126 entry.
- Under this boundary, a later registry-only failure that happens before compile
  may be handled the same way. Cite this record each time. A repeat counts
  toward the trigger for (d).
