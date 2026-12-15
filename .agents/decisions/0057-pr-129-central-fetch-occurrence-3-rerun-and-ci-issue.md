# 0057 — PR #129: Docker image wrapper-fetch failure on f6623ab is Maven Central occurrence 3; one re-run and a CI issue

- Date: 2026-12-15
- Trigger: ci-red
- Task: none (issue #84, records 0048, 0050, 0051, 0054; Central records 0043, 0055, 0056)
- PR: #129
- Status: Decided by staff engineer

## Question

PR #129 (`ci/codeowners-sync-check`, `Closes #84`) was approved by record 0051.
The approval carried over the second rebase onto `main`, after #131 merged
(range-diff 5/5 identical). Its head is `f6623ab9144b826f53c6e1b0055144afff4123d8`.
The merge-base is `origin/main` `0a25431`, so the head is current. On that
head, Autonomy gate, Build and test, End-to-end tests, Mutation testing and
Stack smoke test are `success`. Docker image (job 152461372259, step "Build
ledger-service image", 10:42) failed with
`#22 0.215 wget: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.tar.gz`.
That is the Maven wrapper download in the Dockerfile build stage: 0.2 s into
the step, before any compile, with no HTTP status. The diff touches only
`ci.yml`, `scripts/verify.sh` and records. It changes no POM and no Dockerfile.

(1) Is this occurrence 3, and so the pattern in 0055 Consequences step 5 (as
extended by 0056)? (2) May the caller re-run the failed job once, which
evidence checks must pass first, what comment goes on the PR, and who files
the CI issue with what content?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (A) Occurrence 3: run 0056's evidence checks, then one re-run of the failed jobs of this run under 0043's boundary, and open the non-task CI issue | Same SHA, so approval 0051 and the label stay valid. The head is current, so a green re-run can merge. The pattern goes on file as real work with its own PR and record | Accepts a second status-less fetch failure as transient. That is acceptable only with the evidence checks and a hard stop | Full: a re-run only adds evidence, and nothing merges unless Docker image is green |
| (B) Do not count it, because 0055 step 5 speaks of "the new head" of #131 | Literal reading | The count in 0043, 0055 and 0056 is per signature, across PRs (0043: "a repeat counts toward the trigger for (d)"). Not counting hides a real pattern: three hits in about a week, two of them today | Full, but it loses the signal |
| (C) Fix the CI now inside #129 (Docker layer cache, retries) | Removes the cause | Out of scope for issue #84 and record 0048. It changes a guarded CI path inside an unrelated PR (goal 6). It also needs a new `approve-pr` | Medium |
| (D) Block #129 until the CI issue is fixed | Never re-runs anything | Stalls a correct, approved and current PR on an execution failure that its diff cannot reach. 0043 already allows one re-run for exactly this case | Full, but costly |

## How banks and production ledgers do it

Change management under DORA Art. 9 and the EBA ICT guidelines separates a
**control failure** from an **execution failure**. A control failure is never
re-run away. An execution failure is re-executed once, with a written reason
(records 0035, 0043). Incident and problem management (ITIL, which most
banks' ICT risk frameworks follow) adds a second rule. One incident is
restored and closed. A recurring incident opens a **problem record**: it gets
an owner, a root-cause analysis and a permanent fix, delivered as its own
change. That is what occurrence 3 triggers here. Production build farms
remove an external registry from the critical path with a warm cache or an
internal mirror (Nexus or Artifactory in front of Central). The trade-off is
infrastructure to run and keep current, which is paid for once the incidents
repeat.

## Decision

**(A). Yes, this is occurrence 3 and a pattern. The caller makes exactly one
re-run of the failed jobs of this run, under 0043's boundary, after evidence
checks 1–4 below pass. The caller also opens the non-task CI issue now,
whatever the re-run's outcome. Nothing is waived: Docker image must be
`success` on `f6623ab` before the gate can merge.**

- **Counting.** 0043 (PR #126, 2026-12-09) is occurrence 1. 0055/0056 (PR
  #131, one incident) is occurrence 2. This one is occurrence 3. 0056 already
  put the status-less Central fetch failure under the same signature. The count
  is per signature and not per PR: 0043 says "a repeat counts", and 0055 counts
  #126 and #131 together. Option (B) would contradict the records it relies on.
- **The re-run is legitimate under 0043.** The failure happened before any
  compile or test, against a registry, and the head is unchanged. Unlike 0054
  and 0055, the head is current, so a green re-run merges as it is. A rebase
  would be a padding operation, since there is no new base.
- **Goals 1 and 3:** no ledger code and no guard is touched. The re-run runs the
  same control on the same SHA.
- **Correction to 0056.** 0056 says the wrapper download runs cold "only when a
  POM changes, while `main` has the layer cached". That holds for the e2e job
  (`cache-from: type=gha`), not for the **Docker image** job. That job uses
  plain `docker build` with no layer cache (ci.yml lines 88–93). Stack smoke
  test uses `docker compose ... up --build`, also without a cache. So every CI
  run fetches the wrapper and the full dependency set cold from Central at
  least twice, for each of the three images, whatever the diff. That explains
  why #129 was hit without any POM change. It makes the pattern structural,
  not incidental, which is one more reason to open the issue now rather than
  wait for occurrence 4. 0056's classification of #131 stands. Only that
  sentence about the cause is corrected.

### Evidence checks before the re-run (all must hold, otherwise stop)

1. Get the run id:
   `gh api repos/{owner}/{repo}/actions/jobs/152461372259 --jq .run_id`.
   Read the job log
   (`gh api repos/{owner}/{repo}/actions/jobs/152461372259/logs`). The failing
   step contains no TLS or certificate error (`certificate`, `SSL`, `TLS`,
   `issuer`, `x509`), no proxy error (`proxy`, `407`) and no name-resolution
   error for any host other than `repo.maven.apache.org`.
2. `#22` (the wrapper fetch) is the first error in the log. No earlier step or
   BuildKit stage failed.
3. The same Dockerfile step succeeded on `f6623ab` elsewhere. The best proof
   is **Stack smoke test**, because it builds `ledger-service` from the same
   Dockerfile with no layer cache, so it really fetched the wrapper. In its log,
   the ledger-service build stage shows the wrapper step completed (not
   `CACHED`). Record that job id. Also record the e2e job id where "Build
   ledger-service image" succeeded, and note that it may have been a cache hit.
4. Check that the head is still current:
   `origin/ci/codeowners-sync-check` = `f6623ab9144b826f53c6e1b0055144afff4123d8`, and
   `origin/main` = `0a2543132e411b92a57594b242aae653249f7e77`. If the branch
   moved, stop and ask again. If only `main` moved, do not re-run. A green
   result could not merge, so return `ci-red` naming this record, and the
   rebase follows record 0008 normally (its condition 2 then needs this red
   to be answered first).

If check 1, 2 or 3 fails, do not re-run. Return `ci-red` with the job id and
the offending line, naming this record. It is then a real red.

### Re-run boundary (0043 points 1–4, restated for this run)

- Exactly one
  `gh api -X POST repos/{owner}/{repo}/actions/runs/<run_id>/rerun-failed-jobs`.
  This re-runs the CI workflow's failed jobs only: Docker image, which has no
  dependents. Never the Autonomy gate, never `--debug`, never jobs that passed.
- If the re-run fails with the same Central signature (a pre-compile 429 or a
  status-less `repo.maven.apache.org` fetch): no second re-run, no rebase. #129
  waits for the CI issue's fix to merge, then rebases under record 0008.
  Return `ci-red` naming this record.
- If the re-run fails for any other reason, that is a real red: fix forward on
  a new head, then a new `approve-pr` round.

## Consequences

1. Run evidence checks 1–4. Then post this PR comment on #129
   (`scripts/gh-rest.sh comment`) **before** the re-run:
   `CI red on f6623ab: Docker image, run <run_id>, job 152461372259, step "Build ledger-service image", 10:42: wget: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.tar.gz, 0.2 s, before compile, no HTTP status (mvnw wget is quiet).`
   `First error in the log; no TLS/proxy/DNS error. Same Dockerfile step succeeded on f6623ab in Stack smoke test (job <id>, uncached build) and End-to-end tests (job <id>).`
   `Autonomy gate, Build and test, End-to-end tests, Mutation testing, Stack smoke test: success. Head current with main (0a25431).`
   `Maven Central fetch failure occurrence 3 (records 0043, 0055/0056): one re-run of the failed job under record 0043 (record 0057); CI issue #<n> opened.`
2. **The caller files the issue** (the main agent, through REST:
   `gh api repos/{owner}/{repo}/issues -f title=... -f body=...`), before or
   right after the re-run, whatever its outcome. It is a non-task issue with no
   `human-approved` label. Opening it delivers nothing. Its fix is a separate
   non-task PR under a new record, as in 0048.
   - Title: `CI: Maven Central 429 / fetch failure on cold dependency cache`
   - Body, in English, covering:
     - Occurrences: (1) PR #126, run 48394879602, Build and test, 429 on
       the parent POM (record 0043). (2) PR #131, job 152446503237, Mutation
       testing, 429, and job 152449470574, Docker image, wrapper fetch, one
       incident (records 0055, 0056). (3) PR #129, run `<run_id>`, job
       152461372259, Docker image, wrapper fetch (record 0057).
     - Cause, as found so far: `setup-java` `cache: maven` keys on
       `**/pom.xml` with no `restore-keys` fallback, so a POM change makes
       three parallel jobs resolve everything cold. The Docker image job
       (`docker build`, no cache) and Stack smoke test (`compose --build`, no
       cache) download the wrapper and all dependencies cold on every run,
       for three images each. The e2e job uses a `type=gha` layer cache.
     - Options to evaluate: a `type=gha` layer cache for the Docker image and
       smoke jobs (or reuse of the e2e-built images), a `restore-keys`
       fallback for the Maven cache, Maven resolver and wrapper download
       retries, a single cache-warming job before the parallel jobs, a
       mirror. Constraints: no threshold, test or guard weakened; ci.yml is a
       protected path, so the fix needs its own record.
3. Do one re-run as bounded above. Approval 0051 and the `staff-approved`
   label stay valid, because the SHA is unchanged. Do not push, rebase or
   relabel. If the label is missing once the gate check run completes, re-add
   it (`scripts/gh-rest.sh label 129 staff-approved`), but never over a red
   check.
4. If Docker image turns `success`: the gate's auto-merge proceeds. In the
   next commit that touches `progress.md` (not a padding commit), the PR
   #129 line gets:
   `Docker image wrapper fetch failed on f6623ab (job 152461372259), green on one re-run; Central occurrence 3, CI issue #<n> (record 0057)`.
5. No ADR now: this applies records 0043, 0055 and 0056. The CI fix in the
   new issue gets its own record, and an ADR only if it introduces a mirror or
   any other new infrastructure.
