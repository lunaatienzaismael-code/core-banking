# 0052 — Approve PR #130: build the service images behind a TLS-intercepting proxy

- Date: 2026-12-15
- Trigger: approve-pr
- Task: none (non-task PR requested by the owner, Closes #76)
- Branch: build/docker-build-behind-proxy
- PR: #130
- Approved head: 3ae03cb68dc8a30519d333a146e3b7dc4388ff23
- Status: Approved by staff engineer

## Question

May PR #130 (`build/docker-build-behind-proxy` → `main`, head `3ae03cb`) merge?
It implements option 2 of issue #76: give `docker build` the proxy and its CA so
`scripts/e2e.sh` can build the three service images in a cloud agent session.

Verified state (2026-12-15):

- `git diff origin/main...3ae03cb`: 6 files, two commits (`60bbc82` build,
  `3ae03cb` docs), linear on top of `origin/main`.
  `ledger-service/Dockerfile`, `payment-service/Dockerfile`,
  `risk-service/Dockerfile`, `scripts/docker-proxy.sh` (new),
  `scripts/e2e.sh`, `docs/development.md`.
- Protected paths (`.agents/protected-paths.txt`): none of the six files
  matches. `scripts/` protects only `guard-paths.sh`, `verify.sh`,
  `gh-rest.sh`, `test-summary.sh`, `autonomy-gate.sh`,
  `cloud-session-start.sh`; Dockerfiles and `docs/` are not listed. No
  `## Protected paths` grant needed.
- `.dockerignore` does not exclude `scripts/`, so the new
  `COPY scripts/docker-proxy.sh scripts/` resolves in every build context.
- Check runs of `3ae03cb` at review time: "Autonomy gate", "Build and test",
  "End-to-end tests" `in_progress`, "Mutation testing" `queued`. None red.
  The PR body reports the three images built with the proxy locally (exit 0);
  the default (no-proxy) path is verified only by CI on this head.

Review points the caller asked for:

1. **Default behaviour unchanged.** Without `--secret id=proxy_ca` the mount is
   `required=false`, `/run/secrets/proxy_ca` is absent, and
   `docker-proxy.sh` is a no-op (`[ -s "$CA" ]` false). `e2e.sh` adds no build
   argument unless `HTTPS_PROXY` is a loopback URL *and* a CA file exists, so
   CI (`docker build` in `ci.yml` and `docker/build-push-action` in the e2e
   job, both without secrets) runs exactly as before. The only cache effect is
   one extra `COPY` before the dependency layer, invalidated only when the
   script changes. "Build and test" and "End-to-end tests" on this head prove
   it; they are pending.
2. **No leak into the runtime image.** Both stages are unchanged in the
   runtime part: it copies only `/workspace/extracted/lib` and the jar from the
   build stage. `HTTPS_PROXY` is one of Docker's predefined proxy build args,
   not declared with `ARG`, so it is excluded from `docker history` and from
   the cache key. The CA arrives as a BuildKit secret mount, never as a layer.
   One nuance, non-blocking: the script *copies* the CA into the build stage's
   trust store and writes `~/.m2/settings.xml` (host and port only, no
   credentials), so both persist in the build-stage layers of the local
   BuildKit cache. That stage is never exported or pushed, a CA certificate is
   public material, and the PR body's "neither is stored in an image layer"
   is true of the shipped image. Acceptable.
3. **Maven `settings.xml`.** Correct: Maven's resolver transport ignores the
   JVM `https.proxyHost`/`http.proxyHost` properties and `HTTPS_PROXY`; only
   `<proxies>` in settings is honoured. Declaring an active proxy for both
   `https` and `http` matches what Maven selects per repository scheme. The
   wrapper (`distributionType=only-script`) downloads Maven with `wget`/`curl`,
   which read the env proxy and the system trust store the script updates;
   installing the bundle via `update-ca-certificates` rather than
   `keytool -importcert` (first certificate only) is the right call. Host and
   port parsing assumes `scheme://host:port` without credentials or IPv6
   brackets; `e2e.sh` only enables the path for `http://127.0.0.1:*` and
   `http://localhost:*`, so the assumption holds where it is used.

## Options

| Option | Pros | Cons | Reversibility |
|---|---|---|---|
| Approve now, merge on green | Closes #76 with an opt-in, no-op-by-default change; local e2e becomes possible in cloud sessions; runtime image untouched | Default path still only proven by pending CI | Full: revert one PR |
| Reject: require proxy config outside the Dockerfiles (e.g. a separate build-only Dockerfile) | Production Dockerfiles stay byte-identical | Two build definitions drift; CI would not exercise what e2e builds | Full |
| Wait for CI before deciding | Decision on complete evidence | Blocks for no gain: the gate does not merge on red or pending CI anyway | n/a |

## How banks and production ledgers do it

Banks build almost universally behind TLS-inspecting egress proxies. The
standard practice is to feed the corporate CA and proxy into the **build**
only, as BuildKit secrets and predefined proxy args (never `ENV` or `COPY` of
the CA into the final stage), to configure Maven through `settings.xml`
`<proxies>` (often a mirror such as Nexus or Artifactory), and to keep the
runtime image minimal and free of build-time trust material, which supply-chain
and image-scanning controls (e.g. the DORA ICT-risk expectations on build
integrity) check. The trade-off is a small conditional step in the build stage
versus maintaining a separate internal-only Dockerfile; the conditional step
wins when it is a no-op by default and CI exercises the same file.

## Decision

Approve PR #130 at head `3ae03cb68dc8a30519d333a146e3b7dc4388ff23`.

Against the goal: no money or ledger code is touched (1); the approach is the
production practice above (2); no consistency concern (3); six small files, a
documented opt-in script, and CI exercising the unchanged default path (4);
one revert undoes it and no later phase depends on it (5); it does exactly
what #76 option 2 asked, nothing more (6). No guard is weakened: no threshold,
test, gate, path guard or evaluator change.

Checks were pending, not red, at review time. This approval covers this head
only and does not override any check: the PR merges only when "Build and test"
and "End-to-end tests" are green on `3ae03cb`. The "Autonomy gate" failing
before the `staff-approved` label is the expected pre-approval state.

## Consequences

- The caller commits this record, labels PR #130 `staff-approved` for head
  `3ae03cb`, and lets the gate merge (rebase) once the head's checks are green.
- If "Build and test" or "End-to-end tests" goes red on `3ae03cb`, this
  approval does not cover the fix: a new head needs a new `approve-pr`.
- Any new commit on the branch voids this approval (it names one head).
- Append a `flow` line to `.agents/progress.md` when the PR merges.
