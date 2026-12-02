#!/usr/bin/env bash
set -euo pipefail

source "$(dirname "${BASH_SOURCE[0]}")/epic-board.sh"

REPO="${REPO:-Gabriel030/agustina-bermejo-app}"

fetch_pulls() {
  local state="$1" since="$2" page=1 chunk
  while :; do
    chunk=$(api "repos/$REPO/pulls?state=$state&base=develop&sort=updated&direction=desc&per_page=100&page=$page")
    [ "$(jq length <<<"$chunk")" -gt 0 ] || break
    echo "$chunk"
    if [ -n "$since" ] && [ "$(jq -r --arg s "$since" '[.[] | select(.updated_at >= $s)] | length' <<<"$chunk")" -eq 0 ]; then break; fi
    page=$((page + 1))
  done
}

collect_reconcile() {
  local dir="$1" since
  mkdir -p "$dir"
  cp "$EPIC_CONFIG" "$dir/config.json"
  since="${RECONCILE_SINCE:-$(jq -r '.since' "$EPIC_CONFIG")}"
  fetch_pulls closed "$since" | jq -s --arg since "$since" '
    [ .[][] | select(.merged_at != null and .merged_at >= $since)
      | {number, title, url: .html_url, merged_at, head_ref: .head.ref, body, labels: [.labels[].name]} ]
    | unique_by(.number)' > "$dir/merged.json"
  fetch_pulls open "" | jq -s '
    [ .[][] | {number, title, url: .html_url, draft, head_ref: .head.ref, body, labels: [.labels[].name]} ]
    | unique_by(.number)' > "$dir/open.json"
  api_stream "repos/$REPO/issues?state=all&per_page=100" \
    | jq '[ .[] | select(.pull_request == null) | {number, title, url: .html_url, state, labels: [.labels[].name]} ]' > "$dir/issues.json"
}

