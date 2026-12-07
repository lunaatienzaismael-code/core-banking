# T-043 — Architecture and payment sequence diagrams

- Use case: none (enabling work, record 0029) · Phase: 10 · Type: docs
- Issue: #116 · Branch: `docs/T-043-architecture-diagrams`
- Depends on: none

## Goal

Mermaid diagrams of the system architecture and of the payment saga, in `docs/architecture.md`, each arrow traceable to an ADR or the code.

## Acceptance criteria

- **B1** — `docs/architecture.md` has a context/container diagram (services, databases, Kafka, Schema Registry, Redis) in Mermaid.
- **B2** — A payment sequence diagram shows the real saga: idempotent create, outbox, Kafka, inbox, risk step, reservation, posting and compensation (ADRs 0012, 0013, 0014).
- **B3** — Every diagram is followed by links to the ADRs and code packages it reflects; the ledger invariants are stated as they are (ADRs 0004, 0009).

## Scope

- In: `docs/architecture.md`
- Out: Code changes, README (T-045)

## Design notes

Verify each arrow against the code and ADRs before drawing it; no idealised synchronous flow.

## Definition of done

- [ ] Every criterion above has evidence (test, CI job or reviewed doc)
- [ ] `test-runner` reports `pass`; ArchUnit and Spotless green
- [ ] `evaluator` verdict `approve` (latest `review-N.json`)
- [ ] Docs updated if behaviour or a decision changed
