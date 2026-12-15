# 0053 — Approve PR #131: root POM resolves from Maven Central before Confluent (issue #82)

- Date: 2026-12-15
- Trigger: approve-pr
- Task: none (issue #82, non-task PR per records 0048 and 0049)
- Branch: build/central-before-confluent
- PR: #131
- Approved head: 0404a1cb2c2925862b18bbd7912acbc0bcb234ef
- Status: Approved by staff engineer

## Question

Does PR #131 (head `0404a1c`, `Closes #82`) match record 0049, with checks of
the head green or pending, and nothing in it weakening a guard?

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| **A. Approve** | Diff is exactly the scope of record 0049; measurement meets its acceptance; checks pending, none red | Attribution evidence for Central artifacts is inferred, not quoted from `_remote.repositories` | High: one POM block, revert is one commit |
| B. Reject until the PR body quotes `_remote.repositories` lines | Literal compliance with every evidence bullet of 0049 | Another push and CI cycle for evidence that does not change the head and that Maven's ordering already determines | High |

## How banks and production ledgers do it

Bank build pipelines resolve through a repository manager (Nexus,
Artifactory) with routing rules: public groups come only from Central, each
third-party group only from its vendor repository. That is supply-chain
integrity first (dependency-confusion defence), speed second. Without a
repository manager, the Maven 3 lever is order: a POM `<repository>` with id
`central` overrides the super-POM's Central and, declared first, is tried
first. Change review in such shops accepts a one-block build change on the
diff plus a before/after measurement and a green pipeline, which is what this
PR provides.

## Decision

**Approve (option A).**

Review of `git diff origin/main...0404a1c` (two commits, two files):

- `ac0bd3b chore(agents)`: adds record 0049, which declares `pom.xml` as the
  branch's only protected path. Consistent with record 0048.
- `0404a1c build: resolve from Maven Central before the Confluent repository`:
  `pom.xml` adds one `<repository>` with id `central`, URL
  `https://repo.maven.apache.org/maven2`, releases enabled, snapshots
  disabled, as the first entry of `<repositories>`, with a comment saying why
  it is first. The Confluent entry and its comment are unchanged.
  `<pluginRepositories>`, dependencies, versions, Dockerfiles and other POMs
  are untouched. This is exactly scope items 1 and 2 of record 0049.
- No guard is weakened: no threshold, test, gate, path guard or evaluator
  change. Money invariants (goal 1) are untouched; no data of any kind is
  involved.

Measurement evidence (PR body) against record 0049's acceptance:

- `./mvnw -B -q dependency:go-offline`, fresh `-Dmaven.repo.local` per run,
  3 alternated runs each: `origin/main` 203.7 / 207.7 / 210.1 s (median
  207.7 s), branch 78.4 / 76.9 / 80.5 s (median 78.4 s). The spread within
  each side is about 3 % and the gap is about 2.6x, far above noise: no
  regression, a clear gain.
- Settings disclosed: `~/.m2/settings.xml` declares only the proxy, no
  `mirrorOf` mirror, so the POM order is what was measured.
- All six runs exit 0. Since `io.confluent` artifacts exist only on
  Confluent's repository, a successful `go-offline` proves they still resolve
  from Confluent. That Central artifacts resolve from `central` follows from
  Maven's declared-order resolution and is corroborated by the timing gap. The
  PR body does not quote `_remote.repositories` lines as record 0049 asked;
  I accept the inference as sufficient for approval, and the caller adds the
  quote to the PR body (see Consequences), which does not change the head.
- The "Decisions" section lists only record 0049; record 0048 should also be
  listed, per 0048's Consequences. Body-only fix.

Checks on `0404a1c` (`scripts/gh-rest.sh checks`): Autonomy gate, Build and
test, End-to-end tests and Mutation testing are all `in_progress`; none is
red. Docker image and Stack smoke test `need: build` and will appear after
Build and test. The approval stands on pending checks; the merge still
requires every check of the final head green, and the Autonomy gate is
expected to fail until the `staff-approved` label is applied.

## Consequences

- Commit this record on `build/central-before-confluent` in a
  `chore(agents)` commit, push, wait for the gate run on the new head (record
  0038), then add `staff-approved`. The new head differs from the approved
  head only by this record under `.agents/decisions/`.
- Before adding the label, edit the PR body: list record 0048 under
  "Decisions", and add one `_remote.repositories` line (or the equivalent
  build-log line) showing a Central artifact attributed to `central` and an
  `io.confluent` artifact attributed to `confluent`.
- If any check of the final head goes red (other than the pre-label Autonomy
  gate), this approval does not cover it: ask again with `ci-red`.
- After the merge: bookkeeping per record 0048 (one `progress.md` line,
  `STATE.md` regenerated on the next branch). No tag, no ADR.
