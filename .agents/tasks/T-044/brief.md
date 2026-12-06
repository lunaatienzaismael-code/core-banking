# T-044 — How it was built with agents

- Use case: none (enabling work, record 0029) · Phase: 10 · Type: docs
- Issue: #TBD · Branch: `docs/T-044-built-with-agents`
- Depends on: none

## Goal

A `docs/agents.md` page that explains the agent flow honestly, with links to real records and PRs.

## Acceptance criteria

- **B1** — Describes the per-task flow, the evaluator, staff-engineer records, the Autonomy gate and protected paths, linking real decision records and PRs.
- **B2** — States the limits honestly (what the owner still owns, e.g. `human-approved`).
- **B3** — Only fictitious data; no session URLs, emails or personal details.

## Scope

- In: `docs/agents.md`
- Out: README (T-045), changes to the flow itself

## Design notes

Source: AUTONOMY.md, CLAUDE.md, `.agents/decisions/`.

## Definition of done

- [ ] Every criterion above has evidence (test, CI job or reviewed doc)
- [ ] `test-runner` reports `pass`; ArchUnit and Spotless green
- [ ] `evaluator` verdict `approve` (latest `review-N.json`)
- [ ] Docs updated if behaviour or a decision changed
