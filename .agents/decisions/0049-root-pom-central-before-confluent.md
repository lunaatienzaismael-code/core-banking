# 0049 — Root POM: resolve from Maven Central before Confluent (issue #82), with a measured before/after

- Date: 2026-12-15
- Trigger: owner-level decision (process)
- Task: none (issue #82, labelled `human-approved` by the owner; delivery route decided in record 0048)
- Branch: build/central-before-confluent
- Status: Decided by staff engineer

## Question

Record 0048 decided that #82 ships as a non-task PR. This record declares the
branch's protected path and answers whether the issue's requirement "measure
`dependency:go-offline` time before and after" changes the route or the
acceptance.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| A. Plan it as a task because of the measurement | Brief would carry the measurement as an AC | The measurement is evidence for one PR, not scope; a phase for it is the cost record 0048 rejected | Medium |
| **B. Non-task PR; the measurement is acceptance evidence in the PR body; merge on correctness, not only on a speed-up** | The change is justified by resolution correctness even if timing gains are small; the numbers are reported honestly | Timing in a cloud VM behind the agent proxy is noisy | High: one POM block |
| C. Merge only if the measurement shows a speed-up | Literal reading of the issue | Makes a correct supply-chain ordering depend on a noisy number | High |

## How banks and production ledgers do it

Banks resolve build dependencies through one internal repository manager
(Nexus, Artifactory) with **routing rules**: each group is fetched only from
its known upstream, and public groups come from Central first. The reason is
supply-chain integrity (dependency-confusion attacks, where a third-party
repository serves an artifact that shadows a Central one), with speed second.
Maven 3 has no per-repository group filter in the POM (the POM comment says
so), so ordering is the lever available without a repository manager: a POM
`<repository>` with id `central` overrides the super-POM's Central and, being
first, is tried first. The trade-off: every Confluent artifact now costs one
404 against Central before Confluent answers, which is cheap and cached.

## Decision

**Option B.**

Scope (`pom.xml` only):

1. Add `<repository>` with id `central`, URL
   `https://repo.maven.apache.org/maven2`, releases enabled, snapshots
   disabled, as the **first** entry of `<repositories>`; keep the Confluent
   entry after it unchanged. Update the existing comment to say why Central
   is declared first. `<pluginRepositories>` stays as is (plugins come only
   from Central already).
2. No change to dependencies, versions, Dockerfiles or other POMs. If the
   Dockerfiles turn out to need a change, stop and ask again.

The measurement requirement does not change the route; it changes the PR's
evidence:

- Run `./mvnw -B -q dependency:go-offline` from the repository root with an
  empty local repository (`-Dmaven.repo.local=<scratchpad dir>`, a fresh one
  per run), on `origin/main` and on the branch, on the same machine and
  settings, at least 3 runs each; report the median and every run, and the
  Maven `settings.xml` mirror setup in use (a `mirrorOf *` mirror makes the
  POM order irrelevant; say so if that is the case).
- Also show from the build log or `_remote.repositories` that a Central
  artifact resolves from `central` and an `io.confluent` artifact still
  resolves from Confluent.
- Acceptance: `go-offline` succeeds, Confluent artifacts still resolve, and
  CI is green (Build and test, End-to-end tests, Docker image, Stack smoke
  test). A neutral timing does not block the merge; a regression above noise
  or any resolution failure does. Fictitious data is not involved.

## Consequences

- Branch `build/central-before-confluent` from `origin/main`; one commit
  `build: resolve from Maven Central before the Confluent repository`; PR
  `Closes #82`, "Decisions" listing records 0048 and 0049, measurement table
  in the body.
- Approval and bookkeeping as record 0048, "Consequences".
- Independent of the `ci/codeowners-sync-check` PR; either may merge first.

## Protected paths

- `pom.xml`
