# T-045 — Final README

- Use case: none (enabling work, record 0029) · Phase: 10 · Type: docs
- Issue: #118 · Branch: `docs/T-045-final-readme`
- Depends on: T-042, T-043, T-044

## Goal

A README that presents the problem, invariants, architecture, key decisions, one-command start, how to test and the current status.

## Acceptance criteria

- **B1** — Replaces the "Phase 2" status; states the problem and the ledger invariants.
- **B2** — Links the diagrams (T-043) and the agents page (T-044); has a table of key decisions linking each ADR.
- **B3** — Quotes the one-command start of T-042 verbatim, plus how to run tests and e2e.
- **B4** — Demo GIF is not included (descoped, record 0029).

## Scope

- In: `README.md`
- Out: Code, new diagrams

## Design notes

Preserve the existing run/test details that are still accurate.

## Definition of done

- [ ] Every criterion above has evidence (test, CI job or reviewed doc)
- [ ] `test-runner` reports `pass`; ArchUnit and Spotless green
- [ ] `evaluator` verdict `approve` (latest `review-N.json`)
- [ ] Docs updated if behaviour or a decision changed
