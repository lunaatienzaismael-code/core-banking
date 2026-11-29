# 0013 — Close Phase 8 on UC5; move notification-service out of the phase

- Date: 2026-11-29
- Trigger: end of phase (scope judgment call; `AUTONOMY.md`, "End of phase")
- Task: none (Phase 8, T-035..T-039 all merged)
- Status: Decided by staff engineer

## Question

Every Phase 8 task (T-035..T-039, UC5 risk control) is done and merged. The
roadmap line for Phase 8 also names "`notification-service` as a second consumer
group", but `docs/spec.md` UC5 has only AC5.1–AC5.3 (risk), and no task, AC or
ADR asks for a notification service. Does the agent (a) close Phase 8 now, with
notification-service explicitly descoped in the roadmap, and open the Phase 9
(UC6) plan PR, or (b) first plan a notification use case and tasks inside
Phase 8?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Close Phase 8 on UC5; record notification-service as descoped (moved to an optional later item) | Spec is the source of scope and UC5 is fully met; no speculative code; reaches UC6 (reconciliation, AC6.1 ledger sums to zero), which is the strongest money-accounting proof for a banking reviewer; the roadmap edit is one visible, reviewable line | The roadmap promise "second consumer group" is not delivered in this phase; a reviewer reading the roadmap history sees a scope cut (mitigated by stating it and why) | Full: the item stays listed as optional; a later phase can add a UC and tasks; `PaymentInitiated` already exists as the consumable event (ADR 0012) |
| (b) Plan a notification use case (new UC, ACs, ADR, tasks) inside Phase 8 | Honours the roadmap text literally; shows a second consumer group on one topic | Invents scope the spec never accepted (no AC, no actor need beyond "internal event consumers"); a notification sender touches no money and adds little that ADR 0013 inbox/idempotent consumers have not already shown; delays UC6; several more PRs, a new module and compose service | Costly to undo once a module, topics and e2e wiring exist |

## How banks and production ledgers do it

In core banking, customer notifications (SEPA credit-transfer status, ISO 20022
`pain.002`/`camt.054` style advices) are a downstream channel concern fed by the
payment events, kept outside the posting path so a notification outage never
blocks or alters settlement. Change control in banks scopes delivery by the
accepted requirement, not by a planning sketch: an item without acceptance
criteria is re-planned or dropped explicitly in the change log, not built
implicitly. End-of-day reconciliation, by contrast, is a control banks are
required to run (ledger proof, no stuck items), so it ranks well above a
notification fan-out for this portfolio's purpose.

## Decision

Option (a). Against the goal, in order:

1. Money accounting: neither option touches the ledger, but (a) moves straight
   to UC6, whose AC6.1/AC6.2 prove the ledger sums to zero and no payment is
   stuck. That is the higher-value proof.
2. Bank practice: notifications are a downstream channel outside the posting
   path; delivering one is not what demonstrates a payment core.
3. Distributed consistency: idempotent consumers, inbox, outbox and DLT are
   already demonstrated (Phase 7, ADR 0013); a second consumer group would
   repeat that pattern, not add a new guarantee.
4. Reviewability: one roadmap line stating the descoping and its reason reads
   cleanly in the phase-close PR.
5. Reversibility: the event (`PaymentInitiated`, ADR 0012) and actor
   ("internal event consumers", spec) stay in place, so a notification consumer
   can be added later with a UC and ACs at no extra cost.
6. No speculative scope: the spec is the source of what to build; (b) would
   invent a use case to satisfy a roadmap phrase.

No ADR is needed: this is a scope decision on the roadmap, recorded here, with no
architectural change.

## Consequences

The agent now:

1. Opens the **phase-close PR** for Phase 8: tick Phase 8 in `docs/roadmap.md`
   with a sub-item "UC5 risk-service with Redis (T-035..T-039)" and a line
   stating that `notification-service` (second consumer group) is descoped from
   Phase 8 per this record, moved to an optional unscheduled item (for example
   under Phase 10 or a "Possible later" note), consuming `PaymentInitiated`;
   regenerate `.agents/STATE.md`. Link this record in the PR body. Do not add a
   UC or AC to `docs/spec.md` for it.
2. Opens the **Phase 9 (UC6) plan PR** as usual (ADRs if needed, briefs,
   `tasks.json` entries).
3. Asks the staff engineer for `approve-pr` on both PRs, and after the
   phase-close PR merges, a `release` record for `v0.5.0` and the milestone
   close.
