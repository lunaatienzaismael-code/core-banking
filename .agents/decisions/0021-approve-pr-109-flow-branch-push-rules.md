# 0021 — Approve PR #109: flow branch push rules

- Date: 2026-12-02
- Trigger: approve-pr
- Task: none
- Branch: chore/flow-branch-push-rules
- PR: #109
- Approved head: 067bc6bc43a22aadc4e6ad41ff1179f7172b309c
- Status: Approved by staff engineer

## Question

Does PR #109 (head `067bc6b`) apply record 0020 faithfully, with green or
pending checks and no weakened guard? It carries one declared deviation: the
`Bash(git push --force-with-lease=<type>/*)` allows that 0020 asked for are
not added to `.claude/settings.json`; only deny rules are added.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve with the deviation | Every other part of 0020 is applied as decided; the deviation only narrows permissions (fail closed); the new `push-denied` stop already covers a denied force-push, so no run improvises | A record-0008 rebase force-push in a cloud session may be denied and stop the run until the allows are added | High: the allows can be added in a later one-line PR |
| Reject until the allows are added | Exact match with 0020 | Holds back the deny rules and the branch naming that unblock the Phase 10 plan PR, for a permission widening the caller chose not to make on its own | High |

## How banks and production ledgers do it

In change control, a change that grants a pipeline identity less than its
approved scope is accepted and the remaining grant is raised separately;
a change that grants more than approved is the finding. Least privilege
plus fail-closed behaviour on the missing grant is the expected posture.

## Decision

Approve. Review of `git diff origin/main..067bc6b`:

- `AUTONOMY.md`: one stop condition, `push-denied`, worded as 0020 decided
  (no staff-engineer override of harness permissions, no workaround).
- `.claude/skills/run-task/SKILL.md`: "Branches" table (task, phase close,
  plan, other non-task), the eight types, always from `origin/main`, no
  `claude/…` branch, denied push is a stop as step 8 without pushing; step 2
  and step 8 point to it. Matches 0020.
- `.claude/skills/plan-feature/SKILL.md`: names `docs/plan-uc<N>-<slug>`.
- `.claude/settings.json`: valid JSON; every existing allow and deny kept;
  denies added for `*claude/*` and for a `main` target in any argument
  order. None of them matches a legitimate flow push (`-u origin <type>/…`,
  `origin v*`). The force-with-lease allows are absent, as declared.
- `docs/development.md`: routine prompt text as proposed.
- The 0020 record is committed unchanged.

The deviation is accepted: it weakens no guard, it only withholds a
permission. Its cost is that a record-0008 force-push may hit the
`push-denied` stop, which is the deterministic, fail-closed outcome 0020
wants. This record supersedes 0020 item 2 only as to timing: the allows
remain decided, to be added when the owner confirms or when a run first
stops on that denial. Goal 1 untouched; goals 3 and 4 served by the denies.

Checks of `067bc6b`: Autonomy gate, Mutation testing, End-to-end tests in
progress, Build and test queued; none red. The gate must still require
"Build and test" green before merging.

## Consequences

The caller now:

1. Labels PR #109 `staff-approved` for head `067bc6b` and lets the gate
   merge once the checks are green; any new commit voids this approval.
2. Keeps the PR body note asking the owner to replace the routine prompt in
   claude.ai with the text in `docs/development.md`, and adds that the
   `--force-with-lease=<type>/*` allows from 0020 are pending the owner's
   confirmation.
