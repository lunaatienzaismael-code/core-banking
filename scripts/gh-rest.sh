#!/usr/bin/env bash
# The only way the agent flow talks to GitHub: a closed set of subcommands over
# the REST API (`gh api`). GraphQL, and so `gh pr …` / `gh issue …`, is blocked
# in Claude Code cloud sessions. Permissions allow this wrapper, not all of
# `gh api` (AUTONOMY.md).
#
# Usage:
#   scripts/gh-rest.sh list-prs [open|closed|all]
#   scripts/gh-rest.sh pr-state <pr>
#   scripts/gh-rest.sh checks <sha>
#   scripts/gh-rest.sh gate-runs <sha>
#   scripts/gh-rest.sh list-issues [open|closed|all] [label]
#   scripts/gh-rest.sh open-pr --head <branch> --title <title> --body-file <file> [--draft] [--milestone <n>]
#   scripts/gh-rest.sh comment <issue-or-pr> --body-file <file>
#   scripts/gh-rest.sh label <issue-or-pr> <label>...
#   scripts/gh-rest.sh unlabel <issue-or-pr> <label>
#   scripts/gh-rest.sh close-issue <n> [--comment-file <file>]
#   scripts/gh-rest.sh update-pr <pr> --verdict APPROVE|CHANGES|PENDING
#   scripts/gh-rest.sh create-milestone <title>
#   scripts/gh-rest.sh close-milestone <n>
#   scripts/gh-rest.sh create-issue --title <title> --body-file <file> [--milestone <n>]
#
# Output contract (stable; consumed by /run-task, /status, check-task-sync.sh
# and state.sh): ONE compact JSON value on stdout.
#   list-prs     [{"number","title","state":"OPEN|CLOSED|MERGED","draft","head","head_sha","labels":[…]}]
#   pr-state     {"number","title","state","draft","head","head_sha","labels","body"}
#   checks       [{"name","status","conclusion"}]          # check runs of the commit:
#                newest check run per name (highest id), as GitHub's required
#                checks use; superseded runs are dropped (record 0040)
#   gate-runs    [{"id","event","status","conclusion","created_at"}]  # Autonomy gate
#                workflow runs of the commit, newest first. A run that ends in
#                startup_failure creates no check run, so `checks` cannot see it
#                (record 0024).
#   list-issues  [{"number","title","state":"OPEN|CLOSED","body","milestone","labels":[…]}]
#   open-pr      {"number","url"}
#   comment      {"id","url"}
#   label/unlabel {"number","labels":[…]}
#   create-*     {"number","url"}  (milestone: url is null)
#   close-milestone {"number","state"}
#   close-issue  {"number","state"}
#   update-pr    {"number","verdict","changed"}  # edits only the one `Verdict:` line
# Exit code: 0 on success, 2 on GitHub or usage errors, 3 when refused.
#
# Refused on purpose (exit 3): adding or removing the label `human-approved`
# (the owner's own mark, AUTONOMY.md), and any base branch other than main.
# update-pr refuses a PR that is not open, a body without exactly one
# `Verdict: APPROVE|CHANGES|PENDING` line, and APPROVE unless the head branch
# is a task branch whose latest review-N.json at the head says `approve`
# (record 0034; the gate still checks ancestry and the .agents/-only rule).
# `staff-approved` is allowed: the gate accepts it only with a staff-engineer
# record. There is no merge subcommand: merges happen through the Autonomy gate.
set -euo pipefail

die() { echo "gh-rest: $*" >&2; exit 2; }
refuse() { echo "gh-rest: refused: $*" >&2; exit 3; }
api() { gh api -H "Accept: application/vnd.github+json" "$@"; }

# Joins the NDJSON lines that `gh api --paginate --jq` prints into one array.
array() { python3 -c 'import json,sys; print(json.dumps([json.loads(l) for l in sys.stdin if l.strip()], separators=(",",":")))'; }

# Check runs, one per line with `id` -> the newest run of each name, sorted by name, without `id`.
latest_per_name() {
  python3 -c '
import json, sys
latest = {}
for line in sys.stdin:
    if line.strip():
        run = json.loads(line)
        if run["name"] not in latest or run["id"] > latest[run["name"]]["id"]:
            latest[run["name"]] = run
print(json.dumps([{k: r[k] for k in ("name", "status", "conclusion")} for r in sorted(latest.values(), key=lambda r: r["name"])], separators=(",", ":")))'
}

PR_FIELDS='{number, title, state: (if .merged_at then "MERGED" else (.state|ascii_upcase) end), draft, head: .head.ref, head_sha: .head.sha, labels: [.labels[].name]}'

