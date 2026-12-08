# LedgerFlow

Event-driven, SEPA-style payments platform built around a **double-entry
ledger**. A backend portfolio project: reasoned decisions, correct distributed
consistency, serious tests and a readable Git history.

## The problem

Moving money between accounts must never create or lose a cent, must survive
retries and crashes, and must be explainable afterwards. LedgerFlow does this
with a double-entry ledger, an idempotent payment API and a saga of Kafka
events between services, with end-of-day controls that report any drift.

Ledger invariants (details in [architecture](docs/architecture.md#3-ledger-invariants)):

- Money is `long` minor units plus an ISO-4217 code, never `double`/`float`.
- Postings are signed and every transaction sums to zero per currency.
- Postings are the source of truth; balances are counters that always equal their sums.
- Reconciliation only reports; it never repairs.

> Status: **all planned phases built**; see the [roadmap](docs/roadmap.md).
> All example data (IBANs, names, amounts) is fictitious.

## Architecture

Diagrams (containers and the payment sequence) are in
[`docs/architecture.md`](docs/architecture.md). The use cases and acceptance
criteria are in the [specification](docs/spec.md).

## How it was built with agents

An AI agent develops it through an audited flow: tasks, an independent
evaluator, a staff-engineer record for judgment calls and a merge gate. See
[`docs/agents.md`](docs/agents.md), including its honest limits.

## Key decisions

| Decision | ADR |
|---|---|
| Stack and versions | [0001](docs/adr/0001-stack-and-versions.md) |
| Hexagonal architecture, enforced by ArchUnit | [0002](docs/adr/0002-hexagonal-architecture.md) |
| Testing strategy | [0003](docs/adr/0003-testing-strategy.md) |
| Persistence and money | [0004](docs/adr/0004-persistence-and-money.md) |
| Git flow and rebase merge | [0005](docs/adr/0005-git-flow-and-merge-strategy.md) |
| API and error model (Problem Details) | [0006](docs/adr/0006-api-and-error-model.md) |
| Deployment | [0007](docs/adr/0007-deployment.md) |
| OpenAPI-first tooling | [0008](docs/adr/0008-openapi-tooling.md) |
| Materialised balance | [0009](docs/adr/0009-materialised-balance.md) |
| Idempotent payment initiation | [0010](docs/adr/0010-idempotent-payment-initiation.md) |
| Payment state machine | [0011](docs/adr/0011-payment-state-machine.md) |
| Saga and fund reservation | [0012](docs/adr/0012-payment-saga-and-fund-reservation.md) |
| Outbox, inbox and contracts | [0013](docs/adr/0013-messaging-outbox-inbox-contracts.md) |
| Risk assessment | [0014](docs/adr/0014-risk-assessment.md) |
| End-of-day reconciliation | [0015](docs/adr/0015-end-of-day-reconciliation.md) |

## Stack

Java 21 · Spring Boot 4 · Maven multi-module · PostgreSQL + Liquibase ·
hexagonal architecture enforced by ArchUnit · Testcontainers · Docker.

## Start it (one command)

Requirements: Docker. The same command runs in CI as the stack smoke test.

```bash
docker compose -f infra/docker-compose.yml --profile app up -d --build --wait --wait-timeout 600
```

Health: `http://localhost:8080/actuator/health` (ledger), `:8081` (payment), `:8082` (risk).

## Build, test and develop

Requirements: JDK 21 and a running Docker daemon.

```bash
./mvnw -B verify                                  # format check, unit + ArchUnit, Testcontainers ITs, coverage
docker compose -f infra/docker-compose.yml up -d  # PostgreSQL per service, Kafka, Schema Registry
./mvnw -pl ledger-service spring-boot:run         # http://localhost:8080/actuator/health
./mvnw -pl payment-service spring-boot:run        # http://localhost:8081/actuator/health
./mvnw -pl risk-service spring-boot:run           # http://localhost:8082/actuator/health
```

HTTP contracts (OpenAPI-first, [ADR 0008](docs/adr/0008-openapi-tooling.md)): `ledger-service/src/main/openapi/ledger-api.yaml`, `payment-service/src/main/openapi/payment-api.yaml`;
Spring interfaces and DTOs are generated from it at build time.
Local Kafka: `localhost:9092`; Schema Registry: `http://localhost:8085`.
Compact test report (JSON): `scripts/test-summary.sh`.
End-to-end saga tests (both services as Docker images, [UC4](docs/spec.md)): `scripts/e2e.sh` (builds the images, then `./mvnw -B verify -Pe2e -pl e2e-tests -am`); slower, so its own CI job.
Mutation testing (PIT, PR gate, [ADR 0003](docs/adr/0003-testing-strategy.md)): `./mvnw -B verify -Pmutation -DskipITs -Djacoco.skip=true`; report in `<module>/target/pit-reports/`.

## Layout

| Path | Purpose |
|------|---------|
| `architecture-rules/` | Reusable ArchUnit rules for the hexagonal layout (ADR 0002) |
| `messaging-contracts/` | Avro schemas of the Kafka messages, BACKWARD compatibility check, Kafka test fixture (ADR 0013) |
| `messaging-support/` | Transactional outbox writer and relay shared by the services (ADR 0013) |
| `ledger-service/` | Double-entry ledger service |
| `payment-service/` | Payment initiation and lifecycle (UC3; ADRs 0010, 0011) |
| `risk-service/` | Risk assessment (ADR 0014) |
| `e2e-tests/` | End-to-end tests of both services together, as Docker images (profile `e2e`) |
| `infra/` | Local dependencies (`docker compose`) |
| `CLAUDE.md`, `.claude/`, `.agents/` | Agent workflow: guide, subagents, skills and file-based task state |
| `docs/` | [Specification](docs/spec.md), [roadmap](docs/roadmap.md), [ADRs](docs/adr/README.md) |
