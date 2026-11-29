# T-040 — Ledger sums to zero per currency

- Use case: UC6 (`docs/spec.md`) · Phase: 9 · Type: feat
- Issue: pending (created by the first run after the plan PR merges) · Branch: `feat/T-040-ledger-zero-sum-check`
- Depends on: none

## Goal

`ledger-service` can check that the sum of all postings is zero for each
currency and reports any currency that is not. A scheduled adapter runs it.

## Acceptance criteria

- **AC6.1** — Given postings of any number of transactions in several
  currencies When the reconciliation runs Then, for each currency, the sum of
  all postings is zero and the result is balanced.
- **B1** — Given postings whose sum for one currency is not zero (inserted
  directly in SQL in the test, bypassing the domain) When the reconciliation
  runs Then the result lists that currency and its imbalance in minor units, and
  a WARN log is written.
- **B2** — The cron is configurable (`ledger.reconciliation.cron`) and the job
  can be disabled by property so ITs are not affected.

## Scope

- In: inbound port `ReconcileLedgerUseCase`, outbound read port, JdbcClient
  adapter (`SUM` grouped by currency), scheduled inbound adapter, config.
- Out: auto-repair, metrics, dashboards, cross-service checks.

## Design notes

Decision: [ADR 0015](../../../docs/adr/0015-end-of-day-reconciliation.md).
Read model in SQL with `JdbcClient` (`persistence-postgres-liquibase` skill);
no changeset expected. Named tests: `ledgerSumsToZeroPerCurrency`,
`reportsCurrencyWithImbalance`. Also check that per-account counters (ADR 0009)
equal their postings' sums only if cheap; otherwise leave it out.

## Definition of done

- [ ] Every criterion above has a test named after the behaviour
- [ ] `test-runner` reports `pass`; ArchUnit and Spotless green
- [ ] `evaluator` verdict `approve` (latest `review-N.json`)
- [ ] Docs/ADR/OpenAPI updated if behaviour or a decision changed
