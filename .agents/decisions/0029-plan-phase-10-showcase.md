# 0029 — Plan Phase 10 (Showcase) as enabling docs tasks; descope the demo GIF

- Date: 2026-12-06
- Trigger: brief-wrong (planning: a roadmap phase with no spec use case)
- Task: none
- Branch: `docs/plan-phase-10-showcase` (plan PR); the one-command-start task branch (see Protected paths)
- Status: Decided by staff engineer

## Question

T-001..T-041 are done, Phase 9 is ticked, no PR is open. Phase 10 "Showcase"
(final README, architecture and payment sequence diagrams, decisions linked to
ADRs, one-command start, demo GIF, "how it was built with agents" section, tag
`v1.0.0`) has no use case in `docs/spec.md` (UC1..UC6), and `/run-task` step 1
says to run `/plan-feature UCn` for a phase. How is Phase 10 planned? Does
`v1.0.0` get tagged? Does the Phase 9 milestone or tag need anything?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Plan enabling tasks (`use_case: null`) in a plan PR; descope the demo GIF | Matches the schema (`use_case` null = enabling work); the roadmap already defines the phase scope; small docs PRs; nothing invented in the spec | The GIF item is dropped from the phase; one-command start must be proven without local Docker | High: GIF stays listed as optional, can be scheduled later |
| (b) Add a spec use case first (e.g. "UC7 evaluate the project") | Keeps the `/plan-feature UCn` path literal | Invents a business use case for documentation; a spec is for the system's behaviour, not its README; same objection as decisions 0013 and 0017 | Medium: a spec UC is hard to remove cleanly |
| (c) Stop and mark the project complete | No more work | The roadmap's last phase is the one a reviewer reads first; the README still says "Phase 2"; no `v1.0.0` | High, but leaves the portfolio's front door wrong |

## How banks and production ledgers do it

Change control separates functional requirements (here, use cases with ACs)
from non-functional and release deliverables: release notes, runbooks, an
architecture overview (often C4-style context/container diagrams) and an
installation procedure are release artefacts of a version, owned by the
release, not new requirements. A core banking release is not cut without a
reproducible installation that has been run: an untested install guide is a
defect. Diagrams are kept as code next to the system (Mermaid/PlantUML) so
they are reviewed in the same change as the behaviour they describe. Recorded
screen demos are marketing material outside change control.

## Decision

**Option (a)**, with these constraints. Against the goal, in order:

1. Money accounting: unaffected; documentation must describe the invariants
   as they are (signed postings, zero-sum per currency, counters equal to
   their sums, ADRs 0004, 0009), never a simplified version.
2. Bank practice: the showcase items are release artefacts, so they are
   enabling work, not use cases. (b) would invent a requirement, rejected as
   in 0013 and 0017.
3. Consistency: the payment sequence diagram must show the real saga
   (outbox, Kafka, inbox, reservation, risk step, compensation) as in ADRs
   0012, 0013 and the code, not an idealised synchronous flow.
4. Reviewability: diagrams as Mermaid in Markdown (rendered by GitHub,
   diffable), not binary images. The one-command start must be proven
   deterministically: since the cloud session has no Docker, its task adds a
   CI job that brings the stack up with that one command and waits for the
   three services' health endpoints. A quickstart nobody ran is worse than
   none for a reviewer.
5. Reversibility: the demo GIF is descoped, not deleted: the roadmap keeps it
   as optional and unscheduled (it needs a local Docker and a screen recorder,
   which the flow does not have, and it is not reviewable or reproducible).
   The owner can add it later without a record.
6. No speculative scope: no new code paths, endpoints or features; the only
   non-docs change is the compose profile and its CI smoke job, which the
   roadmap item "one-command start" requires.

Planning shape (the planner splits with the `task-planning` skill; this is the
expected cut, one PR each, `use_case: null`, phase 10):

- **One-command start**: a compose profile (e.g. `app`) in
  `infra/docker-compose.yml` adding ledger-, payment- and risk-service from
  their existing Dockerfiles, wired to the existing databases, Kafka and
  Schema Registry; one documented command (`docker compose ... --profile app
  up -d --build --wait` or a thin script); a CI job that runs exactly that
  command and checks each `/actuator/health`. ACs: the command is the one in
  the README; CI job green; no change to service code or config defaults
  beyond what the containers need.
- **Architecture and payment sequence diagrams**: Mermaid, in
  `docs/architecture.md` (or the README if short); every arrow traceable to
  an ADR or code; links to ADRs.
- **Final README**: problem, invariants, diagrams (or link), key decisions
  table linking each ADR, one-command start, how to run tests and e2e,
  current status (replaces "Phase 2"). Depends on the two above.
- **"How it was built with agents"**: a section or `docs/agents.md` linked
  from the README: the per-task flow, evaluator, staff-engineer records, the
  gate, protected paths, with links to real records and PRs; honest about
  limits (what the owner still owns, e.g. `human-approved`). Fictitious data
  only, no session URLs or personal details.

`/run-task` handles the missing UC by planning these directly in the plan PR
`docs/plan-phase-10-showcase` (briefs, `tasks.json` entries, roadmap line
descoping the GIF with a pointer to this record). That PR needs
`staff-approved`; send it as `approve-pr`.

**Tag `v1.0.0`: yes**, at the end of Phase 10, through the normal end-of-phase
path: phase-close PR merged, milestone "Phase 10" with no open issue, then a
`release` record. Target the phase-close commit (precedent: record 0022), not
a later `main` tip. Not now.

**Phase 9: nothing to do.** Verified: milestone "Phase 9 — Operations and
resilience (UC6)" is closed with 0 open issues; annotated tag `v0.6.0` exists
on origin and points to `0f0d5af` (the Phase 9 close commit), as record 0022
decided.

No ADR is needed: this is a scope and planning decision with no architectural
change. The compose profile is local tooling under ADR 0005's existing CI and
does not change how services run in tests.

## Consequences

- Open branch `docs/plan-phase-10-showcase`: briefs and `tasks.json` entries
  (`use_case: null`, phase 10) for the tasks above, starting at T-042; the
  one-command-start brief lists `.github/workflows/**` under
  `## Protected paths`; the roadmap Phase 10 block drops the demo GIF to
  "optional, unscheduled, see decision 0029".
- Ask the staff engineer `approve-pr` for the plan PR; after merge, the next
  run creates milestone "Phase 10 — Showcase" and the issues.
- Do not run `/plan-feature`, do not edit `docs/spec.md`.
- At phase end: phase-close PR, then a `release` trigger for `v1.0.0`.

## Protected paths

- `.github/workflows/**` (only for the one-command-start task's branch, to add
  the compose smoke job; existing jobs and their thresholds unchanged)
