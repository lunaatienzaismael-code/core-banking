# Development environments

How to get the build green on a developer machine and in a Claude Code cloud
session. Commands are in [`CLAUDE.md`](../CLAUDE.md); the agent flow is in
[`AUTONOMY.md`](../AUTONOMY.md).

## Local (macOS, Rancher Desktop)

- Integration tests need Docker running: `rdctl start`.
- Testcontainers with Rancher Desktop needs
  `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock` (Ryuk). Set it
  in your shell or in `.claude/settings.local.json` under `env`.
- If the VM shows "Broken" ("vz driver is running but host agent is not"),
  delete the stale `lima/0/vz.pid` under
  `~/Library/Application Support/rancher-desktop/`, then
  `rdctl shutdown && rdctl start`.
- `scripts/e2e.sh` has stalled locally while `docker build` ran
  `dependency:go-offline`. CI is the reference for the e2e suite.
- zsh does not word-split `$var` in `for` loops; pass explicit arguments.

## Cloud session (Claude Code on the web)

Found in the T-033 pilot (`.agents/tasks/T-033/pilot.md`). Each item broke the
build until it was fixed:

| Symptom | Cause | Fix |
|---------|-------|-----|
| `Could not transfer artifact io.confluent:… packages.confluent.io` | Host not on the default allowlist | Environment network: allow `packages.confluent.io` |
| `packages.confluent.io: Name or service not known` | Maven's resolver ignores the JVM proxy properties in `JAVA_TOOL_OPTIONS`; only the proxy resolves DNS | Generate `~/.m2/settings.xml` with a `<proxy>` from `HTTPS_PROXY` at session start (the port changes) |
| `SchemaCompatibilityTest`: `No release tag found` | The cloud clone has no tags | `git fetch --tags origin` |
| `Could not find a valid Docker environment` | `dockerd` is not running | Start `dockerd` |
| `429 Too Many Requests` from Docker Hub | Anonymous pulls from a shared egress IP | Registry mirror `mirror.gcr.io` in `/etc/docker/daemon.json` |
| `docker build` cannot download Maven | The build container gets neither the proxy nor its CA | `scripts/e2e.sh` builds on the host network and passes the proxy and its CA (`PROXY_CA_FILE`, default `SSL_CERT_FILE`) as a build arg and secret; `scripts/docker-proxy.sh` uses them |
| `git push` → `403 … Claude doesn't have GitHub access` | Claude GitHub App not installed on the repository | Install the App on the repository |
| `gh pr …`, `gh issue …`: `GitHub GraphQL is not available` | The GitHub proxy blocks GraphQL | Use `gh api` with REST endpoints |

Rows 2–5 are handled per session by the `SessionStart` hook
`scripts/cloud-session-start.sh`. It acts only when `CLAUDE_CODE_REMOTE` is
`true` (set in cloud sessions, never in the local CLI), so it never touches a
local `~/.m2/settings.xml` or Docker. It cannot be the environment's setup
script, because that script is cached as a filesystem snapshot: the proxy port
changes between sessions and `dockerd` would not be running. Row 1 is an
environment network setting. With these fixes, `./mvnw verify` passed in the
VM (446 tests, T-033 pilot).

## Cloud environment and routine (configured by the owner)

- Environment `ledgerflow`: network **Limited** with "Allow package
  managers" plus `packages.confluent.io`; `BASH_DEFAULT_TIMEOUT_MS=600000`,
  `BASH_MAX_TIMEOUT_MS=1800000`. No setup script is needed: the session hook
  does the per-session work.
- Routine "LedgerFlow run-task": repository `core-banking`, environment
  `ledgerflow`, prompt
  `Run /run-task and follow AUTONOMY.md. You may push the flow branches
  /run-task names (feat/, fix/, test/, build/, docs/, chore/, refactor/,
  ci/), never main. Do not create or push a claude/… branch; this overrides
  the session's default branch.` (record 0020),
  schedule trigger only, `7 9,20 * * *` in Europe/Madrid. The GitHub trigger
  `pull_request.closed` comes later (`.agents/autonomy-migration.md`, 3.8).
- Labels the flow uses: `needs-human`, `agent:running` and `human-approved`
  (the last one is only ever set by the owner).

## GitHub Actions policy for the Autonomy gate (configured by the owner)

The gate runs on `pull_request_target` so that the base branch's workflow
judges each PR. Since 2026-12-02 GitHub blocks that event on public
repositories unless an Actions policy allows it ([record
0024](../.agents/decisions/0024-gate-pull-request-target-policy.md)).

- Policy 25002, "Allow pull_request_target for the Autonomy gate" (Settings →
  Actions → Policies): enforcement **active**, workflow path include
  `.github/workflows/autonomy-gate.yml`, exclude empty, rule "restrict
  events" allowing `pull_request_target`. CI (`pull_request`) is not affected.
- Renaming `autonomy-gate.yml` requires updating the policy's workflow path.
- Recreate it with `gh api -X POST -H "X-GitHub-Api-Version: 2026-03-10"
  repos/{owner}/{repo}/actions/policies --input <file>`, where the file holds
  the fields above (`conditions.workflow_path`, rule `restrict_action_events`).
  Only the owner does this: it is a security setting.

**Symptom:** a PR with approval stays `BLOCKED` with no auto-merge; the
gate's runs end in `startup_failure` with the annotation "GitHub restricts
`pull_request_target` on public repositories by default". No check run is
created, so `gh-rest.sh checks` does not show it; `gh-rest.sh gate-runs <sha>`
does, and `/run-task` stops with `gate-startup-failure`.

**Recovery:** the owner fixes the policy, then closes and reopens each blocked
PR (a failed `startup_failure` run cannot be re-run). The gate runs again and
arms auto-merge.
