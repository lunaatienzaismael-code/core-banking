# Autonomy policy

Single source of what the agent may do without the owner, when it stops, and
what it may never do. `CLAUDE.md`, the skills and `.agents/README.md` point
here instead of repeating it. Rationale and rollout:
[`.agents/autonomy-migration.md`](.agents/autonomy-migration.md).

Everything the flow needs lives in the repository. Cloud sessions start from a
fresh clone and see neither `.session/` nor a user's local memory.

## Rollout status

The policy applies now. Some of the mechanisms that enforce it land in later
PRs of the migration (plan, section 5). Until they do, the rules in this file
are kept by the agent on its own.

| Mechanism | State |
|-----------|-------|
| This policy, `.agents/STATE.md` (`scripts/state.sh`) | in place (PR 1) |
| `/run-task`, `scripts/gh-rest.sh`, REST-only GitHub access, SHA-bound review evidence | in place (PR 2) |
| Hooks, protected-path guard, permissions, `CODEOWNERS` | in place (PR 3) |
| `Autonomy gate` workflow and auto-merge | in place: required check on `main`, auto-merge allowed; merges on the evaluator verdict or `staff-approved` |
| GitHub settings, cloud environment, scheduled routine | PR 5 (owner) |

## Identity mode

**Mode B** (current): the agent pushes and calls GitHub as the owner's
account. GitHub cannot tell the agent's actions from the owner's.

- Human approval of a PR is the label **`human-approved`**, added by the
  owner in the GitHub UI. Every new push removes it, so an approval covers
  only the code that was reviewed.
- In mode B this mark is **soft**. The only things that keep the agent from
  adding it are the deny rules, `scripts/gh-rest.sh` refusing that label,
  and this policy. The agent never adds, removes or asks a tool to add
  `human-approved`.
- The owner no longer needs to give it: the staff engineer's approval is
  the label **`staff-approved`**, backed by a committed record (next
  sections). `human-approved` stays the owner's optional mark.

**Mode A** (later): a bot account with Write access, not admin. A code-owner
review that the bot cannot give replaces `human-approved`.

## What the agent does without stopping

- Pick the next ready task, branch `<type>/T-xxx-<slug>`, implement it with
  the skills, run `test-runner` and the `evaluator` (at most 3 rounds).
- Commit atomic Conventional Commits, ending with one `chore(agents)` commit
  that holds the bookkeeping (`tasks.json`, `progress.md`, `STATE.md`).
- Push the task branch and open the PR with
  `.github/pull_request_template.md`, `Closes #N`, one exact line
  `Verdict: APPROVE`, `Verdict: CHANGES` or `Verdict: PENDING`, and the
  verdict as a PR comment. Only `APPROVE` can merge; the line is changed only
  with `scripts/gh-rest.sh update-pr` (record 0034).
- Mark merged tasks `done` during the next task's reconciliation. That
  bookkeeping rides on the new branch, never on `main`.
- Merge happens only through the gate's auto-merge, when the PR carries
  `Verdict: APPROVE` (task PRs) or `staff-approved` (any PR), and the
  required checks are green.

### Review evidence

The evaluator approves only on evidence bound to a commit:

- the local run (`scripts/test-summary.sh`) passed on the reviewed SHA with a
  clean tree, **or**, when the local run fails only for lack of Docker
  (records 0033, 0034), all of these hold:
  1. `test-summary.json` is for the reviewed SHA with `dirty` `false`, empty
     `build_errors`, and every entry in `failures` is an `error` in the
     `integration` suite whose cause in the log is the missing Docker
     environment (Testcontainers "Could not find a valid Docker environment"
     or the docker socket refused). Any `failed` assertion, any unit or
     ArchUnit failure, or any Spotless or compile error disqualifies it;
  2. the CI **Build and test** check run on that SHA is `success`. `pending`
     is not enough (wait or `request_changes`); `absent` is not enough
     either: the branch must be pushed and its PR opened with
     `Verdict: PENDING` first;
  3. the End-to-end rule below applies unchanged;
  4. `review-N.json` records both with the existing fields (no
     `review.schema.json` change): `test_run` holds the local run, and
     `summary` names the classified causes and the CI check run id and
     conclusion.

  No integration test is quarantined, skipped or tagged to get there;
