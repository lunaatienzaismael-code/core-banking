# 0054 — PR #129: red "End-to-end tests" on fca3984, rebase onto main instead of a re-run

- Date: 2026-12-15
- Trigger: ci-red
- Task: none (issue #84, records 0048, 0050, 0051)
- Branch: ci/codeowners-sync-check
- PR: #129
- Status: Decided by staff engineer

## Question

PR #129 (`ci/codeowners-sync-check`), head
`fca39848b87386681817105902fcb4e336cb2de9`, is approved by record 0051
(content approved at `4e89ec5`, plus the `.agents/`-only record commit
`fca3984`). On that head, "End-to-end tests" is `failure` (run 49511119930,
job 152425997077). Every other check is `success` (`scripts/gh-rest.sh checks
fca3984`: Autonomy gate, Build and test, Docker image, Mutation testing, Stack
smoke test).

The job log shows that the stack came up completely. Kafka, the schema
registry, three Postgres containers, Redis, and the ledger, payment and risk
service images all started and reached readiness. Then 2 of the 4 tests in
`PaymentSagaIT` failed with `ConditionTimeoutException` after 30 s:
`fundedPaymentCompletesAndMovesTheAmount` (line 26) and
`paymentRefusedByTheCreditorFailsAndReleasesTheDebtorsFunds` (line 56). The
other two passed. The service containers wrote no log lines to the job output.
No earlier record, review or progress line mentions a `PaymentSagaIT` timeout,
so this is the first occurrence we know of.

The diff of #129 (`a39ffff`, `e5425db`, `4e89ec5`, `fca3984`) touches CI
wiring, `scripts/verify.sh` / `scripts/guard-paths.sh` and `.agents/`. It
changes no Java, Docker or Kafka input of the e2e stack. Meanwhile PR #130
merged and `origin/main` is now `87cb8f7`, so #129 is behind. Under strict
status checks, the head `fca3984` can no longer merge as it is.

How should the agent proceed without a re-trigger loop?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| (a) One `rerun-failed-jobs` of run 49511119930 | Same SHA. Approval 0051 stays bound to it | **Useless here:** #129 is behind `main`, and strict checks block the merge of `fca3984` even if the re-run is green, so a rebase follows anyway with a second CI cycle. It is also against precedent: record 0043 allows one re-run only for an *execution* failure (an external fetch error before any compile or test step). Here the control ran, and two assertions timed out. Re-running a control that said no to get a green is what records 0031–0033 and 0043 forbid | Full, but adds nothing |
| (b) Rebase onto `origin/main` (`87cb8f7`), push with lease, CI on the new head | Required anyway: the PR is behind. The CI then tests the real merge candidate, `main` plus the patch. That is new content, not a replay of the same run. `main`'s tree passed e2e on #130's head, so the new run is a meaningful comparison. The approval carries over under record 0008 A3 when the range-diff is all `=` | Record 0008's standing authorization does not cover it: its condition 2 requires that the head's checks are "not red". Without a written boundary, a green result could quietly hide a real saga defect | High: the lease SHA `fca3984` and the PR timeline keep the old head |
| (c) Investigate the saga timeout now as a separate issue, and hold #129 until it is resolved | Treats an unexplained saga liveness failure as seriously as goal 3 asks | One occurrence, on a diff that cannot reach the saga, with no service logs to work from. Holding an unrelated, approved guard PR on it is disproportionate. It opens investigation scope on evidence that is too thin to act on | Full |
| (b) + (c) on recurrence: rebase now, record the occurrence, investigate if the signature appears again | Gets the required fresh evidence on the real merge candidate. Keeps the failure on file and sets a hard stop instead of "retry until green" | One more CI cycle | High |

## How banks and production ledgers do it

Regulated change management (DORA Art. 9, the EBA guidelines on ICT and
security risk) separates two cases. In an **execution failure**, the control
never ran, and it is re-executed. In a **control failure**, the control ran and
said no. That result is not re-run away: it is investigated, and the outcome
is recorded. Record 0043 applies this distinction. Merge queues (GitHub merge
queue, Bors, Zuul) test the candidate *as it will land*: the approved patch
rebased onto the current tip, with fresh CI. They do not test a stale base.

For tests that may be flaky, the usual production practice (for example
Google's flaky-test handling, and quarantine policies in large CI fleets) is
this: never mark a test flaky on one sample, log each occurrence with its
evidence, and act once there is a pattern. A distributed saga that misses its
deadline is a liveness signal, so it counts even when it turns out to be
environmental (consumer-group join or topic creation slower than the test
budget). This project rules out quarantine, so the only acceptable endings are
"green on fresh evidence" or "investigated and fixed forward".

## Decision

**(b) with a recurrence stop: rebase #129 onto `origin/main` once, under the
conditions below. No re-run of run 49511119930. No investigation issue yet,
but the occurrence goes on file, and a second occurrence opens one (c).**

- Goals 1 and 3 are untouched. Nothing is waived: "End-to-end tests" must be
  `success` on the new head before the gate can merge, and `PaymentSagaIT`
  stays exactly as it is.
- (a) loses on facts, not only on precedent. A green re-run on `fca3984`
  cannot merge, because the branch is behind. It is also a control failure,
  outside 0043's boundary (point 2 of that boundary: only a pre-compile
  external fetch error qualifies).
- (b) is not "re-run until green". The rebase is required for the merge in any
  case. It produces a different tree (`main` plus the patch), and that tree is
  the one that will land. This is what record 0008 does mechanically. This
  record only lifts 0008's condition 2 ("checks not red"), and only for this
  PR and this one rebase. The reason is that the red check is a control
  result that the new head must answer afresh.
- (c) now loses on goal 6: one sample, no service logs, and a diff that cannot
  reach the saga. A second occurrence turns it into a pattern, and then it is
  real work (goal 3).

I cannot prove a flake, and I do not claim one. The record says
"unexplained, first occurrence".

### Force-push authorization (this PR, once)

This record authorizes one force-push of `ci/codeowners-sync-check`, with
record 0008's conditions 1 and 3–6 unchanged and condition 2 replaced by:
"the only red check on `fca3984` is End-to-end tests, run 49511119930". The
details:

1. `git fetch origin`. Then check that `origin/ci/codeowners-sync-check` is
   still `fca39848b87386681817105902fcb4e336cb2de9`; otherwise stop and ask
   again.
2. `git rebase origin/main` of exactly `fca3984`: no interactive rebase,
   squash, reword or edit. On a conflict, or when a commit goes empty or is
   dropped: `git rebase --abort`, do not push, and send `force-push` with
   reason `rebase conflict`.
3. Compute `git range-diff $(git merge-base origin/main fca3984)..fca3984 origin/main..HEAD`
   before the push.
4. Push with `git push --force-with-lease=ci/codeowners-sync-check:fca39848b87386681817105902fcb4e336cb2de9 origin ci/codeowners-sync-check`.

## Consequences

1. **Before the push, record the evidence of the red run.** Post a PR comment on
   #129 (`scripts/gh-rest.sh comment`) with these lines:
   `CI red on fca3984: End-to-end tests, run 49511119930, job 152425997077;`
   `PaymentSagaIT.fundedPaymentCompletesAndMovesTheAmount and`
   `PaymentSagaIT.paymentRefusedByTheCreditorFailsAndReleasesTheDebtorsFunds:`
   `ConditionTimeoutException after 30 s; stack reached readiness; 2/4 passed.`
   `Not re-run (record 0054). First known occurrence, cause unexplained.`
2. **Rebase and push** as authorized above. Then post the record 0008 comment:
   `Rebase: fca3984 -> <new head> onto 87cb8f7…; range-diff 4/4 identical`
   (or the `!` lines), followed by the range-diff, and a reference to this
   record.
3. **Approval:**
   - Range-diff all `=` with 4 commits: approval 0051 carries over (record 0008
     A3). Wait until the Autonomy gate check run on the new head has completed,
     then `scripts/gh-rest.sh label 129 staff-approved`. Never re-add the label
     over a red check. Auto-merge with strict checks still needs End-to-end
     tests to be `success` on the new head.
   - Any `!` line or a different commit set: no carry-over. Ask `approve-pr`
     for the new head, with the range-diff and this record in `context`.
4. **If End-to-end tests is `success` on the new head:** the PR proceeds.
   Append one line to `.agents/progress.md` (on the next commit that touches
   it, not a padding commit):
   `PR #129: e2e PaymentSagaIT timeout on fca3984 (run 49511119930), green after rebase on <new head>; unexplained, occurrence 1 (record 0054)`.
5. **If End-to-end tests fails again on the new head**, or `PaymentSagaIT`
   times out on any other branch or on `main`, with the same signature
   (`ConditionTimeoutException` in a `PaymentSagaIT` saga test after the stack
   reached readiness):
   - No re-run and no further rebase "to get a green". It is occurrence 2, a
     pattern.
   - Open a GitHub issue (non-task, as in record 0048): "e2e: PaymentSagaIT saga
     tests time out at 30 s". List both run and job ids and the test names. To
     investigate: service container logs on failure (the job output has none
     today), consumer-group join and topic auto-creation timing against the
     30 s budget, and the outbox relay poll interval. Do not raise the timeout
     or quarantine the test as a "fix" without that evidence.
   - #129 waits, open and labelled as it is, until that issue's fix merges.
     Then the normal record 0008 rebase applies.
   - Return `ci-red` naming this record if any judgment is needed.
6. Any other red check on the new head (compile, test, coverage, Spotless,
   guard, smoke) is a real red: fix forward on the branch, then a new
   `approve-pr` round.
7. No ADR: this applies ADR 0005 and records 0008 and 0043, and changes
   neither.
