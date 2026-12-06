# 0026 — Add the record-0008 force-with-lease allows to the session settings

- Date: 2026-12-06
- Trigger: undeclared-protected-path
- Task: none
- Branch: chore/allow-rebase-force-push
- Status: Decided by staff engineer

## Question

Record 0020 (item 2) decided to add `Bash(git push --force-with-lease=<type>/*)`
allows to `.claude/settings.json` for the eight flow types (feat, fix, test,
build, docs, chore, refactor, ci), matching the record-0008 rebase push
`git push --force-with-lease=<branch>:H origin <branch>`. PR #109 left them
out, and record 0021 accepted that as a timing deviation: the allows "remain
decided, to be added when the owner confirms or when a run first stops on
that denial". The caller reports the owner has now confirmed. May branch
`chore/allow-rebase-force-push` edit `.claude/settings.json` (protected) to add
exactly those eight allows and nothing else?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Add the eight allows, nothing else | Completes 0020 as decided; a `/run-task` rebase of a PR behind `main` (record 0008) no longer stops a cloud run on `push-denied`; `--force-with-lease` with an explicit expected SHA keeps the push safe against lost updates on the branch | Widens the session's push permission to forced pushes on flow branches | High: one-file revert |
| (b) Add the allows plus extra denies (e.g. `*refs/heads/main*`) | Closes a pre-existing gap where a fully qualified `main` refspec is not matched by the local denies | Scope beyond what 0020 decided and beyond this branch; the gap equally exists for the current `-u origin <type>/*` allows, so it is a separate change; `main` branch protection is the real barrier | High |
| (c) Keep withholding the allows | Least privilege | Every rebase of a behind PR stops the run for a permission already decided twice (0008, 0020); the stop adds no review value | High |

## How banks and production ledgers do it

Change control grants a pipeline identity exactly the scope that was approved,
no more and no less, and enforces protected targets on the server side. A
forced update of a feature branch is routine in rebase-based workflows; the
safeguard is the compare-and-swap (`--force-with-lease=<ref>:<expected-sha>`),
the same optimistic-concurrency pattern a ledger uses against lost updates,
while the protected branch (`main`) rejects any forced or direct push
regardless of the client's local rules.

## Decision

Option (a). The change is already authorized by records 0020 (item 2) and
0021 (deferred timing only); it does not depend on the reported owner
confirmation, which the staff engineer neither needs nor can verify. Goal 1:
money and ledger untouched. Goal 2: the grant matches the approved scope and
the server-side `main` protection stays the barrier. Goal 3: the lease with
an explicit expected SHA is a compare-and-swap, so no concurrent push is
silently overwritten. Goal 4: a one-file, eight-line PR. Goal 5: reversible
in one revert. Goal 6: option (b)'s extra denies are not in scope; the
fully qualified `refs/heads/main` refspec gap predates this change and is
covered by branch protection.

Every existing deny keeps precedence over the new allows: `*claude/*`,
`* main`, `*:main`, `*:main *`, `origin +*`, `--delete`. The allows must use
exactly the record-0008 shape, one per type, and keep every other allow and
deny unchanged.

## Consequences

The caller now:

1. On `chore/allow-rebase-force-push`, adds to `permissions.allow` in
   `.claude/settings.json` exactly:
   `Bash(git push --force-with-lease=feat/*)`, `...=fix/*`, `...=test/*`,
   `...=build/*`, `...=docs/*`, `...=chore/*`, `...=refactor/*`, `...=ci/*`.
   No other change to the file.
2. Validates the file as JSON and runs `scripts/guard-paths.sh --check`.
3. Commits this record (`.agents/` bookkeeping), pushes, opens the PR citing
   records 0020, 0021 and 0026, and asks the staff engineer for `approve-pr`
   on its head; the gate merges only with `staff-approved`.

## Protected paths

- `.claude/settings.json`