- the CI **End-to-end tests** job on the PR head SHA is not red. The e2e
  suite does not run in the cloud VM (`docker build` has no network there,
  issue #76), so CI is where it is validated;
- commits after the reviewed SHA may touch only `.agents/` (the bookkeeping
  commit and `review-N.json`). Anything else needs a new review round.

### Decisions (ADRs)

- **Reversible** decisions: the agent decides and writes the ADR with status
  `Proposed by agent`. The ADR has a trade-off table and says how banks and
  production ledgers do it, and it recommends on the merits, not on the
  smallest change.
- **Owner-level** decisions go to the `staff-engineer` subagent (next
  section), which decides in the owner's place:
  - money representation, ledger invariants or posting semantics;
  - security and authentication;
  - changes to applied changesets or data migrations;
  - breaking public contracts (OpenAPI, or Avro without BACKWARD
    compatibility);
  - new infrastructure or new dependencies.

  The ADR that records one has status `Decided by staff engineer` and links
  the decision record.

## Owner-level decisions: the staff engineer

The owner has delegated their judgment **and their approvals** to the
`staff-engineer` subagent (`.claude/agents/staff-engineer.md`, Opus; record
[0003](.agents/decisions/0003-owner-delegates-all-approvals.md)). The flow
never waits for the owner. The agent asks the staff engineer, and goes on with
its answer, for:

- an owner-level decision (list above);
- a wrong brief or a task too big (it decides the fix or the split);
- a protected path the brief does not declare (its record declares it for the
  branch with `- Branch:` and `## Protected paths`);
- 3 review rounds without approval, or CI red after 2 fix attempts: re-brief
  or split, one extension, or block the task and move on. It never overrides
  a `CHANGES` verdict or a red check;
- approving a PR the evaluator verdict alone cannot merge: protected paths,
  plan and phase-close PRs, any non-task PR;
- what "Approved by the staff engineer" lists below.

It weighs the options against the project goal (`docs/spec.md`, "Purpose")
and writes one record in `.agents/decisions/`. An approval record has
`- PR: #<n>`, `- Approved head: <sha>` and `- Status: Approved by staff
engineer`. The agent commits it, pushes, and only then adds the label
`staff-approved`: the gate accepts that label only with the record and
removes it on every new push. The PR body lists the records under
"Decisions". The staff engineer **escalates** (the run stops as below) only
when it cannot act at all: a secret value, an account or a payment the agent
does not have, or possibly real data.

## Protected paths

The single source is [`.agents/protected-paths.txt`](.agents/protected-paths.txt).

The agent edits a protected path only when the task brief lists it under
`## Protected paths`, or a staff-engineer record for the branch does; the PR
then needs `staff-approved`. Three things read
the list:

- the `PreToolUse` hook (`scripts/guard-paths.sh`) blocks undeclared edits
  made with Edit/Write. It does not see edits made through Bash;
- the Autonomy gate (PR 4) is the real barrier: it fails any PR that touches
  a protected path without `staff-approved`;
- `.github/CODEOWNERS` is generated from it
  (`scripts/guard-paths.sh --codeowners`); `--check-codeowners` detects drift.

The `Stop` hook (`scripts/verify.sh`) keeps a turn from ending on code that
fails `spotless:check` or the unit and ArchUnit tests of the touched modules.

## Stop conditions

The agent stops the run when:

- the staff engineer blocks a task after 3 review rounds or 2 CI fix
  attempts and no other task is ready;
- the work needs a secret value, an account or a payment the agent does not
  have;
- the data involved might be real (only fictitious IBANs, names and amounts
  are allowed);
- the `staff-engineer` escalates a decision;
- the harness denies a push or another command the flow needs (reason
  `push-denied`, quoting the command). This is not a staff-engineer
  question: no record overrides the session's permissions, and the agent
  never works around a denial (other remote, tool, branch name or API
  upload of the tree);
- the Autonomy gate did not start on an open flow PR: its newest run on the
  head is `startup_failure` (`scripts/gh-rest.sh gate-runs`; reason
  `gate-startup-failure`, quoting the PR and run id). Like `push-denied`, it
  is not a staff-engineer question: the fix is a repository setting only the
  owner can change (`docs/development.md`, record 0024), and the agent never
  works around it (no re-trigger loops, no merge outside the gate, no
  settings API call);
- the phase ends.

**How it stops:** a comment on the task's issue with the reason, the label
`needs-human` on the issue, and a regenerated `.agents/STATE.md`. Open
questions to the owner are `needs-human` issues, not free text in a file.

## End of phase

When no `todo` task of the phase is left:

1. The agent opens a **phase-close PR** (roadmap tick, `STATE.md`) and a
   **next-phase plan PR** (ADRs, briefs, `tasks.json` entries). The staff
   engineer approves both (`staff-approved`) and the gate merges them.
2. The merge of the plan PR approves the phase.
3. The first run after that merge creates the milestone and the issues of the
   new phase. After the phase-close PR merges, it asks the staff engineer for
   a `release` record, closes the milestone and pushes the tag `v0.X.0`.

## Approved by the staff engineer

These need a staff-engineer record before the agent does them; the owner is
not needed:

- changes to `main`: always through a PR merged by the gate (branch
  protection blocks direct pushes for every account, the owner's included);
- force-pushing a branch other than `main` (record
  [0008](.agents/decisions/0008-run-task-rebases-behind-prs.md) is the
  standing authorization for `/run-task` rebases of PRs behind `main`);
  creating or moving tags;
- PRs that touch protected paths, this policy, the gate and the staff
  engineer's own definition included.

## Always forbidden

- Merging a PR outside the gate's auto-merge.
- Adding or removing `human-approved`: it stays the owner's own mark.
- Using real personal or employer data.
