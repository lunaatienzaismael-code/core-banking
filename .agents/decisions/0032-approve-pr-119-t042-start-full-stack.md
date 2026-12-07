# 0032 — Approve PR #119: T-042 one-command start of the full stack

- Date: 2026-12-07
- Trigger: approve-pr
- Task: T-042
- Branch: build/T-042-start-full-stack
- PR: #119
- Approved head: 8563c907f2466ebc1ca4fc1ce33da7af2a2db93a
- Status: Approved by staff engineer

## Question

PR #119 adds an `app` compose profile and a "Stack smoke test" CI job. It edits
the protected path `.github/workflows/ci.yml`, which the brief declares. The
evaluator approved it in round 2 (`review-2.json`, reviewed head `cc31a02`). That
round used the CI check runs as evidence, as record 0031 allows. Can the PR merge
on head `8563c90`?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve on `8563c90` | The diff matches B1–B4. Every build job is green on the reviewed SHA. The head differs from it only in `.agents/` | Head checks are still pending, so the gate's required check decides the merge | Full: revert the two `build(infra)` commits |
| Reject / ask for another round | None found: no blocker, major or minor | Would ignore an evaluator approve given on evidence that exists | n/a |

## How banks and production ledgers do it

Under change control (DORA ICT change management, four-eyes), a pipeline change
gets approved when two things hold. First, the change is additive and does not
relax existing controls. Second, the evidence is tied to the artefact that ships.
In this PR, existing jobs and thresholds are untouched, and the new job adds a
control: it checks that the documented deployment command really starts the
stack. The approval names the exact SHA. Any later non-bookkeeping change needs a
new review.

## Decision

**Approve** head `8563c907f2466ebc1ca4fc1ce33da7af2a2db93a`.

- Goal 1: no Java, no changesets, no config defaults changed, so ledger
  invariants are unaffected. Services get their settings only through env
  overrides of the existing `application.yml` placeholders (B4).
- Guards: the `ci.yml` change only adds the `stack-smoke` job (`needs: build`).
  It does not change existing jobs, thresholds, tests, the gate or the path
  guard. Nothing is weakened.
- Brief: B1 adds the `app` profile on the three services. They are built from
  their existing Dockerfiles and wired to their DBs, `kafka:19092`,
  Schema Registry, and Redis for risk-service. B2 and B3: the compose header
  documents the one command, and CI runs exactly that command. CI then asserts
  `"status":"UP"` on 8080/8081/8082, dumps logs on failure and runs `down -v`
  under `always()`. The `--wait-timeout 600` matches between the doc and CI (the
  round-1 nit was fixed in `61d28fe`).
- Evidence (record 0031): on `cc31a02`, Build and test, Stack smoke test,
  End-to-end tests, Docker image and Mutation testing are all `success`. Autonomy
  gate was red there only because the PR was a draft with `Verdict: CHANGES`.
  `git diff cc31a02 8563c90` touches only `.agents/STATE.md`,
  `.agents/progress.md` and `review-2.json`. On the head, the checks are
  `in_progress` and none is red. One "Autonomy gate" run is `cancelled`: a
  superseded run, not a failure.
- The 0031 exception stays narrow. It is not a standing rule.

## Consequences

The caller:

1. Adds the `staff-approved` label to PR #119 and lists this record under
   "Decisions" in the PR body.
2. Lets the gate auto-merge (rebase) once "Build and test" and the other checks
   on `8563c90` are green. If any check on the head turns red, this approval
   lapses. Handle it as `ci-red` and do not re-run to get a green.
3. Any new commit outside `.agents/` after `8563c90` voids this approval and
   needs a new evaluator round and a new `approve-pr`.
4. After the merge: T-042 becomes `done` in the next reconciliation, and #115
   closes through `Closes #115`.

## Protected paths

- `.github/workflows/**`
