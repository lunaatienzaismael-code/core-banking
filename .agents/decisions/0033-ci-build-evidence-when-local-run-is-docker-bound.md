# 0033 — T-043 goes through the 0031 procedure; a separate PR makes CI "Build and test" standing evidence for Docker-bound local failures

- Date: 2026-12-07
- Trigger: ci-red (evidence gap, second occurrence)
- Task: T-043 (this record also authorises a non-task branch, below)
- Branch: chore/ci-build-evidence-docker-only
- Status: Decided by staff engineer

## Question

T-043 (docs only: `docs/architecture.md`, issue #116, branch
`docs/T-043-architecture-diagrams`) ran `test-runner` on a clean tree at
`f0bb5e5`: 38/38 unit tests pass, and `AvroRoundTripIT` errors with
`ExceptionInInitializerError`. The log
(`.agents/tasks/T-043/logs/maven-20261207-231431.log`) shows the cause:
Testcontainers finds no Docker (`/var/run/docker.sock` not listening, "Could not
find a valid Docker environment"). This is the same environmental gap as T-042
(record 0031). The diff touches no code. `AUTONOMY.md` "Review evidence" and
`.claude/agents/evaluator.md` require a passing local `test-summary.json` on the
head, so the evaluator would block on missing evidence, not on a defect.

Record 0031 allowed a one-off and said: if a second task hits the same gap,
propose the policy amendment under the growth rule. This is that second task.
How does T-043 get its evidence, and does the policy change now?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Reuse the 0031 procedure for T-043 only | Proven once (PR #119). Needs no protected edit on a docs branch. SHA-bound CI evidence | A third one-off exception is the next step. Each Docker-bound task needs a staff-engineer round trip. Policy and practice disagree | Full |
| (b) Amend `AUTONOMY.md` on the T-043 branch | One PR | Mixes a protected flow change into a docs task (scope creep, ADR 0005 "one task = one PR"). T-043 merge would wait on a policy approval. The evaluator text (`.claude/agents/evaluator.md`) would also have to change, so the docs PR touches two protected files | Medium |
| (c) **(a) for T-043 now, plus (b) as its own `chore` PR**: a narrow standing rule in `AUTONOMY.md` and `evaluator.md` | T-043 is not held up by the policy PR. The rule is reviewed alone in a small PR. It fixes the cause, which is a recurring environment, not a task. It meets the growth rule that 0031 set | Two PRs. The policy PR needs `approve-pr` | High: one revertible text change |
| (d) Keep fixing `dockerd` in the VM | Literal local evidence | Already found impossible (issue #76, `docs/development.md`). Spends attempts on the environment | Full |

## How banks and production ledgers do it

Change management in regulated institutions (DORA ICT change control,
four-eyes, segregation of duties) needs evidence bound to the exact artefact
that ships, produced in a controlled environment, and seen by the reviewer
before sign-off. The evidence does not have to come from the developer's
workstation. Usually the pipeline is the system of record for test evidence
because a workstation cannot reproduce the target platform. When an exception
recurs, the practice is to turn it into a written standard with clear entry
conditions, not to keep granting waivers. Repeated waivers are an audit
finding in their own right. The trade-off: a standing rule must be narrow
enough that it cannot become a way to skip a real failure.

## Decision

**(c).**

- Goal 1 (money): neither change touches code, ledger invariants or postings.
- Goal 2 (practice): pipeline evidence bound to a SHA is the bank standard. A
  second identical waiver means the policy is wrong for this environment, so
  the policy gets fixed.
- Goal 3 and 4 (consistency, reviewability): CI "Build and test" runs the same
  `./mvnw -B verify` on a clean checkout of the exact head. It is in fact
  stronger than the local run. Locally the reactor stops at the first failing
  module, so modules after `messaging` never ran their tests at `f0bb5e5`. The
  local 38/38 is partial evidence. CI covers every module. The rule must
  therefore require **CI green**, not just "local unit tests green".
- Keeping the policy change off the docs branch keeps both PRs small and keeps
  T-043 off the policy's critical path. (b) is rejected for scope.
- (d) is already shown not to work.

### The amendment (branch `chore/ci-build-evidence-docker-only`)

Add to `AUTONOMY.md` "Review evidence", and mirror it in
`.claude/agents/evaluator.md` "Evidence the verdict rests on", an alternative to
the local-run bullet. It applies only when **all** of these hold:

1. `test-summary.json` is for `head` with `dirty` `false`, `build_errors` is
   empty, and every entry in `failures` is an `error` in the `integration`
   suite whose cause in the log is the missing Docker environment
   (Testcontainers "Could not find a valid Docker environment" or the docker
   socket refused). Any `failed` assertion, any unit or ArchUnit failure, or
   any Spotless or compile error disqualifies it.
2. The CI **Build and test** check run on `head` is `success`. `pending` is not
   enough: the evaluator waits or returns `request_changes`. `absent` is not
   enough either: the branch must be pushed with a draft PR first.
3. The **End-to-end tests** rule stays as it is.
4. The evaluator records both in `review-N.json`: `test_run` with the local
   status and the classified causes, and the CI check run id and conclusion.
   This needs no schema change if the existing fields hold it. If they cannot,
   the PR must not change `review.schema.json` (stop and ask for a record).

Procedure in `/run-task` stays the 0031 shape: push, open a **draft** PR with
`Verdict: CHANGES` (no auto-merge), wait for checks, run the evaluator round,
then mark it ready with the verdict. If the `run-task` skill text has to name
this path, `.claude/skills/run-task/SKILL.md` may change too, and only for
that. No threshold, test, gate or guard is relaxed. `AvroRoundTripIT` is not
quarantined, skipped or tagged.

Add a line to `.agents/growth-rules.json` only if a `defect_type` was recorded
for these findings. Otherwise reference this record in the PR body.

### T-043 now (0031 procedure, under this record)

The diff is docs only and declares no protected path. Once the evaluator
approves on the CI evidence, the gate may merge on its verdict as usual. No
`approve-pr` is needed for T-043. This record is the authority for the
evidence substitution.

## Consequences

The caller:

1. **T-043**, on `docs/T-043-architecture-diagrams`:
   1. Commit this record and the bookkeeping (`chore(agents)`). Push. No force-push.
   2. Open a **draft** PR, `Closes #116`, `Verdict: CHANGES` (evidence pending),
      with records 0031 and 0033 under "Decisions".
   3. Wait for the check runs on the head. If **Build and test** is `success`
      and **End-to-end tests** is not `failure`, run the evaluator round. Pass it
      this record, the check runs and the local `test-summary.json` with its
      Docker-only failure. If a check is red, that is a real failure: at most 2
      fix attempts, then `ci-red`. No re-run to get a green. "Autonomy gate" red
      only because of a missing label is not a failure here, since T-043 needs
      no label.
   4. On `approve`: set `Verdict: APPROVE` in the body and mark the PR ready.
      The gate merges on the verdict. On `request_changes`: the normal loop,
      max 3 rounds.
2. **Policy PR**, after T-043 or in parallel, on
   `chore/ci-build-evidence-docker-only` from `main`:
   1. Edit only the protected paths below, as specified in "The amendment".
      Add a `docs/development.md` line only if it points to the rule.
   2. Commit as `docs(agents): …` or `chore(agents): …` and open the PR with
      this record linked. Request `approve-pr` from the staff engineer on its
      head. The evaluator verdict alone cannot merge it.
3. Until the policy PR merges, any further Docker-bound task follows this
   record's T-043 procedure. It does not need a new `ci-red` escalation.

No ADR: this is flow policy, recorded here and in `AUTONOMY.md`. The product
architecture is unchanged.

## Protected paths

- `AUTONOMY.md`
- `.claude/agents/evaluator.md`
- `.claude/skills/run-task/SKILL.md`
