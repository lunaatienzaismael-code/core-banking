# 0055 — PR #131: Maven Central 429 in "Mutation testing" on e584e4c, rebase onto main instead of a re-run

- Date: 2026-12-15
- Trigger: ci-red
- Task: none (issue #82, records 0048, 0049, 0053)
- Branch: build/central-before-confluent
- PR: #131
- Status: Decided by staff engineer

## Question

PR #131 (`build/central-before-confluent`), head
`e584e4c911de00bb0087ce253637e78ca0d45719`, approved by record 0053, adds a
`central` repository as the first entry of `<repositories>` in the root
`pom.xml`. On that head, "Mutation testing" (job 152446503237) failed at step
"Mutation coverage" before any compile or test:
`Non-resolvable parent POM ... spring-boot-starter-parent:pom:4.1.1 from/to central (https://repo.maven.apache.org/maven2): status code: 429, Too Many Requests`.
Autonomy gate is `success`. Build and test and End-to-end tests were
`in_progress` when this record was written. The PR is also behind
`origin/main`, because PR #130 merged (`87cb8f7`); the merge-base is
`ed05959`. Options: (a) one re-run of the failed job under record 0043, then
rebase; (b) rebase onto `origin/main` as records 0008 and 0054 do, with no
re-run; (c) something else.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Re-run the failed job on `e584e4c`, then rebase | Inside 0043's signature (pre-compile external fetch error) | Wasted cycle. A green re-run on `e584e4c` cannot merge because the branch is behind, and the rebase produces a new head whose CI runs every job again anyway. Two CI cycles for one result | Full |
| (b) Rebase onto `origin/main` once, no re-run, after the in-flight checks on `e584e4c` complete | One CI cycle. That cycle runs on the tree that will land (`main` plus the patch). The rebase is needed for the merge anyway. Same mechanics as 0008 and 0054 | Lifts 0008's condition 2 ("checks not red") for this one rebase. Needs a recurrence stop so it does not become "rebase until green" | Full: the old head stays in the PR timeline, and nothing merges unless every check of the new head is green |
| (c1) Add Maven retry settings, a cache fallback or a mirror to CI inside this PR | Could prevent future 429s | Out of scope for issue #82 and record 0049 (only `pom.xml` is declared). It changes a guarded CI path inside an unrelated PR (goal 6) | Medium: needs its own PR and approval |
| (c2) Revert the PR or block it on the suspicion that Central-first raises the load | Removes the suspected cause | The evidence does not support the suspicion (see Decision). It throws away a measured 2.6x resolution gain (record 0053) on one sample | Full, but it stalls a correct change |

## How banks and production ledgers do it

Regulated change management (DORA Art. 9, the EBA ICT and security risk
guidelines) ties an approval to evidence for the exact build that ships. It
separates a **control failure** (a check ran and said no), which is never
re-run away, from an **execution failure** (the control never ran because a
dependency was unavailable), which is re-executed with a written reason. That
is the distinction in records 0035 and 0043. Merge queues (GitHub merge queue,
Bors, Zuul) test the candidate as it will land: base plus patch. When the base
has moved, re-executing the old candidate is waste, and the new candidate is
what gets tested. Production teams take artifact-repository rate limits off the
critical path with a warm dependency cache or a mirror (Nexus or Artifactory
in front of Central). That is an investment made when the problem repeats, in
its own change.

## Decision

**(b): rebase #131 onto `origin/main` once, under the conditions below. No
re-run on `e584e4c`. Nothing is waived: every check, Mutation testing
included, must be `success` on the new head before the gate can merge.**

- Goals 1 and 3: untouched. No ledger code is involved, and no threshold,
  test or gate changes. The PIT threshold still has to pass on the new head.
- (a) loses on facts. The failure is an execution failure inside 0043's
  signature, so a re-run would be legitimate. But a green result on
  `e584e4c` cannot merge, because the branch is behind. Re-running first and
  then rebasing pays two CI cycles for evidence about a tree that will never
  land.
- (b) is not "rebase until green". The rebase is required for the merge in any
  case. It runs the full CI once, on the tree that lands. As in 0054, this
  record lifts 0008's condition 2 only for this PR and this one rebase.
- Does Central-first raise the load on Central? The evidence says no, at least
  not materially. Before the change, Maven asked Confluent first and then
  Central for every non-Confluent artifact, so Central received the same
  requests. After the change, the only new requests to Central are the
  `io.confluent` lookups that miss there before falling through to Confluent:
  a handful of requests. A more likely cause is the cache.
  `actions/setup-java` with `cache: maven` (ci.yml lines 29, 68 and 130) keys
  on a hash of `**/pom.xml`. This PR changes the root `pom.xml`, so the first
  run on it had a cold cache, and three jobs (build, mutation, e2e) downloaded
  the full dependency set from Central in parallel. That cold start would
  happen with any POM change in any order, and it is consistent with
  rate-limiting. It is an inference; I do not claim it as proven. PR #130
  changed no POM, so the rebased head has the same cache key. If a job on
  `e584e4c` finishes green and saves the cache, the new run can restore it.
  That is one more reason to let the in-flight checks finish first.
- Count: this is the second Maven Central 429 on file (record 0043 was the
  first, on PR #126). 0043 made a repeat count toward its option (d). Two
  occurrences far apart, on different PRs, both on cold-cache runs, are not
  yet enough for new CI infrastructure (goal 6). A third one is (Consequences,
  step 5).

### Force-push authorization (this PR, once)

This record authorizes one force-push of `build/central-before-confluent`.
Record 0008's conditions 1 and 3–6 apply unchanged. Condition 2 is replaced
by: "the checks on `e584e4c` have all completed. The only red ones fail before
any compile or test, with a Maven Central `status code: 429` resolving a
dependency (today: Mutation testing, job 152446503237). The Autonomy gate is
not red." The steps:

1. **Wait** until Build and test and End-to-end tests on `e584e4c` have
   completed (`scripts/gh-rest.sh checks e584e4c911de00bb0087ce253637e78ca0d45719`).
   - Both `success`: proceed.
   - Either one red with the same pre-compile Central 429 signature: proceed,
     and list it in the evidence comment.
   - Either one red for any other reason (compile, test, coverage, Spotless,
     CODEOWNERS sync, timeout after the stack started): stop. Do not rebase.
     Return `ci-red` with the job id and name this record. (Docker image and
     Stack smoke test follow the same rule if they ran.)
2. `git fetch origin`. Check that `origin/build/central-before-confluent` is
   still `e584e4c911de00bb0087ce253637e78ca0d45719` and that `origin/main` is
   still `87cb8f790d8762ac2e8706936bea116b45479a6f`. If the branch moved, stop
   and ask again. If only `main` moved, rebase onto the new `origin/main` and
   state that base in the comment.
3. `git switch build/central-before-confluent` and
   `git reset --hard e584e4c911de00bb0087ce253637e78ca0d45719`, then
   `git rebase origin/main` of exactly `e584e4c` (three commits: `ac0bd3b`,
   `0404a1c`, `e584e4c`). No interactive rebase, squash, reword or edit. On a
   conflict, or when a commit goes empty or is dropped: `git rebase --abort`,
   do not push, and send `force-push` with reason `rebase conflict` and the
   files.
4. Before the push, compute
   `git range-diff ed05959b640cf589d7348cc7cba87b16683dd44a..e584e4c911de00bb0087ce253637e78ca0d45719 origin/main..HEAD`.
5. Push with
   `git push --force-with-lease=build/central-before-confluent:e584e4c911de00bb0087ce253637e78ca0d45719 origin build/central-before-confluent`.
   Never a plain `--force`, never any other ref.

## Consequences

1. **Before the push, record the evidence of the red run.** Get the run id
   with `gh api repos/{owner}/{repo}/actions/jobs/152446503237 --jq .run_id`.
   Then post a PR comment on #131 (`scripts/gh-rest.sh comment`):
   `CI red on e584e4c: Mutation testing, run <run_id>, job 152446503237, step "Mutation coverage", before compile:`
   `Non-resolvable parent POM spring-boot-starter-parent:pom:4.1.1 from/to central: status code: 429, Too Many Requests.`
   `Build and test: <conclusion>; End-to-end tests: <conclusion>.`
   `Not re-run; rebased onto main instead (record 0055). Maven Central 429 occurrence 2 (record 0043 was 1).`
2. **Rebase and push** as authorized above. Then post the record 0008 comment:
   `Rebase: e584e4c -> <new head> onto 87cb8f7; range-diff 3/3 identical`
   (or the `!` lines), followed by the range-diff and a reference to this
   record.
3. **Approval:**
   - Range-diff all `=` across 3 commits: approval 0053 carries over (record
     0008 A3). Wait until the Autonomy gate check run on the new head has
     completed. If the `staff-approved` label was dropped, re-add it with
     `scripts/gh-rest.sh label 131 staff-approved`. Never add the label over a
     red check. The PR body edits that 0053 asked for (record 0048 under
     "Decisions", one `_remote.repositories` line per repository) still apply
     if they are not done yet.
   - Any `!` line or a different commit set: no carry-over. Ask `approve-pr`
     for the new head, with the range-diff and this record in `context`.
4. **If every check on the new head is `success`:** the PR proceeds to the
   gate's auto-merge. Bookkeeping per record 0048 adds this to the PR #131
   `progress.md` line, in the next commit that touches it (not a padding
   commit): `Central 429 on e584e4c (job 152446503237), green after rebase on <new head>; occurrence 2 (record 0055)`.
5. **If a job on the new head fails again** with a pre-compile Maven Central
   429, that is occurrence 3 and a pattern:
   - Exactly one re-run of the failed jobs of that run, under 0043's boundary
     (points 1–3). Now the head is current, so a green re-run can merge.
   - Open a non-task GitHub issue (as in record 0048): "CI: Maven Central 429
     on cold dependency cache". List the three run and job ids. Options to
     evaluate: `restore-keys` fallback for the Maven cache, Maven resolver
     retry settings, a single job that warms the cache before the parallel
     jobs, or a mirror. That is 0043's option (d), done as its own PR with
     its own record.
   - If the re-run hits 429 again: no further re-run or rebase. #131 waits for
     that issue's fix. Return `ci-red` naming this record.
6. Any other red check on the new head (compile, test, PIT threshold,
   coverage, Spotless, guard, smoke, e2e) is a real red. Fix forward on the
   branch, then a new `approve-pr` round. Never lower a threshold or
   quarantine a test.
7. No ADR: this applies ADR 0005 and records 0008, 0043 and 0054, and changes
   none of them.
