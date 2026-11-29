# T-041 — Report stuck payments

- Use case: UC6 (`docs/spec.md`) · Phase: 9 · Type: feat
- Issue: pending (created by the first run after the plan PR merges) · Branch: `feat/T-041-stuck-payments-report`
- Depends on: none

## Goal

`payment-service` finds payments left in a non-terminal state longer than a
configured age and reports them. A scheduled adapter runs it.

## Acceptance criteria

- **AC6.2** — Given payments in `INITIATED`, `RISK_APPROVED` or
  `FUNDS_RESERVED` older than the threshold, and others that are recent or in a
  terminal state (`COMPLETED`, `REJECTED`, `FAILED`) When the check runs Then
  exactly the old non-terminal payments are reported, and none when there are
  none.
- **B1** — Each reported payment carries id, status and age, and a WARN log is
  written per run that finds any.
- **B2** — Threshold and cron are configuration (`payment.reconciliation.*`),
  and the job can be disabled by property so ITs are not affected.

## Scope

- In: inbound port `FindStuckPaymentsUseCase`, outbound read port, adapter,
  scheduled inbound adapter, config.
- Out: auto-failing or retrying payments, metrics, dashboards.

## Design notes

Decision: [ADR 0015](../../../docs/adr/0015-end-of-day-reconciliation.md).
Use an injected `Clock` so the age boundary is tested without sleeping; name a
boundary test (exactly at the threshold is not stuck). Statuses per
[ADR 0011](../../../docs/adr/0011-payment-state-machine.md).

## Definition of done

- [ ] Every criterion above has a test named after the behaviour
- [ ] `test-runner` reports `pass`; ArchUnit and Spotless green
- [ ] `evaluator` verdict `approve` (latest `review-N.json`)
- [ ] Docs/ADR/OpenAPI updated if behaviour or a decision changed
