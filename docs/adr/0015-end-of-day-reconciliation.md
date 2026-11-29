# ADR 0015: End-of-Day Reconciliation and Stuck-Payment Detection

- Status: Proposed by agent
- Date: 2026-11-29
- Deciders: Project owner (merge of the plan PR)
- Extends: [ADR 0009](0009-materialised-balance.md) (postings are the source of
  truth), [ADR 0011](0011-payment-state-machine.md) (non-terminal states)

## Context

UC6 (AC6.1, AC6.2) asks for two end-of-day controls: the ledger sums to zero per
currency, and no payment sits in a non-terminal state past an age threshold.
Both are read-only checks over data a service already owns. This ADR fixes
where they run, how they are triggered and what they do on a finding.

## Options Considered

### Where the checks run

| Option | Pros | Cons |
|--------|------|------|
| Each service checks its own data (ledger: postings; payment: payments) | No cross-service reads or new coupling; fits hexagonal ports; each check is a use case with its own IT | Two jobs, two reports |
| A separate reconciliation service reading both databases | One report | Shares databases across services; new module and infrastructure |

### What happens on a finding

| Option | Pros | Cons |
|--------|------|------|
| Report only (structured WARN log + result object) | Safe: an automatic fix on a ledger is itself a financial risk; an operator decides | Needs a human or alerting downstream (Phase 9 metrics) |
| Auto-repair or auto-fail the payment | Self-healing | Hides root causes; writes to the ledger outside a business transaction |

### Trigger

| Option | Pros | Cons |
|--------|------|------|
| Spring `@Scheduled` cron, use case callable on its own | No new dependency; testable by calling the use case | Runs on every instance; harmless because the checks are read-only |
| Quartz or ShedLock | Single-run guarantee | New dependency for no correctness gain on read-only checks |

## How banks do it

Banks run end-of-day reconciliation as a control: the general ledger must
balance to zero per currency, and unmatched or aged items are reported as
exceptions for operations to investigate. Breaks are investigated and corrected
by posting adjustments, never by editing history, so detection and correction
are separate steps.

## Decision

Each service owns its check, as a use case behind an inbound port, triggered by
a scheduled adapter. Findings are reported (WARN log with a stable event name
and the data needed to act, plus a result object); nothing is repaired
automatically. The age threshold and the cron are configuration properties.
No new dependency.

## Consequences

- Money is compared as `long` minor units grouped by ISO-4217 code; no
  rounding.
- Metrics and dashboards on top of these results belong to later Phase 9 work.
- Running on every instance duplicates reports, not effects.
