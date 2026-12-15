# 0056 — PR #131: the "Docker image" wrapper-fetch failure on e584e4c fits record 0055

- Date: 2026-12-15
- Trigger: ci-red
- Task: none (issue #82, records 0048, 0049, 0053, 0055)
- Branch: build/central-before-confluent
- PR: #131
- Status: Decided by staff engineer

## Question

Record 0055 authorizes one rebase of #131 when the only red checks on
`e584e4c911de00bb0087ce253637e78ca0d45719` fail before any compile, with a
Maven Central `status code: 429`. All checks have now completed. Autonomy
gate, Build and test, End-to-end tests and Stack smoke test are `success`.
Mutation testing failed with a Central 429 (10:19). Docker image (job
152449470574, step "Build ledger-service image", 10:23) failed with
`#22 0.199 wget: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.tar.gz`.
That is the Maven wrapper download in the Dockerfile build stage, 0.2 s in,
before any compile. The log shows no HTTP status. Does this failure fit 0055's
condition, or is it "any other reason", so the caller must stop?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (A) It fits: treat it as an external fetch failure, with extra evidence checks, and proceed with 0055 | Matches the evidence: same host, same window, pre-compile, and the same Dockerfile step passed on the same head in another job. One CI cycle on the tree that lands | Accepts a failure whose status code is not visible. Needs explicit stop conditions so that a TLS or proxy regression cannot pass as "rate limiting" | Full: the new head reruns Docker image, and nothing merges unless it is green |
| (B) It does not fit: stop, return `ci-red`, investigate | Strictest reading of 0055's text ("429") | Blocks a correct PR on a failure that the diff cannot reach. Investigation without logs has nothing to examine | Full, but it stalls the PR |
| (C) Re-run Docker image on `e584e4c` first to get a status code | More data | Same waste as 0055 option (a): a green result on a behind head cannot merge | Full |

## How banks and production ledgers do it

Change management again separates a control failure from an execution failure
(record 0043, DORA Art. 9). An execution failure is classified by evidence and
not by matching exact text. The usual evidence is that the failing step never
reached the code under test, that the same step on the same build succeeded
elsewhere, and that the failure lines up in time with a known outage of the
dependency. What is never classified as transient is a failure that the change
could have caused. Here that means a trust-store or proxy error from the
build-stage plumbing.

## Decision

**Yes: (A). The Docker image failure fits 0055's condition, provided the
evidence checks below pass. 0055's replaced condition 2 is extended
accordingly. Everything else in 0055 is unchanged.**

Reasons, against the goal:

- **The diff cannot reach the failing step.** The wrapper download reads
  `.mvn/wrapper/maven-wrapper.properties` and not `pom.xml`. #131 changes only
  `pom.xml` and two records. The Dockerfile does `COPY pom.xml` before that
  `RUN`, though, so the PR invalidates the layer cache. The wrapper download
  therefore ran cold against Central, which it does not do on `main`, where
  the layer is cached. That is the same cold-cache mechanism that 0055
  identifies for the Maven cache. It explains why Central was hit, not why
  the result was red.
- **The same step passed on the same head.** End-to-end tests is `success` on
  `e584e4c`, and that job builds the same three images from the same
  Dockerfiles on the same tree (ci.yml, "Build ledger-service image" in the
  `e2e` job). So the tree and the Dockerfile can fetch the wrapper. The
  failure is about the environment and not the code.
- **The proxy plumbing from #130 is not involved.** `scripts/docker-proxy.sh`
  does nothing unless `/run/secrets/proxy_ca` is non-empty, and CI passes no
  such secret. Docker image was green on #130 and on #129's rebased head with
  that script in place.
- **Timing.** The fetch failed 4 minutes after a confirmed Central 429 on the
  same head, against the same host. `mvnw` runs `wget` quietly, which hides
  the status. Not seeing a 429 is expected here; it is not evidence of
  another cause.
- Goals 1 and 3 are untouched, and nothing is waived. Docker image, Mutation
  testing and every other check must be `success` on the new head.

**Classification:** the 429 and the fetch failure on `e584e4c` are one
incident, Maven Central occurrence 2. They are not counted as two.

### Evidence checks before the rebase (all must hold, otherwise stop)

1. In the log of job 152449470574, the failing step shows no TLS or
   certificate error (`certificate`, `SSL`, `TLS`, `issuer`, `x509`), no
   proxy error (`proxy`, `407`) and no name-resolution error for a host other
   than `repo.maven.apache.org`. Any of these is a real red, so stop and return
   `ci-red` naming this record.
2. The log of the End-to-end tests job on `e584e4c` shows the step "Build
   ledger-service image" completed successfully. Record that job id.
3. No step in job 152449470574 before `#22` failed. The failure is the first
   error in the log.

### Extension of 0055

- 0055's replaced condition 2 now reads: "the checks on `e584e4c` have all
  completed. The only red ones fail before any compile or test, either with a
  Maven Central `status code: 429` or with a status-less fetch failure from
  `repo.maven.apache.org` whose step succeeded in another job on the same head
  (evidence checks 1–3 above). The Autonomy gate is not red."
- 0055 Consequences step 5 (recurrence on the new head) now covers either
  signature. A pre-compile 429 **or** a status-less Central fetch failure on
  the new head is occurrence 3. It gets 0043's single re-run, and the CI
  issue goes on file. That issue should also cover the Docker build stage,
  where the wrapper and dependency layers miss the cache whenever a POM
  changes.
- The force-push authorization, the lease pin
  (`--force-with-lease=build/central-before-confluent:e584e4c911de00bb0087ce253637e78ca0d45719`),
  the range-diff and the approval carry-over rules of 0055 are unchanged.

## Consequences

1. Run evidence checks 1–3. If any one fails, do not rebase. Return `ci-red`
   with the job id and the line, naming this record.
2. If they all pass, the evidence comment of 0055 step 1 gets these extra
   lines (before the push):
   `Docker image: job 152449470574, step "Build ledger-service image", 10:23: wget: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.tar.gz, 0.2 s, before compile, no HTTP status (mvnw wget is quiet).`
   `Same step succeeded on e584e4c in End-to-end tests (job <e2e job id>). No TLS/proxy error in the log; docker-proxy.sh is a no-op in CI (no proxy_ca secret).`
   `Classified as the same Central incident as the Mutation 429 (record 0056); occurrence 2.`
   Set `Build and test`, `End-to-end tests` and `Stack smoke test` to
   `success`.
3. Then follow 0055 steps 2–5 of the force-push authorization and its
   Consequences 2–7 exactly. In the `progress.md` line of 0055 step 4, cite
   both records: `(records 0055, 0056)`.
4. No ADR: this classifies one failure under records 0043 and 0055.
