# Architecture

How LedgerFlow is put together and how a payment moves through it. Each
diagram is drawn from the ADRs and the code, and is followed by the places to
verify it. Nothing here is a synchronous idealisation: services talk through
Kafka, and every message leaves and enters a service through a database
transaction.

## 1. Containers

Three Spring Boot services, each with its own PostgreSQL database (ADR 0004,
one database per service). They never read each other's database. Kafka
carries commands, replies and events; Schema Registry holds the Avro
contracts; Redis holds only risk-service's expirable velocity counters.

```mermaid
flowchart LR
    client([API client])

    subgraph payment[payment-service]
        pay_api[REST API: POST /payments]
        pay_saga[Saga orchestrator]
        pay_relay[Outbox relay]
    end
    subgraph risk[risk-service]
        risk_listener[AssessRisk listener]
        risk_relay[Outbox relay]
    end
    subgraph ledger[ledger-service]
        led_api[REST API: accounts, transactions]
        led_listener[Ledger command listener]
        led_relay[Outbox relay]
    end

    payment_db[(payment-db)]
    risk_db[(risk-db)]
    ledger_db[(ledger-db)]
    redis[(Redis)]
    kafka[[Kafka]]
    registry[Schema Registry]

    client --> pay_api
    client --> led_api
    pay_api --> payment_db
    pay_saga --> payment_db
    pay_relay --> payment_db
    risk_listener --> risk_db
    risk_relay --> risk_db
    risk_listener --> redis
    led_api --> ledger_db
    led_listener --> ledger_db
    led_relay --> ledger_db

    pay_relay -- "payments.events, risk.commands, ledger.commands" --> kafka
    risk_relay -- "risk.replies" --> kafka
    led_relay -- "ledger.replies" --> kafka
    kafka -- "payments.events, risk.replies, ledger.replies" --> pay_saga
    kafka -- "risk.commands" --> risk_listener
    kafka -- "ledger.commands" --> led_listener
    kafka -.- registry
```

Reading the diagram:

- Only the outbox relay of each service produces to Kafka, and only after the
  business transaction has committed (ADR 0013). A use case never sees Kafka.
- `payment-service` orchestrates the saga and owns the payment status
  (ADR 0012). `ledger-service` knows only the `paymentId` it is handed and
  moves money; `risk-service` only answers whether a payment may proceed
  (ADR 0014).
- Every topic is keyed by `paymentId`, so one payment's messages stay in order
  on one partition. Failing messages go, after bounded retries, to
  `<topic>.DLT` (ADR 0013).
- Schema Registry is used by the Kafka serializers when a relay sends and a
  listener reads, never inside a business transaction. The Avro schemas live
  in `messaging-contracts`, with BACKWARD compatibility checked in CI.
- `infra/docker-compose.yml` runs this topology; the `app` profile adds the
  three services to the infrastructure (`docs/development.md`).

Traceability:

| Element | ADR | Code |
|---------|-----|------|
| One database per service, Liquibase | [0004](adr/0004-persistence-and-money.md) | `*-service/src/main/resources/db` |
| Hexagonal layers per service | [0002](adr/0002-hexagonal-architecture.md) | `adapter/`, `application/`, `domain/` in each service, rules in `architecture-rules` |
| Outbox, inbox, topics, keys, DLT, Avro | [0013](adr/0013-messaging-outbox-inbox-contracts.md) | `messaging-support`, `messaging-contracts`, `adapter/in/messaging`, `adapter/out/messaging` |
| Orchestration in payment-service | [0012](adr/0012-payment-saga-and-fund-reservation.md) | `payment-service`: `AdvancePaymentSagaService` |
| Risk service, Redis counters | [0014](adr/0014-risk-assessment.md) | `risk-service`: `AssessRiskService`, `adapter/out/redis` |
| Compose topology and images | [0007](adr/0007-deployment.md), [0013](adr/0013-messaging-outbox-inbox-contracts.md) | `infra/docker-compose.yml` |

## 2. Payment sequence

The happy path and the compensation of a refused posting. Every arrow into a
service is a message consumed in one local database transaction that records
the message id (the inbox), applies the change and writes the next message to
the outbox. The Kafka hop between the outbox row and the consumer is shown
once per step as a single arrow.

