# T-042 — One-command start of the full stack

- Use case: none (enabling work, record 0029) · Phase: 10 · Type: build
- Issue: #TBD · Branch: `build/T-042-start-full-stack`
- Depends on: none

## Goal

Bring up ledger-, payment- and risk-service plus their databases, Kafka and Schema Registry with one documented command, proven by a CI smoke job.

## Acceptance criteria

- **B1** — `infra/docker-compose.yml` has an `app` profile that adds the three services, built from their existing Dockerfiles and wired to the existing databases, Kafka, Schema Registry (and Redis for risk-service).
- **B2** — One command (`docker compose -f infra/docker-compose.yml --profile app up -d --build --wait`, or a thin script that runs it) starts everything; the same command is the one the README will quote.
- **B3** — A CI job runs exactly that command and checks `/actuator/health` of each service returns UP, then tears the stack down.
- **B4** — No change to service code or config defaults beyond what the containers need.

## Scope

- In: compose file, `scripts/` (optional wrapper), `.github/workflows/` (new smoke job)
- Out: Service code, README rewrite (T-045), existing CI jobs and thresholds

## Protected paths

- `.github/workflows/**`

## Design notes

Record: [0029](../../decisions/0029-plan-phase-10-showcase.md). Existing jobs and their thresholds stay unchanged. The cloud session has no Docker, so CI is the proof.

## Definition of done

- [ ] Every criterion above has evidence (test, CI job or reviewed doc)
- [ ] `test-runner` reports `pass`; ArchUnit and Spotless green
- [ ] `evaluator` verdict `approve` (latest `review-N.json`)
- [ ] Docs updated if behaviour or a decision changed
