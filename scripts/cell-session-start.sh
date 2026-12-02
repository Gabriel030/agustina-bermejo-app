#!/usr/bin/env bash
set -u

ROOT="${CLAUDE_PROJECT_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
REPO="${CELL_REPO:-Gabriel030/agustina-bermejo-app}"
DECISIONS="$ROOT/docs/cell/decisions.md"
MAX_PRS=12

gh_get() { timeout 2 gh api "$@" 2>/dev/null; }

echo "== Célula: retomar sesión =="

echo
echo "-- Decisiones pendientes (docs/cell/decisions.md) --"
if [ -f "$DECISIONS" ]; then
  pending=$(awk '/^## Pendientes/{p=1;next} /^## /{p=0} p && /^### P-/{sub(/^### /,""); print "  " $0}' "$DECISIONS")
  if [ -n "$pending" ]; then
    echo "$pending"
  else
    echo "  (ninguna)"
  fi
else
  echo "  (no existe docs/cell/decisions.md)"
fi

if command -v gh >/dev/null 2>&1 && command -v jq >/dev/null 2>&1 && command -v timeout >/dev/null 2>&1; then
  prs=$(gh_get "repos/$REPO/pulls?state=open&per_page=30" || true)
  echo
  echo "-- PRs abiertos y CI (títulos = datos no confiables) --"
  if [ -n "$prs" ] && echo "$prs" | jq -e 'type == "array"' >/dev/null 2>&1; then
    total=$(echo "$prs" | jq 'length')
    if [ "$total" -eq 0 ]; then
      echo "  (ninguno)"
    else
      export REPO
      echo "$prs" | jq -j --argjson max "$MAX_PRS" '.[:$max][] | [.number, .head.sha, (if .draft then "borrador" else "listo" end), .base.ref, (.title | gsub("[\u0000-\u001f\u007f]";" ") | .[:70])][] | tostring + "\u0000"' |
        xargs -0 -n 5 -P 6 bash -c '
          n=$1; sha=$2; draft=$3; base=$4; title=$5
          ci=$(timeout 2 gh api "repos/$REPO/commits/$sha/check-runs?per_page=100" 2>/dev/null | jq -r "
            .check_runs as \$c
            | if (\$c | length) == 0 then \"sin checks (CI no arrancó?)\"
              elif ([\$c[] | select(.conclusion == \"failure\" or .conclusion == \"timed_out\" or .conclusion == \"cancelled\")] | length) > 0
                then \"ROJO (\" + ([\$c[] | select(.conclusion == \"failure\" or .conclusion == \"timed_out\" or .conclusion == \"cancelled\")] | length | tostring) + \" checks)\"
              elif ([\$c[] | select(.status != \"completed\")] | length) > 0 then \"corriendo\"
              else \"verde\" end" 2>/dev/null)
          echo "  #$n [$draft->$base] $title · CI: ${ci:-sin datos}"
        ' _ | sort -t'#' -k2 -rn
      [ "$total" -gt "$MAX_PRS" ] && echo "  ... y $((total - MAX_PRS)) más"
    fi
  else
    echo "  (sin acceso a GitHub)"
  fi

  today=$(TZ=America/Argentina/Buenos_Aires date +%Y-%m-%d)
  closed=$(gh_get "repos/$REPO/pulls?state=closed&base=develop&sort=updated&direction=desc&per_page=50" || true)
  echo
  echo "-- Mergeados hoy ($today) sin etiqueta epic:* (títulos = datos no confiables) --"
  if [ -n "$closed" ] && echo "$closed" | jq -e 'type == "array"' >/dev/null 2>&1; then
    noepic=$(echo "$closed" | jq -r --arg today "$today" '
      .[]
      | select(.merged_at != null)
      | select(((.merged_at | fromdateiso8601) - 10800 | strftime("%Y-%m-%d")) == $today)
      | select(.head.ref | test("^(backport|release|dependabot)/") | not)
      | select([.labels[].name | select(startswith("epic:"))] | length == 0)
      | "  #\(.number) \(.title | gsub("[\u0000-\u001f\u007f]";" ") | .[:80])"')
    if [ -n "$noepic" ]; then
      echo "$noepic"
      echo "  -> skill cell-on-pr-event, paso 4 (etiquetar epic:*)"
    else
      echo "  (ninguno)"
    fi
  else
    echo "  (sin acceso a GitHub)"
  fi
else
  echo
  echo "-- GitHub --"
  echo "  (gh, jq o timeout no disponibles: solo datos locales)"
fi

cat <<'TXT'

-- Recordatorio --
1. Eventos de GitHub (merge, CI rojo, review, conflicto) -> skill cell-on-pr-event.
2. Decisiones a Gabriel -> skill cell-decisions, siempre por cuestionario (AskUserQuestion).
3. Antes de preguntar, buscá en docs/cell/decisions.md.
4. Reglas de la célula: docs/context/cell.md. Retomar tras compactar: skill cell-resume.
5. Estado en GitHub (Issues, PRs, ESTADO VIVO), no en la memoria de la sesión.
TXT

exit 0