```mermaid
sequenceDiagram
    autonumber
    actor C as API client
    participant P as payment-service
    participant K as Kafka
    participant R as risk-service
    participant L as ledger-service

    C->>P: POST /payments with Idempotency-Key
    Note over P: One transaction: insert payment INITIATED if the key is new, outbox row PaymentInitiated.<br/>A replay returns the stored payment and writes no outbox row.
    P-->>C: 201 payment INITIATED

    P->>K: relay publishes PaymentInitiated, payments.events
    K->>P: saga listener consumes PaymentInitiated
    Note over P: Inbox row, payment stays INITIATED, outbox row AssessRisk
    P->>K: relay publishes AssessRisk, risk.commands
    K->>R: AssessRisk
    Note over R: Inbox row, amount rule, then velocity rule in Redis, outbox row reply
    R->>K: relay publishes RiskApproved or RiskRejected, risk.replies
    K->>P: RiskApproved or RiskRejected

    alt RiskRejected
        Note over P: Payment REJECTED, no funds reserved
    else RiskApproved
        Note over P: Payment RISK_APPROVED, outbox row ReserveFunds
        P->>K: relay publishes ReserveFunds, ledger.commands
        K->>L: ReserveFunds
        Note over L: Inbox row, debtor to payments-in-transit as one balanced transaction, outbox row reply
        L->>K: relay publishes FundsReserved or ReservationRefused, ledger.replies
        K->>P: FundsReserved or ReservationRefused

        alt ReservationRefused
            Note over P: Payment REJECTED, nothing was reserved
        else FundsReserved
            Note over P: Payment FUNDS_RESERVED, outbox row PostTransfer
            P->>K: relay publishes PostTransfer, ledger.commands
            K->>L: PostTransfer
            Note over L: Inbox row, transit to creditor, outbox row reply
            L->>K: relay publishes TransferPosted or PostingRefused, ledger.replies
            K->>P: TransferPosted or PostingRefused

            alt TransferPosted
                Note over P: Payment COMPLETED
            else PostingRefused, compensation
                Note over P: Payment stays FUNDS_RESERVED, outbox row ReleaseFunds with the reason
                P->>K: relay publishes ReleaseFunds, ledger.commands
                K->>L: ReleaseFunds
                Note over L: Inbox row, transit back to debtor, never refused
                L->>K: relay publishes FundsReleased, ledger.replies
                K->>P: FundsReleased
                Note over P: Payment FAILED with the reason
            end
        end
    end
```

Properties the diagram relies on, and where each is enforced:

- **Idempotent create.** The `Idempotency-Key` lives on the payment row; the
  same key with the same fingerprint returns the stored payment, with a
  different fingerprint it is a `422` (ADR 0010; `InitiatePaymentService`).
  Only the request that inserted the payment writes the `PaymentInitiated`
  outbox row.
- **No dual write.** State change and outgoing message commit together in the
  outbox table; the relay sends at least once, taking an advisory lock so one
  publisher runs per service (ADR 0013).
- **Idempotent consumers.** Each consumer inserts the message id into
  `processed_messages` in the same transaction as its effect; a redelivery
  changes nothing (ADR 0013; `AdvancePaymentSagaService`,
  `PaymentTransferService`).
- **Stale input is ignored.** A reply arriving in a status the saga table does
  not expect is recorded and dropped; the state machine of ADR 0011 guards
  every transition underneath.
- **A refusal is a reply, not an error.** The ledger commits nothing, records
  the message and answers `ReservationRefused` or `PostingRefused`. A release
  is never refused; if it fails technically, Kafka retries it (ADR 0012).
- **Poison messages.** Unreadable or invalid records skip the retries and go
  to `<topic>.DLT`; retriable failures wait with exponential backoff first
  (ADR 0013).
- **No timeouts.** A reply that never arrives leaves the payment in a
  non-terminal status, which the stuck-payment report finds (ADR 0012,
  ADR 0015).

Payment statuses and what moves each (ADR 0011, ADR 0012):

| Status | Moves on | To |
|--------|----------|----|
| `INITIATED` | `RiskApproved` / `RiskRejected` | `RISK_APPROVED` / `REJECTED` |
| `RISK_APPROVED` | `FundsReserved` / `ReservationRefused` | `FUNDS_RESERVED` / `REJECTED` |
| `FUNDS_RESERVED` | `TransferPosted` / `FundsReleased` | `COMPLETED` / `FAILED` |

Traceability: [ADR 0010](adr/0010-idempotent-payment-initiation.md),
[ADR 0011](adr/0011-payment-state-machine.md),
[ADR 0012](adr/0012-payment-saga-and-fund-reservation.md),
[ADR 0013](adr/0013-messaging-outbox-inbox-contracts.md),
[ADR 0014](adr/0014-risk-assessment.md); code in
`payment-service/.../application/service` (`InitiatePaymentService`,
`AdvancePaymentSagaService`), `payment-service/.../adapter/in/messaging`
(`PaymentSagaListener`), `risk-service/.../application/service`
(`AssessRiskService`) and `ledger-service/.../application/service`
(`PaymentTransferService`).

## 3. Ledger invariants

The ledger underneath the saga keeps these invariants; the saga only ever uses
its balanced write path.

- **Money is `long` minor units plus an ISO-4217 code.** Never `double` or
  `float`; arithmetic across currencies is rejected in the domain
  ([ADR 0004](adr/0004-persistence-and-money.md), `Money`).
- **Postings are signed and a transaction sums to zero per currency.** Debit
  is `+`, credit is `−`; an unbalanced transaction is refused
  (`UnbalancedTransactionException`).
- **Postings are the source of truth.** The balance is read from per-account
  counters `debits_posted` and `credits_posted`, updated in the same
  transaction as the postings with an overdraft guard in the `UPDATE`'s
  `WHERE`, and always equal to the sums of the postings
  ([ADR 0009](adr/0009-materialised-balance.md)). The balance is reported from
  the account's normal side.
- **Reserved money is visible.** A reservation is an ordinary balanced
  transaction into the per-currency *payments in transit* account (liability,
  overdraft not allowed), so reconciliation sees it and the transit balance
  returns to where it was when a payment reaches a terminal state
  ([ADR 0012](adr/0012-payment-saga-and-fund-reservation.md)).
- **Reconciliation only reports.** The end-of-day jobs check that postings sum
  to zero per currency and list stuck payments; they never repair
  ([ADR 0015](adr/0015-end-of-day-reconciliation.md),
  `LedgerReconciliationJob`, `StuckPaymentsJob`).
