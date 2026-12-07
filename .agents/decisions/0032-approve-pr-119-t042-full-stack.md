# 0032 — Approve PR #119: T-042 one-command full stack and smoke job

- Date: 2026-12-07
- Trigger: approve-pr
- Task: T-042
- Branch: build/T-042-start-full-stack
- PR: #119
- Approved head: 8563c907f2466ebc1ca4fc1ce33da7af2a2db93a
- Status: Approved by staff engineer

## Question

PR #119 adds an `app` compose profile and a "Stack smoke test" CI job. It
touches the protected path `.github/workflows/**`, which the brief declares, so
the evaluator verdict alone cannot merge it. Should the staff engineer approve
head `8563c90`?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve `8563c90`, with the label applied only once the required checks of that head are green | The diff matches B1–B4. Round 2 `approve` covers every non-`.agents/` line. CI on `cc31a02` proved the deliverable, and that commit has the same code tree | The checks on `8563c90` are still running when this record is written | Full: a revert PR removes the job and the profile |
| Reject until the checks of `8563c90` finish | Evidence is complete before sign-off | Costs another round trip. The only delta since the green head is `.agents/` bookkeeping, and the gate already makes green checks a merge condition | Full |
| Reject on the merits | None: no finding | Blocks a task that has no defect | Full |

## How banks and production ledgers do it

Under change control (DORA ICT change management, four-eyes), a pipeline
change is signed off against evidence tied to the exact artefact. The approval
names the artefact. Release is then conditional on the pipeline's own gates
passing on that same artefact. Sign-off and the automated gate are separate
controls, and neither replaces the other. Here the approval names
`8563c90`. The Autonomy gate still requires the required checks of that SHA to
be green, and it drops `staff-approved` on any new push.

## Decision

**Approve head `8563c907f2466ebc1ca4fc1ce33da7af2a2db93a`.**

Findings from reading the whole diff (`origin/main...8563c90`):

- **Goal 1 (money):** no Java, changesets or config defaults change. Ledger
  invariants are untouched.
- **Brief match:**
  - B1: the three services sit under `profiles: ["app"]` and build from their
    existing Dockerfiles with context `..`. Each one has `depends_on:
    service_healthy` on its own database, Kafka and Schema Registry, and on
    Redis for risk-service.
  - B4: the environment overrides use only variables that already exist in
    each `application.yml` (`*_DB_URL`, `*_KAFKA_BOOTSTRAP_SERVERS`,
    `*_SCHEMA_REGISTRY_URL`, `RISK_REDIS_HOST`). Ports 8080/8081/8082 match
    the services' defaults.
  - B2: the documented command and the CI command are identical, including
    `--wait-timeout 600`, which was the round-1 nit, fixed in `61d28fe`.
  - B3: the job probes `/actuator/health` on each port for `"status":"UP"`.
    It dumps logs on failure and runs `down -v` under `if: always()`.
- **Guards:** existing jobs, thresholds, the gate and the path guard are
  unchanged. The new job only adds a check. It uses the same
  `actions/checkout@v7` pin as the other jobs, and has `needs: build`.
- **Evidence:** `review-2.json` gives `approve` on `cc31a02`, with CI check
  runs as the evidence per record 0031. On `cc31a02`, "Build and test",
  "Stack smoke test", "End-to-end tests", "Docker image" and "Mutation testing"
  are all `success`. `8563c90` changes only `.agents/` files (review-2.json,
  STATE.md, progress.md), so round 2 covers the code tree it ships. Record 0031,
  consequence 5, holds.
- **Checks of `8563c90`:** when this record was read, "Build and test",
  "End-to-end tests" and "Mutation testing" were `in_progress`, so none was red.
  "Autonomy gate" was `failure` only because `staff-approved` was missing,
  which is expected. "Stack smoke test" and "Docker image" were not yet listed.

## Consequences

The caller:

1. Commits this record in a `chore(agents)` commit only if that is part of the
   normal flow for approval records. A new push drops the label and moves the
   head, and the approval binds to `8563c90` only. If the record must ship in
   the PR, ask for a fresh `approve-pr` on the new head. Otherwise, commit it
   on `main` in the next bookkeeping commit.
2. Waits for every check of `8563c90` to finish. If "Build and test",
   "End-to-end tests", "Stack smoke test", "Docker image" and
   "Mutation testing" are green, adds `staff-approved` and lists record 0031
   and this record under "Decisions" in the PR body. Then lets the gate
   rebase-merge it.
3. If any check other than the label-bound "Autonomy gate" goes red, does not
   label. That is a real CI failure, handled under the normal rules (`ci-red`).
   Do not re-run it to get a green.

## Protected paths

- `.github/workflows/**`
