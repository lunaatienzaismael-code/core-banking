# 0017 — Close Phase 9 on UC6; move the unspecified operations items out of the phase

- Date: 2026-12-01
- Trigger: end of phase (scope judgment call; `AUTONOMY.md`, "End of phase")
- Task: none (Phase 9, T-040 and T-041 merged; T-041 via PR #107)
- Status: Decided by staff engineer

## Question

Every Phase 9 task is done: T-040 (AC6.1, ledger sums to zero per currency) and
T-041 (AC6.2, no stuck payments), each a use case triggered by a scheduled
adapter (ADR 0015), so UC6 is complete. The roadmap line for Phase 9 also names
OpenTelemetry with context over Kafka headers, business metrics and a versioned
Grafana dashboard, a reconciliation job, a chaos test (kill the ledger
mid-saga) and a k6 load test with results in the README. `docs/spec.md` has no
use case or AC for any of them except the reconciliation job, and
`.agents/tasks.json` has no task for them. Phase 10 (Showcase) has no plan yet.
How does the agent close Phase 9?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Tick Phase 9 on UC6; record the reconciliation job as delivered (T-040, T-041); descope OTel, metrics + Grafana, chaos test and k6 to an optional, unscheduled list; phase-close PR + Phase 10 plan PR | Spec is the source of scope and UC6 is fully met (consistent with decision 0013); no speculative code; reaches the Showcase, which is what the reviewer actually reads; one visible roadmap edit with the reason | The roadmap promise of observability and resilience evidence is not delivered; ADR 0015 mentions "later Phase 9 work" for metrics, which becomes unscheduled | Full: items stay listed; any of them can come back as a new UC with ACs and its own phase before or after v1.0.0 |
| (b) Keep Phase 9 open; plan a UC7 (observability/resilience) with ACs, ADRs and tasks before closing | Honours the roadmap literally; tracing over Kafka headers and a crash test are relevant in banking operations | Invents a use case to fit a planning sketch; five heterogeneous items (OTel collector, Prometheus/Grafana, k6, container-kill harness) mean new infrastructure, several PRs and timing-dependent tests that are hard to make deterministic (goal 4); delays the Showcase; most of it shows tooling, not money correctness | Costly to undo once collector, dashboards and compose services exist |
| (c) Close on UC6 but pull only the chaos test into Phase 9 as a new AC | Targets the one item closest to goal 3 (no lost money under crash) | Still a spec change without an actor need; the guarantee it would show is already proven deterministically: inbox duplicate delivery (`InboxIT`), outbox relay (`PaymentOutboxIT`), saga compensation (`PaymentSagaIT`), and now AC6.1/AC6.2 as standing controls that would detect a break; killing a container adds flakiness, not a new invariant | Medium |

## How banks and production ledgers do it

Core banking change control delivers against accepted requirements; a roadmap
sketch item without acceptance criteria is explicitly re-planned or dropped in
the change log, not built implicitly. The control that regulators and auditors
expect of a ledger is the one UC6 delivers: daily proof that the general ledger
balances per currency and that aged, unmatched items are reported as exceptions
(ADR 0015). Tracing, dashboards and load tests are operational tooling run by
platform teams on top of those controls; they matter in production but do not
change whether money is accounted for. Resilience to crashes is established in
banks by design (outbox/inbox, idempotent posting, compensation) and verified by
reconciliation, which is exactly this project's chain (ADR 0012, 0013, 0015).

## Decision

Option (a). Against the goal, in order:

1. Money accounting: UC6 gives the strongest proof the project has: the ledger
   sums to zero per currency and no payment is stuck. None of the descoped items
   strengthens an invariant.
2. Bank practice: reconciliation is the mandated control; tracing, dashboards and
   load tests are operational tooling, and scoping by accepted requirement is how
   change control works (same reasoning as decision 0013).
3. Distributed consistency: crash safety is already shown deterministically by
   outbox, inbox and saga tests (option (c) cons), and is now continuously
   checked by AC6.1/AC6.2. A container-kill test would add a slow, timing-bound
   test and no new guarantee, so (c) is rejected too.
4. Reviewability: one roadmap block stating what was delivered and what was
   descoped, with the reason, reads cleanly in the phase-close PR.
5. Reversibility: every item stays listed as optional and unscheduled; ADR 0015's
   report-only findings (stable WARN event names, result objects) remain the hook
   a later metrics phase would build on.
6. No speculative scope: (b) would invent a use case to satisfy a roadmap phrase.

The reconciliation job is not descoped: it was delivered by T-040 and T-041.
No ADR is needed: this is a roadmap scope decision with no architectural change.
ADR 0015 is not rewritten; its "later Phase 9 work" note is resolved by the
roadmap line pointing to this record.

## Consequences

The agent now:

1. Commits this record on `chore/phase-9-close` (together with the pending
   `.agents/tasks.json` / `.agents/progress.md` bookkeeping already in the
   working tree, if it belongs to the T-041 reconciliation).
2. Phase-close PR (`chore/phase-9-close`): in `docs/roadmap.md` tick Phase 9 and
   add sub-items:
   - `[x] ADR 0015 end-of-day reconciliation; ledger zero-sum per currency and
     stuck-payment report, each a scheduled job (T-040, T-041)`;
   - a plain (unticked, no checkbox) line: OpenTelemetry with context over Kafka
     headers, business metrics + Grafana dashboard, chaos test (kill the ledger
     mid-saga) and k6 load test are descoped from this phase: the spec has no use
     case for them. Optional and unscheduled, each needing a use case with ACs
     before it is built (metrics would build on the ADR 0015 report events); see
     decision 0017.
   Regenerate `.agents/STATE.md` with `scripts/state.sh`. Link records 0017 in
   the PR body under "Decisions". Do not add a UC or AC to `docs/spec.md`.
   No protected path is touched.
3. Phase 10 plan PR (separate branch from `main`): `/plan-feature`-style plan for
   the Showcase as the roadmap lists it (final README with problem, architecture
   diagram, payment sequence diagram, decisions linked to ADRs, one-command start,
   demo GIF, "how it was built with agents"), with briefs and `tasks.json`
   entries. The README must not claim load-test results, tracing or dashboards
   that do not exist; it may list the descoped items under a "Possible next
   steps" heading. No new UC is needed: Phase 10 is documentation.
4. Ask the staff engineer for `approve-pr` on both PRs; after the phase-close PR
   merges, ask for a `release` record for `v0.6.0` and the Phase 9 milestone
   close.