guard_label() {
  local l
  for l in "$@"; do
    [[ "$l" == "human-approved" ]] && refuse "the label human-approved is set only by the owner"
  done
  return 0
}

cmd="${1:-}"; shift || true
case "$cmd" in
  list-prs)
    state="${1:-open}"
    api --paginate "repos/{owner}/{repo}/pulls?state=$state&per_page=100" --jq ".[] | $PR_FIELDS" | array
    ;;
  pr-state)
    [[ $# -eq 1 ]] || die "usage: pr-state <pr>"
    api "repos/{owner}/{repo}/pulls/$1" --jq "$PR_FIELDS + {body}" | tr -d '\n'; echo
    ;;
  checks)
    [[ $# -eq 1 ]] || die "usage: checks <sha>"
    api --paginate "repos/{owner}/{repo}/commits/$1/check-runs?per_page=100" \
      --jq '.check_runs[] | {id, name, status, conclusion}' | latest_per_name
    ;;
  gate-runs)
    [[ $# -eq 1 ]] || die "usage: gate-runs <sha>"
    api --paginate "repos/{owner}/{repo}/actions/workflows/autonomy-gate.yml/runs?head_sha=$1&per_page=100" \
      --jq '.workflow_runs[] | {id, event, status, conclusion, created_at}' | array
    ;;
  list-issues)
    state="${1:-open}"; query="state=$state&per_page=100"
    [[ -n "${2:-}" ]] && query="$query&labels=$2"
    api --paginate "repos/{owner}/{repo}/issues?$query" \
      --jq '.[] | select(.pull_request | not) | {number, title, state: (.state|ascii_upcase), body, milestone: (if .milestone then {title: .milestone.title, number: .milestone.number} else null end), labels: [.labels[].name]}' | array
    ;;
  open-pr)
    head="" title="" body="" draft=false milestone=""
    while [[ $# -gt 0 ]]; do
      case "$1" in
        --head) head="$2"; shift 2 ;;
        --title) title="$2"; shift 2 ;;
        --body-file) body="$2"; shift 2 ;;
        --draft) draft=true; shift ;;
        --milestone) milestone="$2"; shift 2 ;;
        --base) [[ "$2" == main ]] || refuse "base must be main"; shift 2 ;;
        *) die "unknown argument: $1" ;;
      esac
    done
    [[ -n "$head" && -n "$title" && -f "$body" ]] || die "open-pr needs --head, --title and --body-file"
    pr="$(api -X POST "repos/{owner}/{repo}/pulls" -f base=main -f head="$head" -f title="$title" \
      -F body=@"$body" -F draft="$draft" --jq '.number')"
    # A PR is an issue for milestones; the pulls endpoint does not take one.
    [[ -n "$milestone" ]] && api -X PATCH "repos/{owner}/{repo}/issues/$pr" -F milestone="$milestone" > /dev/null
    api "repos/{owner}/{repo}/pulls/$pr" --jq '{number, url: .html_url}'
    ;;
  comment)
    [[ $# -eq 3 && "$2" == --body-file && -f "$3" ]] || die "usage: comment <n> --body-file <file>"
    api -X POST "repos/{owner}/{repo}/issues/$1/comments" -F body=@"$3" --jq '{id, url: .html_url}'
    ;;
  label)
    [[ $# -ge 2 ]] || die "usage: label <n> <label>..."
    n="$1"; shift; guard_label "$@"
    args=(); for l in "$@"; do args+=(-f "labels[]=$l"); done
    api -X POST "repos/{owner}/{repo}/issues/$n/labels" "${args[@]}" > /dev/null
    api "repos/{owner}/{repo}/issues/$n" --jq '{number, labels: [.labels[].name]}'
    ;;
  unlabel)
    [[ $# -eq 2 ]] || die "usage: unlabel <n> <label>"
    guard_label "$2"
    label="$(python3 -c 'import sys,urllib.parse as u; print(u.quote(sys.argv[1], safe=""))' "$2")"
    # 404 = the label was not there; the result is the same.
    api -X DELETE "repos/{owner}/{repo}/issues/$1/labels/$label" > /dev/null 2>&1 || true
    api "repos/{owner}/{repo}/issues/$1" --jq '{number, labels: [.labels[].name]}'
    ;;
  create-milestone)
    [[ $# -eq 1 ]] || die "usage: create-milestone <title>"
    api -X POST "repos/{owner}/{repo}/milestones" -f title="$1" --jq '{number, url: null}'
    ;;
  close-milestone)
    [[ $# -eq 1 ]] || die "usage: close-milestone <n>"
    api -X PATCH "repos/{owner}/{repo}/milestones/$1" -f state=closed --jq '{number, state}'
    ;;
  close-issue)
    n="${1:-}"; [[ -n "$n" ]] || die "usage: close-issue <n> [--comment-file <file>]"; shift
    if [[ $# -gt 0 ]]; then
      [[ $# -eq 2 && "$1" == --comment-file && -f "$2" ]] || die "usage: close-issue <n> [--comment-file <file>]"
      api -X POST "repos/{owner}/{repo}/issues/$n/comments" -F body=@"$2" > /dev/null
    fi
    api -X PATCH "repos/{owner}/{repo}/issues/$n" -f state=closed -f state_reason=completed --jq '{number, state}'
    ;;
  update-pr)
    usage="usage: update-pr <pr> --verdict APPROVE|CHANGES|PENDING"
    [[ $# -eq 3 && "$2" == --verdict ]] || die "$usage"
    n="$1" verdict="$3"
    [[ "$verdict" =~ ^(APPROVE|CHANGES|PENDING)$ ]] || die "$usage"
    body_file="$(mktemp)"; trap 'rm -f "$body_file"' EXIT
    # Validates the PR and writes the body with only the verdict line replaced.
    # Prints "<head sha> <head branch> <changed>"; exits 3 when refused.
    read -r head_sha head_ref changed < <(api "repos/{owner}/{repo}/pulls/$n" | python3 -c '
import json, re, sys
pr, verdict, out = json.load(sys.stdin), sys.argv[1], sys.argv[2]
def refuse(msg):
    print(f"gh-rest: refused: {msg}", file=sys.stderr); print("REFUSED"); sys.exit(0)
num = pr["number"]
if pr["state"] != "open": refuse(f"PR #{num} is not open")
if pr["base"]["ref"] != "main": refuse("base must be main")
body = pr["body"] or ""
line = re.compile(r"^Verdict: (APPROVE|CHANGES|PENDING)(\r?)$", re.M)
found = line.findall(body)
if len(found) != 1: refuse(f"the body needs exactly one Verdict line, found {len(found)}")
new = line.sub(lambda m: f"Verdict: {verdict}{m.group(2)}", body)
open(out, "w").write(new)
print(pr["head"]["sha"], pr["head"]["ref"], str(new != body).lower())
' "$verdict" "$body_file") || true
    [[ "${head_sha:-}" == REFUSED ]] && exit 3
    [[ -n "${head_sha:-}" ]] || die "could not read PR #$n"
    if [[ "$verdict" == APPROVE ]]; then
      # Only the latest review at the head is checked here. Ancestry and the
      # .agents/-only rule after the reviewed SHA are the gate's (record 0034).
      [[ "$head_ref" =~ ^(feat|fix|test|build|docs|chore|refactor|ci)/(T-[0-9]+)- ]] \
        || refuse "APPROVE is only for task branches; $head_ref is not one"
      task="${BASH_REMATCH[2]}"
      latest="$(api "repos/{owner}/{repo}/contents/.agents/tasks/$task?ref=$head_sha" --jq '.[].name' 2>/dev/null \
        | sed -n 's/^review-\([0-9][0-9]*\)\.json$/\1/p' | sort -n | tail -1)"
      [[ -n "$latest" ]] || refuse "no review-N.json for $task at $head_sha"
      review_verdict="$(api "repos/{owner}/{repo}/contents/.agents/tasks/$task/review-$latest.json?ref=$head_sha" --jq '.content' \
        | python3 -c 'import base64, json, sys; print(json.loads(base64.b64decode(sys.stdin.read())).get("verdict"))')"
      [[ "$review_verdict" == approve ]] || refuse "review-$latest.json of $task at $head_sha is $review_verdict, not approve"
    fi
    [[ "$changed" == true ]] && api -X PATCH "repos/{owner}/{repo}/pulls/$n" -F body=@"$body_file" > /dev/null
    printf '{"number":%s,"verdict":"%s","changed":%s}\n' "$n" "$verdict" "$changed"
    ;;
  create-issue)
    title="" body="" milestone=""
    while [[ $# -gt 0 ]]; do
      case "$1" in
        --title) title="$2"; shift 2 ;;
        --body-file) body="$2"; shift 2 ;;
        --milestone) milestone="$2"; shift 2 ;;
        *) die "unknown argument: $1" ;;
      esac
    done
    [[ -n "$title" && -f "$body" ]] || die "create-issue needs --title and --body-file"
    args=(-f title="$title" -F body=@"$body")
    [[ -n "$milestone" ]] && args+=(-F milestone="$milestone")
    api -X POST "repos/{owner}/{repo}/issues" "${args[@]}" --jq '{number, url: .html_url}'
    ;;
  *)
    die "unknown subcommand '${cmd}'; see the header of $0"
    ;;
esac
