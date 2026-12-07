# 0031 — T-042: open a draft PR and let CI supply the Docker-bound review evidence

- Date: 2026-12-07
- Trigger: ci-red (evidence gap; judgment call)
- Task: T-042
- Branch: build/T-042-start-full-stack
- Status: Decided by staff engineer

## Question

The evaluator returned `request_changes` on T-042 round 1 (`review-1.json`,
head `98a5f17`). The one blocker is missing evidence, not a defect in the code.
The local `scripts/test-summary.sh` run on `80ba7a7` fails only on
`AvroRoundTripIT` (`ExceptionInInitializerError`) because `dockerd` cannot start
in this cloud VM. All 38 unit tests pass, and the task changes no Java. The
deliverable (an `app` compose profile and a "Stack smoke test" CI job) can only
be proven by CI. Record 0029 and the brief both say so ("The cloud session has
no Docker, so CI is the proof"). The nit (documented command vs. CI
`--wait-timeout`) is fixed in `61d28fe`, which touches `infra/docker-compose.yml`
and so needs a new review round anyway. The branch has no PR and no CI run yet.

How does the task get review evidence that `AUTONOMY.md` ("Review evidence")
accepts, without overriding the `CHANGES` verdict?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Push, open a **draft** PR with `Verdict: CHANGES`, let CI run on the head, then run evaluator round 2 with the CI check runs of that SHA as the evidence | CI is the only place the deliverable can run (0029). "Build and test" runs the same `./mvnw -B verify` on a clean checkout of the exact SHA, so it is SHA-bound and stronger than the local run. Does not override the verdict: a draft with `Verdict: CHANGES` cannot auto-merge. Round 2 also covers `61d28fe` | Leaves a draft PR open between rounds. Uses CI as the integration-test evidence, which the policy names only for e2e | Full: the draft can be closed, and nothing merges without round 2 plus `staff-approved` |
| (b) Keep debugging `dockerd` in the VM until the local run passes | Gives the literal local evidence | Even a passing local run cannot prove B1–B3, because `docker build` has no network in the VM (issue #76, `docs/development.md`), so CI is still needed. Burns attempts on the environment, not the task | Full |
| (c) Block T-042 and move to T-043 | No policy stretch | The block is not for a code reason. T-045 (README) quotes this command. Leaves the phase's front door unproven | Full, but delays the phase |
| (d) Amend `AUTONOMY.md` now so CI "Build and test" counts as evidence in general | Settles the question for good | A protected policy change in the middle of a task, on one occurrence. This is speculative scope | Medium: it needs its own PR and approval |

## How banks and production ledgers do it

Regulated change management (DORA ICT change control, four-eyes) needs evidence
tied to the exact artefact. It does not need that evidence to come from the
developer's workstation. Infrastructure and deployment changes are routinely
verified in a controlled pipeline environment, because a workstation cannot
reproduce the target platform. The rule is: the verification ran on the
artefact that ships, and the reviewer saw the result before sign-off. The
pipeline run is the record of evidence. The peer review still happens after the
evidence exists, never before it.

## Decision

**(a)**, with the conditions below.

- Money and ledger invariants (goal 1) are untouched: no Java, no changesets,
  no config defaults.
- Consistency of the evidence (goal 3, goal 4): a CI run of `./mvnw -B verify`
  on the PR head is the same build as the local `test-summary.sh`, run on a
  clean checkout of that exact SHA. It meets the intent of "passed on the
  reviewed SHA with a clean tree" better than the VM can. Here the local run
  fails for an environmental reason that is documented (`docs/development.md`,
  rows `dockerd` and issue #76), not for a code reason. Its unit and ArchUnit
  half (38/38) passed.
- This does not override the verdict. Round 1 stays `request_changes`. The PR
  opens with `Verdict: CHANGES`, so the gate cannot auto-merge it. Approval
  comes only from a new evaluator round on evidence that exists.
- (b) cannot produce the evidence that matters (B1–B3). (c) blocks a task that
  has no defect. (d) is speculative. If a second task hits the same gap, the
  agent proposes the policy amendment then, under the growth rule.

The exception is narrow. It applies to T-042, where the only local failure is
Docker-bound ITs that the task did not touch. It is not a standing rule.

## Consequences

The caller, on `build/T-042-start-full-stack`:

1. Commit `review-1.json` and the bookkeeping (round 1 `request_changes`, this
   record, a `progress.md` line) in a `chore(agents)` commit. Push. No force-push.
2. Open the PR **as a draft** (`scripts/gh-rest.sh open-pr --draft`), `Closes #115`,
   `Verdict: CHANGES`, with record 0029 and this record under "Decisions". Post
   the round-1 verdict as a PR comment. Do not add `staff-approved`.
3. Wait for the check runs on the PR head (`scripts/gh-rest.sh checks <head>`).
   - If "Build and test", "Stack smoke test" and "End-to-end tests" are all
     green, run **evaluator round 2** on that head. Pass it this record and the
     check runs as the evidence instead of the local `test-summary.json`. The
     round must review `61d28fe` (the nit fix) along with the rest of the diff.
   - If any of them is red, that is a real CI failure. Fix it under the normal
     rules (at most 2 CI fix attempts, then `ci-red` to the staff engineer).
     Do not re-run to get a green, and do not quarantine `AvroRoundTripIT`.
     "Autonomy gate" red only for the missing `staff-approved` label is expected.
4. On round 2 `approve`: update the PR body to `Verdict: APPROVE` with the
   round-2 summary, mark it ready for review, and ask the staff engineer for
   `approve-pr` on that head. `.github/workflows/**` is a protected path (it is
   declared in the brief), so the evaluator verdict alone cannot merge it.
5. Any commit after the round-2 SHA outside `.agents/` needs another round, as
   usual.
