# 0024 — Keep the Actions policy that allows the gate's pull_request_target; stop on gate startup_failure

- Date: 2026-12-06
- Trigger: owner-level decision, recorded after the fact (the owner applied the repository setting by hand)
- Task: none
- Branch: chore/detect-gate-startup-failure
- Status: Decided by staff engineer

## Question

Since 2026-12-03 every `Autonomy gate` run (`pull_request_target`,
`.github/workflows/autonomy-gate.yml`) ended in `startup_failure`: from
2026-12-02 GitHub restricts `pull_request_target` on public repositories unless
an Actions policy allows it. No gate check run was created, so the required
check stayed missing, PRs #110 and #111 (both staff-approved) sat `BLOCKED`
without auto-merge, and `/run-task` kept "waiting for PR #n": the flow stalled
silently. On 2026-12-06 the owner created repository Actions policy 25002
"Allow pull_request_target for the Autonomy gate": enforcement active,
`workflow_path` include `[".github/workflows/autonomy-gate.yml"]`, exclude `[]`,
rule `restrict_action_events` allowed `["pull_request_target"]`. After a
close/reopen of #110 and #111 the gate ran green and armed rebase auto-merge.

1. Is that policy the right fix on the merits, is its scope acceptable, and is
   any tightening (e.g. `restrict_actions_actors` to the owner account) worth it?
2. Approve, adjust or reject the follow-up: document the failure mode and make
   `/status` and `/run-task` stop with reason `gate-startup-failure` instead of
   waiting.

## Options

Question 1:

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) Keep policy 25002 as is (one workflow path, one event) | Restores the gate unchanged; keeps its core property: the BASE branch's workflow and scripts judge the PR, PR code is only read through the API; scope is the narrowest the policy model offers (one file, one event) | Depends on a repository setting that lives outside Git; a rename of the workflow file silently re-breaks it | High: delete the policy |
| (b) Gate on `pull_request` + a `workflow_run` follow-up that posts the status and arms auto-merge | No repository policy needed | `pull_request` runs the PR's own copy of the workflow, so the judging half must move to `workflow_run`; two workflows, an artifact hand-off of the PR number (untrusted data crossing the hop), a commit status posted by hand as the required check; more moving parts in the one component that must be obviously right | Medium: a redesign of the gate |
| (c) Scheduled / `workflow_dispatch` job that sweeps open PRs | No event-trigger restriction | Latency up to the schedule; the required check must be posted out of band onto each head SHA; races with new pushes (a status for an old head); harder to test deterministically | Medium |
| (d) (a) plus `restrict_actions_actors` = owner account | Fail-closed for any actor other than the owner | The identity that triggers gate events is not only the owner's (cloud sessions, the label calls, the `github-actions` token re-runs); any mismatch reproduces the exact failure being fixed: a `startup_failure` with no check and a silent stall. The threat it addresses (an outsider's PR) is already neutralised by the workflow design and by the required review gate | High |

Question 2:

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (e) Docs only | Smallest | The next policy change at GitHub stalls the flow silently again | High |
| (f) Docs + detection of the gate's `startup_failure` + a stop reason (as proposed, with the adjustments below) | Turns a silent stall into an explicit `needs-human` stop; deterministic (one API read, one conclusion value) | Touches protected flow files (`AUTONOMY.md`, `scripts/gh-rest.sh`, two skills) | High |
| (g) (f) generalised to every workflow and to "required check missing after N minutes" | Covers more failure modes | Speculative: CI (`pull_request`) is not affected; a timeout heuristic is not deterministic | High |

## How banks and production ledgers do it

Change management in a bank treats the release gate (four-eyes approval,
segregation of duties) as a control whose integrity matters more than its
convenience: the approving logic must run from a trusted, version-controlled
baseline and never from the change under review, which is exactly the
`pull_request_target` property. Platform-level controls (here the GitHub
Actions policy) are configuration items: kept least-privilege, documented in
the runbook with their identifier and how to recreate them, and monitored so
that a control that stops running raises an alert instead of failing open or
silently blocking. Operations teams treat "the control did not run" as an
incident distinct from "the control said no" (the same distinction a payment
hub makes between a rejected message, pacs.002 RJCT, and a message that was
never processed and must be chased).

## Decision

**Question 1: option (a), no tightening.** Goal 3 (correct consistency over
convenience) and goal 4 (reviewability) decide it: the gate's guarantee is that
the base branch judges the PR; `pull_request_target` gives that directly, while
(b) and (c) rebuild it across a hop with an untrusted hand-off and an
out-of-band status, more surface in the component that enforces every other
rule. The policy's scope is the minimum the model allows: one workflow path,
one event. The real security boundary stays in Git and is unchanged: the
workflow checks out only the base branch with `persist-credentials: false`,
never executes PR code, and `.github/workflows/**` plus `scripts/autonomy-gate.sh`
are protected paths, so any change that made the gate check out or run PR code
is a guard-weakening change that needs a staff record and would be rejected
without a written reason. Option (d) is rejected: it adds a second, invisible
condition whose failure mode is the silent stall we just suffered, for a threat
the design already handles. Goal 1 untouched: no money or ledger code involved.

**Question 2: option (f), approved with these adjustments.**

- Detection must not rely on `checks <sha>`: a `startup_failure` creates no
  check run, which is why the stall was silent. Add one read-only subcommand to
  `scripts/gh-rest.sh`, e.g. `gate-runs <sha>`, over
  `GET /repos/{owner}/{repo}/actions/workflows/autonomy-gate.yml/runs?head_sha=<sha>`,
  output `[{"id","event","status","conclusion","created_at"}]`, documented in
  the header's output contract. No write, no new endpoint beyond that read.
- `/run-task` (in the "Otherwise → waiting" branch and before any wait for a
  gate run) and `/status`: when the latest gate run on an open flow PR's
  `head_sha` has conclusion `startup_failure`, stop with reason
  `gate-startup-failure`, quoting the run id and PR number, instead of waiting.
  `/status` reports it; `/run-task` stops as `AUTONOMY.md` "How it stops" says.
- `AUTONOMY.md`, "Stop conditions": add `gate-startup-failure`, worded like
  `push-denied`: it is not a staff-engineer question; the fix is a repository
  setting only the owner can change; the agent never works around it (no
  re-trigger loops, no merge outside the gate, no settings API call).
- `docs/development.md`: the failure mode, policy 25002 (name, workflow path,
  allowed event), how to recreate it, that renaming `autonomy-gate.yml` requires
  updating the policy, and the recovery (owner fixes the setting, then closes
  and reopens the PR to re-run the gate).
- Scope stays on the gate workflow only (not option (g)).

## Consequences

The caller now:

1. Treats policy 25002 as the accepted configuration; no change to it and no
   actor restriction.
2. Opens branch `chore/detect-gate-startup-failure` with: the `gate-runs`
   subcommand in `scripts/gh-rest.sh`; the detection and stop in the `status`
   and `run-task` skills; the stop reason in `AUTONOMY.md`; the runbook section
   in `docs/development.md`. Atomic commits, nothing else.
3. Since the PR touches protected paths, asks for `approve-pr` on its head; it
   is approvable when it matches this record and weakens no guard.

## Protected paths

- `AUTONOMY.md`
- `scripts/gh-rest.sh`
- `.claude/skills/run-task/**`
- `.claude/skills/status/**`