render_reconcile() {
  local dir="$1" now="${NOW:-$(date -u +%Y-%m-%dT%H:%M:%SZ)}" since
  since="${RECONCILE_SINCE:-$(jq -r '.since' "$dir/config.json")}"
  jq -n -r --arg now "$now" --arg repo "$REPO" --arg since "$since" "$JQ_INFER"'
    def esc: gsub("\\s+"; " ") | gsub("`"; "'"'"'") | gsub("\\|"; "\\|") | "`" + . + "`";
    def table($head; $rows; $empty):
      if ($rows | length) == 0 then $empty
      else ($head | join(" | ")) as $h
        | "| \($h) |\n|" + ([$head[] | " --- |"] | join("")) + "\n" + ($rows | map("| " + join(" | ") + " |") | join("\n")) end;
    def proposal($r): if $r | startswith("label ") then $r[6:] else "—" end;
    def link($i): "[#\($i.number)](\($i.url))";
    $config[0] as $c
    | known($c) as $k
    | $issues[0] as $issues
    | ($merged[0] | map(. + {result: (. | infer_pr($c; ($issues | map({number, title, labels}))))})) as $m
    | ($open[0] | map(. + {result: (. | infer_pr($c; ($issues | map({number, title, labels}))))})) as $o
    | ($m | map(select(.result == "none" or (.result | startswith("label "))))) as $unlabeled
    | ($issues | map(select(.state == "open" and (.labels | index($c.board_label) | not)))) as $openIssues
    | ([ $m[] | . as $p | closing_numbers($p)[] | {issue: ., pr: $p} ]) as $closing
    | ([ $c.epics[] | .issues // [] | .[] ]) as $epicParents
    | ([ $m[] | . + {unknownLabels: [ .labels[] | select(ascii_downcase | startswith("epic:")) | .[5:] | ascii_upcase | select(. as $x | $k | index($x) | not) ]}
          | select(.unknownLabels | length > 0) ]) as $unknown
    | "# Conciliación de la célula",
      "",
      "_Generado: \($now) UTC · repo \($repo) · PRs mergeados a develop desde \($since)_",
      "",
      "> develop no es la rama por defecto: `Closes #N` no cierra Issues solo. Nada de esto se aplica automáticamente.",
      "",
      "## 1. PRs mergeados sin épica (\($unlabeled | length))",
      table(["PR", "Título", "Mergeado (UTC)", "Épica propuesta", "Issues"];
        [ $unlabeled | sort_by(.merged_at)[]
          | [link(.), (.title | esc), .merged_at, proposal(.result), (ref_numbers(.) | if length == 0 then "—" else map("#\(.)") | join(", ") end)] ];
        "_Todos los PRs mergeados tienen épica._"),
      "",
      "Con propuesta: \($unlabeled | map(select(.result | startswith("label "))) | length). Sin propuesta (decide el coordinador): \($unlabeled | map(select(.result == "none")) | length).",
      "",
      "## 2. Issues cerrables (su PR ya mergeó a develop)",
      table(["Issue", "Título", "PR que lo cierra", "Tipo"];
        [ $closing | group_by(.issue)[] | .[0].issue as $n
          | ($openIssues | map(select(.number == $n)) | first) as $i
          | select($i != null)
          | [link($i), ($i.title | esc), (map(.pr | "[#\(.number)](\(.url))") | unique | join(", ")),
             (if ($epicParents | index($n)) != null then "épica: revisar paquetes antes de cerrar" else "cerrar" end)] ];
        "_Ninguno._"),
      "",
      "## 3. PRs abiertos sin épica (\($o | map(select(.result == "none" or (.result | startswith("label ")))) | length))",
      table(["PR", "Título", "Borrador", "Épica propuesta"];
        [ $o[] | select(.result == "none" or (.result | startswith("label ")))
          | [link(.), (.title | esc), (if .draft then "sí" else "no" end), proposal(.result)] ];
        "_Todos los PRs abiertos tienen épica._"),
      "",
      "## 4. Épicas: Issues abiertos contra el seed",
      table(["Épica", "Paquetes hoy (seed + etiquetados)", "Con propuestas", "Issues abiertos", "Observación"];
        [ $c.epics[] | . as $e
          | ($e.id | ascii_upcase) as $id
          | ([ $m[] | select(any(.labels[]; ascii_downcase == ("epic:" + ($id | ascii_downcase)))) ] | length) as $labelled
          | ([ $m[] | select(.result == "label " + $id) ] | length) as $proposed
          | ([ $openIssues[] | select(.number as $n | ($e.issues // []) | index($n) | not)
              | select(issue_epics(.number; $c; $k; $issues; 2) | index($id)) ]) as $mine
          | (($e.done_at_seed // 0) + $labelled) as $done
          | [ ($e.id | esc), "\($done)/\($e.total // "?")" + (if $e.total_estimated then " (est.)" else "" end), "+\($proposed)",
              (if ($mine | length) == 0 then "—" else ($mine | map("#\(.number)") | join(", ")) end),
              (if $e.total != null and ($done + $proposed) >= $e.total and ($mine | length) > 0 then "completa por paquetes pero con Issues abiertos"
               elif $e.total != null and ($mine | length) > ($e.total - $done) and ($e.total - $done) >= 0 then "más Issues abiertos que paquetes pendientes"
               elif $e.total == null and ($mine | length) > 0 then "sin total en el seed"
               else "—" end) ] ];
        "_Sin épicas en el catálogo._"),
      "",
      "## 5. Etiquetas epic:* desconocidas (\($unknown | length))",
      table(["PR", "Título", "Etiqueta"];
        [ $unknown[] | [link(.), (.title | esc), (.unknownLabels | map("epic:" + . | esc) | join(", "))] ];
        "_Ninguna._"),
      "",
      "## 6. Comandos propuestos (no se ejecutan)",
      "",
      "```",
      ( [ $unlabeled[] | select(.result | startswith("label "))
          | "gh api repos/\($repo)/issues/\(.number)/labels -f \u0027labels[]=epic:\(proposal(.result))\u0027" ]
        + [ $closing | group_by(.issue)[] | .[0].issue as $n
            | select(([ $openIssues[] | select(.number == $n) ] | length) > 0 and (($epicParents | index($n)) == null))
            | "gh api -X PATCH repos/\($repo)/issues/\($n) -f state=closed -f state_reason=completed" ]
        | if length == 0 then ["# nada que aplicar"] else . end | .[] ),
      "```"
  ' --slurpfile config "$dir/config.json" --slurpfile merged "$dir/merged.json" \
    --slurpfile open "$dir/open.json" --slurpfile issues "$dir/issues.json"
}

main() {
  local cmd="${1:-report}" dir="${2:-$(mktemp -d)}"
  case "$cmd" in
    collect) collect_reconcile "$dir" ;;
    render) render_reconcile "$dir" ;;
    report) collect_reconcile "$dir"; render_reconcile "$dir" ;;
    *) echo "uso: cell-reconcile.sh collect|render|report [dir]" >&2; exit 2 ;;
  esac
}

if [ "${BASH_SOURCE[0]}" = "$0" ]; then
  main "$@"
fi
