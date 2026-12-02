# 0020 — Name every flow branch and make session-branch pushes fail deterministically

- Date: 2026-12-02
- Trigger: undeclared-protected-path
- Task: none
- Branch: chore/flow-branch-push-rules
- Status: Decided by staff engineer

## Question

The cloud routine prompt says "push only to the branch it names", but
`/run-task` names a branch only for task runs (`<type>/T-xxx-<slug>`). For
phase-close, plan (`/plan-feature`) and other non-task PRs no branch is named,
so the agent resolves the gap against Claude Code on the web's injected
"develop on and push only to `claude/<random>`" instruction. The outcome is
nondeterministic: Phase 8 close used `chore/phase-8-close`, an earlier session
pushed `origin/claude/confident-brown-x4cuvf`, and the Phase 9 close tried
`claude/confident-brown-6d8xjn`, was denied by the permission classifier, and
stopped until the owner answered (record 0018). The staff engineer cannot
override harness permissions, so any such conflict is a hard stop. The next
run opens the Phase 10 plan PR and would hit the same gap.

May branch `chore/flow-branch-push-rules` edit `.claude/skills/run-task/SKILL.md`,
`.claude/skills/plan-feature/SKILL.md` and `.claude/settings.json` (protected)
to name every flow branch, forbid `claude/…` branches, and add matching
permission rules, with the routine prompt updated in `docs/development.md`?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) As proposed: a "Branches" section in run-task naming every flow branch, plan-feature points to it, settings add the record-0008 `--force-with-lease` allows and a deny on `*claude/*` pushes, routine prompt rewritten | Removes the ambiguity at its source (the skill names a branch for every PR kind); the deny makes a wrong push fail the same way every time instead of depending on the classifier; the routine prompt and the skill say the same thing | Touches three protected files; the owner must update the routine in claude.ai | High: text and permission rules, revertible in one PR |
| (b) (a) plus: AUTONOMY.md lists a denied push as a stop condition, and settings also deny pushes whose refspec targets `main` | Same as (a); the policy that "wins over any older rule" carries the new stop reason, so skill and policy do not disagree; the new `--force-with-lease=<type>/*` allows put flags before the remote, which the existing `git push origin main:*` deny no longer covers, so the main deny is restated in a form that matches any argument order | One more protected file (AUTONOMY.md, one line); slightly more rules | High |
| (c) Only change the routine prompt (`docs/development.md`) | No protected path | Prompt text competes with the platform's injected instruction; plan and phase-close still unnamed in the skill; still classifier-dependent | High |
| (d) Adopt the session's `claude/…` branch for non-task PRs | Matches the platform default | Breaks `<type>/<slug>` history (ADR 0005), branch names change per session so a resumed run cannot find its branch, and that push was already denied once | High |

## How banks and production ledgers do it

Regulated change control (DORA ICT change management, SOX ITGC) wants the
path from proposal to production to be defined in advance and enforced by the
platform, not inferred per change: named branch or change-ticket conventions,
allow-lists of what a pipeline identity may push, and protected targets that
reject everything else. When an automated deployer hits a denied action it
fails closed and raises an incident; it does not look for another route. A
rule that "usually works depending on who reads it" is an audit finding.
Deterministic deny rules plus one written naming scheme is that practice.

## Decision

Option (b). Money and the ledger are untouched (goal 1). Goal 2: the change
moves branch choice from inference to a written allow-list with a fail-closed
deny, as a pipeline identity in a bank is configured. Goal 3: a resumed run
finds its branch by a stable name, and the denied-push rule stops the run
instead of letting it improvise. Goal 4: the `*claude/*` deny is
deterministic; the classifier stays as a second layer. Goal 5: all text and
rules, reversible in one PR, and it unblocks the Phase 10 plan PR. Goal 6: no
new mechanism beyond what the incident needs.

Adjustments to the proposal:

1. **AUTONOMY.md**: add one stop condition, "the harness denies a push or
   another command the flow needs (reason `push-denied`, quoting the
   command)". The policy wins over the skills, so the stop reason must live
   there too, otherwise the skill adds a stop the policy does not know.
   This is consistent with record 0018: the staff engineer decides project
   questions, never harness permissions, and a denied action is never worked
   around (no other remote, tool, branch name or API upload of the tree).
2. **settings.json**: the new allows have the shape
   `Bash(git push --force-with-lease=<type>/*)` for the eight types, matching
   the record-0008 command `git push --force-with-lease=<branch>:H origin
   <branch>`. Because flags now precede the remote, also add denies
   `Bash(git push * main)`, `Bash(git push *:main)` and
   `Bash(git push *:main *)` so a refspec targeting `main` is denied in any
   argument order. Keep every existing allow and deny. Branch protection on
   `main` stays the real barrier; these rules only make the local failure
   deterministic.
3. The rest as proposed: run-task "Branches" (task `<type>/T-xxx-<slug>`,
   phase close `chore/phase-<N>-close`, plan `docs/plan-uc<N>-<slug>`, other
   non-task `<type>/<slug>`, types feat|fix|test|build|docs|chore|refactor|ci,
   always from `origin/main`; the routine prompt authorizes exactly these; the
   session's `claude/…` default does not apply, never create, commit to or
   push one; a denied push is a harness stop, not a staff-engineer question:
   stop as step 8 with `push-denied` quoting the command, skipping step 8's
   "push the branch"). Step 2 points to it. plan-feature names
   `docs/plan-uc<N>-<slug>` per run-task "Branches". `docs/development.md`
   carries the new routine prompt text as proposed.

No ADR: this is flow configuration, recorded here; ADR 0005's branch and
merge rules are unchanged (it already requires `<type>/…` branches and PRs).

## Consequences

The caller now:

1. On `chore/flow-branch-push-rules`, edits the four protected files listed
   below and `docs/development.md` as decided, in atomic commits, and commits
   this record (`.agents/` bookkeeping).
2. Runs `scripts/guard-paths.sh --check` and validates `.claude/settings.json`
   as JSON (no build impact expected).
3. Pushes, opens the PR with this record under "Decisions", and asks the
   staff engineer for `approve-pr` on its head; the gate merges only with
   `staff-approved`.
4. Tells the owner (in the PR body and the run summary) to replace the
   routine prompt in claude.ai with the text in `docs/development.md`; until
   then the skill and the deny rule already prevent a `claude/…` push.

## Protected paths

- `.claude/skills/run-task/SKILL.md`
- `.claude/skills/plan-feature/SKILL.md`
- `.claude/settings.json`
- `AUTONOMY.md`
