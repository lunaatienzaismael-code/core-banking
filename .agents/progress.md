# Progress log

Append-only. One line per event: `YYYY-MM-DD · <task|phase> · <event> · <detail>`.

2026-10-12 · phase 0 · done · spec, roadmap, ADRs 0001–0007
2026-10-12 · phase 1 · done · walking skeleton merged (PR #2)
2026-10-12 · phase 2 · started · agent infrastructure (issue #3)
2026-10-12 · phase 2 · done · agent infrastructure merged (PR #4)
2026-10-12 · phase 3 · planned · UC1 → T-001..T-005
2026-10-12 · T-001 · started · build/T-001-openapi-generator (issue #5)
2026-10-12 · T-001 · reviewed · round 1 approve (0 blockers, 0 majors, 1 minor deferred to T-003)
2026-10-12 · T-001 · in_review · PR #10
2026-10-12 · T-001 · done · PR #10 merged
2026-10-12 · T-002 · started · feat/T-002-account-domain-model (issue #6)
2026-10-12 · T-002 · reviewed · round 1 approve (0 blockers, 0 majors, 2 minors fixed)
2026-10-12 · T-002 · in_review · PR #11
2026-10-12 · T-002 · done · PR #11 merged
2026-10-12 · T-003 · started · feat/T-003-open-account-endpoint (issue #7)
2026-10-12 · T-003 · reviewed · round 1 approve (0 blockers, 0 majors, 2 minors fixed, 1 nit → T-004)
2026-10-12 · T-003 · in_review · PR #12
2026-10-12 · T-003 · done · PR #12 merged
2026-10-12 · T-004 · started · feat/T-004-account-balance-endpoint
2026-10-12 · T-004 · reviewed · round 1 approve (0 blockers, 0 majors, 1 minor already covered by AccountTest, 1 nit deferred)
2026-10-12 · T-004 · in_review · PR #13
2026-10-12 · T-004 · done · PR #13 merged
2026-10-12 · T-005 · started · feat/T-005-account-movements-endpoint
2026-10-12 · T-005 · reviewed · round 1 approve (0 blockers, 0 majors, 0 minors)
2026-10-12 · T-005 · in_review · PR #14
2026-10-12 · T-005 · done · PR #14 merged
2026-10-12 · phase 3 · done · milestone closed (UC1: T-001..T-005)
2026-10-12 · phase 3 · approved by user
2026-10-12 · phase 4 · planned · conventions → T-006..T-009
2026-10-13 · T-006 · started · chore/T-006-skills-reference-examples (issue #15)
2026-10-13 · T-006 · reviewed · round 1 approve (0 blockers, 0 majors, 0 minors)
2026-10-13 · T-006 · in_review · PR #19
2026-10-13 · T-006 · done · PR #19 merged
2026-10-13 · T-007 · started · test/T-007-archunit-conventions (issue #16)
2026-10-13 · T-007 · reviewed · round 1 approve (0 blockers, 0 majors, 0 minors)
2026-10-13 · T-007 · in_review · PR #20
2026-10-13 · T-007 · done · PR #20 merged
2026-10-13 · T-008 · started · chore/T-008-persistence-skill (issue #17)
2026-10-13 · T-008 · reviewed · round 1 approve (0 blockers, 0 majors, 0 minors)
2026-10-13 · T-008 · in_review · PR #21
2026-10-13 · T-008 · done · PR #21 merged
2026-10-13 · T-009 · started · build/T-009-jacoco-thresholds (issue #18)
2026-10-13 · T-009 · reviewed · round 1 approve (0 blockers, 0 majors, 0 minors)
2026-10-13 · T-009 · in_review · PR #22
2026-10-13 · T-009 · done · PR #22 merged
2026-10-13 · phase 4 · done · T-006..T-009 merged (PRs #19–#22)
2026-10-13 · phase 4 · approved by user · close milestone #4, tag v0.1.0
2026-10-13 · phase 4 · closed · milestone #4 closed, tag v0.1.0 on a1ded52
2026-10-13 · phase 5 · planned · UC2 → T-010..T-015 (balance: materialised counters + atomic conditional update)
2026-10-13 · phase 5 · planned · T-016 PIT gate added (baseline 36/41, 88 %; 1 real survivor Money.isPositive); T-011 now depends on T-016
2026-10-13 · methodology · review findings gain defect_type; 13 historic findings classified; alerts: indirect-test, unmapped-error, unbacked-doc-claim
2026-10-13 · methodology · growth rule applied: indirect-test, unmapped-error, unbacked-doc-claim → java-testing rule 12, ArchUnit fallback rule, evaluator doc-claims check
2026-10-13 · methodology · briefs: T-014 B4 NOT_ALLOWED fixture accounts, T-015 uses them, T-012 updates the evaluator's derived-balance check
2026-10-18 · T-010 · started · branch docs/T-010-adr-materialised-balance
2026-10-18 · T-016 · started · branch build/T-016-pit-mutation-gate
2026-10-18 · T-010 · in_review · PR #32
2026-10-18 · T-016 · in_review · PR #33
2026-10-18 · T-016 · done · PR #33 merged
2026-10-18 · T-010 · done · PR #32 merged
2026-10-18 · methodology · user grants autonomous mode (commit, PR, merge myself) until Phase 10; afterwards the user merges
2026-10-18 · T-011 · started · branch feat/T-011-transaction-domain-model
2026-10-18 · T-011 · in_review · PR #34
2026-10-18 · T-011 · done · PR #34 merged
2026-10-18 · T-012 · started · branch feat/T-012-materialise-balance
2026-10-18 · methodology · user reverts merge rights: I implement and open PRs non-stop, the user merges every PR
2026-10-18 · T-012 · in_review · PR #35
2026-10-18 · T-013 · started · branch feat/T-013-record-transaction (stacked on T-012 until PR #35 merges)
2026-10-18 · phase 5 · planned · T-017 GET /transactions/{id} (#36), from the T-013 review contract-gap; growth rules: weak-assertion → java-testing rule 13, contract-gap → evaluator check 'Contract completeness'
2026-10-18 · T-012 · done · PR #35 merged
2026-10-19 · T-017 · started · branch feat/T-017-get-transaction (from main, independent of T-014/T-015)
2026-10-19 · T-017 · in_review · PR #40; growth: test-data-gap in T-004 and T-017 → java-testing rule 14
2026-10-18 · T-013 · in_review · PR #37
2026-10-18 · T-014 · started · branch feat/T-014-reject-overdrafts (stacked on T-013 until PR #37 merges)
2026-10-19 · T-013 · done · PR #37 merged
2026-10-19 · T-014 · in_review · PR #38
2026-10-18 · T-015 · started · branch test/T-015-concurrent-transactions (stacked on T-014)
2026-10-19 · T-015 · in_review · PR #39 (stacked on #38); growth: scope-creep in T-012 and T-015, no rule (unrelated causes)
2026-10-19 · T-017 · done · PR #40 merged
2026-10-19 · T-015 · done · PR #39 merged into the T-014 branch, reached main with PR #38
2026-10-19 · T-014 · done · PR #38 merged
2026-10-19 · phase 5 · done · T-010..T-017 merged (PRs #32–#35, #37–#40); close milestone #5, tag v0.2.0 after this PR
2026-10-20 · phase 6 · planned · UC3 → T-018..T-022 (issues #42–#46, milestone #6); user approved the proposal incl. 422 for a reused key with a different body
2026-10-20 · T-018 · started · branch docs/T-018-payment-adrs (stacked on chore/close-phase-5 until PR #41 merges)
2026-10-20 · phase 5 · closed · milestone #5 closed, tag v0.2.0 on 6751fc4
2026-10-20 · T-018 · in_review · PR #47
2026-10-20 · T-019 · started · branch build/T-019-payment-service-skeleton (stacked on T-018 until PR #47 merges)
2026-10-20 · T-019 · in_review · PR #48 (stacked on #47)
2026-10-20 · T-020 · started · branch feat/T-020-payment-domain (stacked on T-019)
2026-10-20 · T-020 · in_review · PR #49 (stacked on #48)
2026-10-20 · T-021 · started · branch feat/T-021-initiate-payment (stacked on T-020)
2026-10-20 · T-018 · done · PR #47 merged (carried #48 T-019 and #49 T-020, merged into their stacked bases)
2026-10-20 · T-019 · done · reached main with #47; issue #43 closed by hand
2026-10-20 · T-020 · done · reached main with #47; issue #44 closed by hand
2026-10-20 · T-021 · in_review · PR #50
2026-10-20 · T-022 · started · branch feat/T-022-idempotency-key (stacked on T-021)
2026-10-20 · T-021 · done · PR #50 merged
2026-10-20 · T-022 · in_review · PR #51; follow-up: ledger ConstraintViolationException → 400 (same latent gap)
2026-10-27 · T-022 · done · PR #51 merged
2026-10-27 · phase 6 · done · T-018..T-022 merged (PRs #47–#51); close milestone #6, tag v0.3.0 after this PR
2026-10-27 · phase 6 · closed · milestone #6 closed, tag v0.3.0 on 557ab7d
2026-10-27 · phase 7 · planned · UC4 → T-023..T-031 (milestone #7); decisions: transit account for reservations, polling outbox relay, spring-boot-conventions skill in phase; ledger ConstraintViolationException → 400 stays a follow-up
2026-10-27 · T-023 · started · branch docs/T-023-saga-messaging-adrs
2026-10-27 · T-023 · in_review · PR #62
2026-10-27 · T-024 · started · branch chore/T-024-spring-boot-conventions (stacked on T-023 until PR #62 merges)
2026-10-27 · T-024 · in_review · PR #63 (stacked on #62)
2026-10-27 · T-025 · started · branch build/T-025-kafka-avro-contracts (stacked on T-024)
2026-10-27 · T-025 · in_review · PR #64 (stacked on #63)
2026-10-27 · T-026 · started · branch feat/T-026-payment-outbox (stacked on T-025)
2026-10-27 · T-026 · in_review · PR #65 (stacked on #64)
2026-10-28 · T-023 · done · PR #62 merged
2026-10-28 · T-024 · done · PR #63 merged
2026-10-28 · T-025 · done · PR #64 merged
2026-10-28 · T-026 · done · PR #65 merged
2026-10-28 · T-027 · started · branch feat/T-027-ledger-reserve-funds (from main)
2026-10-28 · T-027 · in_review · PR #66
2026-10-28 · T-027 · done · PR #66 merged
2026-10-28 · T-028 · started · branch feat/T-028-ledger-post-release (from main)
2026-10-28 · T-028 · in_review · PR #67
2026-10-28 · T-028 · done · PR #67 merged
2026-10-28 · T-029 · started · branch feat/T-029-payment-saga (from main)
2026-10-28 · T-029 · in_review · PR #68; evaluator indirect-test minor deferred (cross-service e2e proposed to the user)
2026-10-28 · T-029 · done · PR #68 merged
2026-10-28 · phase 7 · planned · T-032 e2e saga smoke (issue #69), from T-029's deferred indirect-test minor; user approved
2026-10-28 · T-030 · started · branch feat/T-030-saga-compensation (from main)
2026-10-28 · T-030 · in_review · PR #70; test infra: one Spring context per service (several contexts split the Kafka consumer group)
2026-10-28 · T-030 · done · PR #70 merged
2026-10-28 · T-031 · started · branch feat/T-031-retries-dlt (from main)
2026-10-28 · T-031 · in_review · PR #71
2026-10-30 · T-031 · done · PR #71 merged
2026-10-30 · T-032 · started · branch test/T-032-e2e-saga-smoke (from main)
2026-10-30 · T-032 · review-1 · approve (0 findings); local -Pe2e not verified: image builds stall on dependency downloads in the local VM, CI job is the check
2026-10-30 · T-032 · in_review · PR #72
2026-10-30 · T-032 · done · PR #72 merged
2026-10-30 · phase 7 · done · T-023..T-032 merged (PRs #62–#68, #70–#72); skill kafka-events added; close milestone #7, tag v0.4.0 after this PR
2026-10-30 · phase 7 · closed · milestone #7 closed, tag v0.4.0 on 5bdd6cb
2026-11-20 · phase 8 · planned · T-033 ledger ConstraintViolationException → 400, cloud pilot of the current flow (before the autonomy migration)
2026-11-20 · T-033 · started · branch fix/T-033-ledger-constraint-violation-400 (cloud pilot)
2026-11-20 · T-033 · review-1 · approve (0 findings above nit); e2e delegated to CI on the PR SHA (docker build has no network in the cloud container, issue #76)
2026-11-20 · T-033 · in_review · PR #75
2026-11-20 · T-033 · done · PR #75 merged (rebase via REST with SHA guard; CI 4/4 green, e2e in CI)
2026-11-20 · phase 8 · planned · T-034 InitiatePaymentIT independent of saga timing (issue #81), first task for the routine; Confluent repository order proposed as issue #82 (needs-human)
2026-11-20 · migration · exception · owner allowed git push --force-with-lease on the branches of #78, #79 and #80 only, only to rebase them onto main after each merge of the stack (one-off; AUTONOMY.md unchanged)
2026-11-20 · migration · exception · owner extended the one-off force-with-lease exception to the branch of #83, same conditions (only to rebase onto main after each merge of the stack)
2026-11-24 · T-034 · started · branch test/T-034-initiate-payment-it-saga-timing
2026-11-24 · T-034 · review-1 · approve (0 blockers, 0 majors, 1 minor)
2026-11-24 · T-034 · in_review · PR #85
2026-11-24 · T-034 · done · PR #85 merged
2026-11-24 · phase 8 · planned · UC5 → T-035..T-039 (plan PR, needs-human; ADR 0014 Proposed by agent)
2026-11-26 · T-035 · started · branch build/T-035-risk-service-skeleton; issues #87-#91 created for T-035..T-039
2026-11-26 · T-035 · blocked · B1 needs new risk-service/.../HexagonalArchitectureTest.java (protected path, not declared in the brief); draft PR, needs-human
2026-11-26 · T-035 · started · resumed after PR #92 merged without B1; B1 test + brief protected-path declaration already on branch (b4bc1ee)
2026-11-26 · T-035 · review-1 · approve (0 blockers, 0 majors, 0 minors)
2026-11-26 · T-035 · in_review · B1 follow-up on claude/confident-brown-1qklog
2026-11-27 · T-035 · done · PR #94 merged
2026-11-27 · T-036 · started · branch feat/T-036-risk-amount-rule
2026-11-27 · T-036 · review-1 · request_changes (0 blockers, 1 major, 1 minor)
2026-11-27 · T-036 · review-2 · approve (0 blockers, 0 majors, 1 minor)
2026-11-27 · T-036 · in_review · feat/T-036-risk-amount-rule
2026-11-27 · T-036 · rebased onto main (record 0006) · head 3bb7b37 · range-diff: 6/6 commits identical (=)
2026-11-28 · T-036 · done · PR #96 merged
2026-11-28 · T-037 · started · branch feat/T-037-risk-velocity-rule
2026-11-28 · T-037 · review-1 · request_changes (1 blocker, 1 major, 1 minor)
2026-11-28 · T-037 · review-2 · approve (0 blockers, 0 majors, 0 minors)
2026-11-28 · T-037 · in_review · feat/T-037-risk-velocity-rule
2026-11-28 · T-037 · done · PR #99 merged
2026-11-28 · T-038 · started · branch feat/T-038-saga-risk-step
2026-11-28 · T-038 · review-1 · approve (0 blockers, 0 majors, 0 minors)
2026-11-28 · T-038 · in_review · feat/T-038-saga-risk-step
2026-11-28 · T-038 · note · e2e stack work (risk-service Dockerfile, Redis/DB in LedgerFlowStack, CI image build) moved here from T-039 per decision 0010; T-039 keeps the rejection and approved-path smoke tests
2026-11-28 · T-038 · review-2 · approve (0 blockers, 0 majors, 0 minors) · e2e stack runs risk-service (decision 0010)
2026-11-29 · T-038 · done · PR #100 merged
2026-11-29 · T-039 · started · branch test/T-039-e2e-risk-smoke
2026-11-29 · T-039 · review-1 · approve (0 blockers, 0 majors, 0 minors)
2026-11-29 · T-039 · in_review · test/T-039-e2e-risk-smoke
2026-11-29 · T-039 · done · PR #101 merged
2026-11-29 · phase 8 · closed · notification-service descoped (decision 0013)
2026-11-29 · phase 9 · planned · UC6 → T-040..T-041
2026-11-30 · T-040 · started · branch feat/T-040-ledger-zero-sum-check
2026-11-30 · T-040 · blocked · build environment cannot resolve maven-failsafe-plugin 3.5.6 (central 404); code unverified
2026-11-30 · T-040 · unblocked · build runs again once the clone is unshallowed (tags needed by SchemaCompatibilityTest); failsafe resolves
2026-11-30 · T-040 · review-1 · request_changes (0 blockers, 2 majors, 1 minor) · fixed in 572a3c8
2026-11-30 · T-040 · review-2 · approve (0/0/0)
2026-11-30 · T-040 · in_review · PR #106
2026-11-30 · T-040 · done · PR #106 merged
2026-11-30 · T-041 · started · branch feat/T-041-stuck-payments-report
2026-11-30 · T-041 · review-1 · request_changes (0 blockers, 1 major, 2 minors) · fixed in 6733b1c
2026-11-30 · T-041 · review-2 · approve (0/0/0)
2026-11-30 · T-041 · in_review · PR #107
2026-12-01 · T-041 · done · PR #107 merged
2026-12-06 · phase 10 · planned · showcase (no use case, record 0029) → T-042..T-045
2026-12-07 · T-042 · started · build/T-042-start-full-stack (issues #115-#118 and milestone #10 created)
2026-12-07 · T-042 · review-1 · request_changes · evidence only (no Docker in VM); record 0031: draft PR, CI as round-2 evidence
2026-12-07 · T-042 · in_review · draft PR, Verdict: CHANGES
2026-12-07 · T-042 · review-2 · approve · evidence: CI check runs on head cc31a02 (record 0031)
2026-12-07 · T-042 · done · PR #119 merged
2026-12-07 · T-043 · started · docs/T-043-architecture-diagrams
2026-12-07 · T-043 · test-runner · local fail (Docker-only AvroRoundTripIT); record 0033: draft PR, CI Build and test as evidence
2026-12-07 · T-043 · in_review · draft PR, Verdict: CHANGES (evidence pending)
2026-12-07 · T-043 · review-1 · approve · evidence: CI check runs on head e769d63 (records 0031, 0033)
2026-12-08 · T-043 · done · PR #120 merged
2026-12-08 · T-044 · started · docs/T-044-built-with-agents
2026-12-08 · T-044 · test-runner · local fail (Docker-only AvroRoundTripIT); records 0031, 0033
2026-12-08 · T-044 · review-1 · request_changes · no CI evidence yet (branch unpushed)
2026-12-08 · T-044 · review-2 · approve · evidence: CI check runs on head 63075cc
2026-12-08 · T-044 · in_review · PR #121
2026-12-08 · T-044 · note · review-2 approved 63075cc on a local run of d02728d (not the reviewed SHA); merged on green CI, nothing undone; the evaluator now applies the explicit rule (record 0035)
2026-12-08 · T-044 · done · PR #121 merged
2026-12-08 · T-045 · started · docs/T-045-final-readme
2026-12-08 · T-045 · review-1 · approve · evidence: CI check runs on head
2026-12-08 · T-045 · in_review · PR #123
2026-12-08 · T-045 · done · PR #123 merged
2026-12-09 · phase-10 · done · PR #124 merged; its gate run on the head was cancelled by a stale-head label run, owner re-labelled (record 0038)
2026-12-09 · flow · done · PR #125 merged: gate concurrency keyed by head, label after the head's gate run (records 0038, 0039)
2026-12-09 · flow · note · PR #126 CI "Build and test" failed on a Maven Central 429 before compile; failed jobs re-run once (record 0043)
2026-12-09 · flow · done · PR #126 merged: gh-rest checks returns the newest run per name (records 0040, 0041, 0042)
2026-12-10 · release · note · milestone 10 closed (record 0045); tag v1.0.0 push failed (sideband disconnect), pending
2026-12-13 · release · done · tag v1.0.0 pushed by the owner at 0c9f8c8 (annotated; records 0045, 0046)
2026-12-15 · flow · note · PR #129 e2e PaymentSagaIT timeout on fca3984 (run 49511119930), green after rebase on 87adf58; unexplained, occurrence 1 (record 0054)
2026-12-15 · flow · note · PR #131 Central 429 on e584e4c (job 152446503237) and Docker image wrapper fetch (job 152449470574), green after rebase on 13d5f73; occurrence 2 (records 0055, 0056)
2026-12-15 · flow · note · PR #129 Docker image wrapper fetch failed on f6623ab (job 152461372259), green on one re-run; Central occurrence 3, CI issue #132 (record 0057)
2026-12-15 · flow · done · PRs #129 (#84), #130 (#76) and #131 (#82) merged as non-task PRs (records 0048-0057); issues #76, #82, #84 closed
