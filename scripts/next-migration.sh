#!/usr/bin/env bash
set -euo pipefail

ROOT="${NEXT_MIGRATION_ROOT:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
MIGRATION_DIR="backend/src/main/resources/db/migration/"
REFS=(origin/develop origin/master)
ISSUE="${MIGRATION_RESERVATIONS_ISSUE:-2535}"

usage() {
  echo "Uso: scripts/next-migration.sh [--check <n> | --reserve <descripción> | --verify | --hook]" >&2
  exit 2
}

current_branch() {
  if [[ -n "${MIGRATION_BRANCH:-}" ]]; then
    printf '%s\n' "$MIGRATION_BRANCH"
  else
    git -C "$ROOT" rev-parse --abbrev-ref HEAD
  fi
}

reservations() {
  local bodies
  if [[ -n "${MIGRATION_RESERVATIONS_FILE:-}" ]]; then
    bodies="$(cat "$MIGRATION_RESERVATIONS_FILE")"
  else
    bodies="$(cd "$ROOT" && gh api --paginate "repos/{owner}/{repo}/issues/$ISSUE/comments" \
      --jq '.[] | select(.author_association == "OWNER" or .author_association == "MEMBER" or .author_association == "COLLABORATOR") | .body')" || return 1
  fi
  printf '%s\n' "$bodies" | tr -d '\r' | sed -nE 's/^RESERVA V([0-9]+) rama:([^ ]+).*$/\1 \2/p'
}

reservation_owner() {
  awk -v n="$2" '$1 == n { print $2; exit }' <<<"$1"
}

merged_max() {
  local ref
  for ref in "${REFS[@]}"; do
    git -C "$ROOT" ls-tree -r --name-only "$ref" "$MIGRATION_DIR" 2>/dev/null
  done | sed -nE 's|.*/V0*([0-9]+)__.*\.sql$|\1|p' | sort -n | tail -1
}

reserve() {
  local description="$1" branch taken max number
  branch="$(current_branch)"
  if [[ "$branch" == "HEAD" || "$branch" == "develop" || "$branch" == "master" ]]; then
    echo "Creá primero tu rama: la reserva queda a nombre de la rama." >&2
    exit 1
  fi
  git -C "$ROOT" fetch -q origin develop master || true
  while true; do
    taken="$(reservations)" || { echo "No se pudo leer el issue #$ISSUE." >&2; exit 3; }
    max="$( { merged_max; awk '{ print $1 }' <<<"$taken"; } | sort -n | tail -1)"
    number=$((${max:-0} + 1))
    (cd "$ROOT" && gh issue comment "$ISSUE" --body "RESERVA V$number rama:$branch
$description" >/dev/null)
    taken="$(reservations)"
    if [[ "$(reservation_owner "$taken" "$number")" == "$branch" ]]; then
      echo "$number"
      return
    fi
  done
}

new_migration_numbers() {
  local base
  base="$(git -C "$ROOT" merge-base HEAD origin/develop)"
  {
    git -C "$ROOT" diff --name-only --diff-filter=AR "$base" -- "$MIGRATION_DIR"
    git -C "$ROOT" ls-files --others --exclude-standard -- "$MIGRATION_DIR"
  } | sed -nE 's|.*/V0*([0-9]+)__.*\.sql$|\1|p' | sort -un
}

require_reserved() {
  local number="$1" branch="$2" taken="$3" owner
  owner="$(reservation_owner "$taken" "$number")"
  if [[ "$owner" != "$branch" ]]; then
    if [[ -n "$owner" ]]; then
      echo "V$number está reservada por la rama $owner." >&2
    else
      echo "V$number no está reservada." >&2
    fi
    echo "Reservá con: scripts/next-migration.sh --reserve \"<épica y para qué>\" (línea en el issue #$ISSUE: RESERVA V<n> rama:$branch)" >&2
    return 1
  fi
}

verify() {
  local numbers number branch taken max failed=0
  numbers="$(new_migration_numbers)"
  [[ -n "$numbers" ]] || return 0
  branch="$(current_branch)"
  taken="$(reservations)" || { echo "No se pudo leer el issue #$ISSUE." >&2; return 3; }
  max="$(git -C "$ROOT" ls-tree -r --name-only origin/develop "$MIGRATION_DIR" \
    | sed -nE 's|.*/V0*([0-9]+)__.*\.sql$|\1|p' | sort -n | tail -1)"
  for number in $numbers; do
    if [[ "$number" -le "${max:-0}" ]]; then
      echo "V$number no es mayor que V$max, la última de develop: hay que renumerarla." >&2
      failed=1
    fi
    require_reserved "$number" "$branch" "$taken" || failed=1
  done
  return $failed
}

hook() {
  local input file command directory number taken status
  input="$(cat)"
  file="$(jq -r '.tool_input.file_path // empty' <<<"$input")"
  command="$(jq -r '.tool_input.command // empty' <<<"$input")"
  if [[ -n "$file" ]]; then
    [[ "$file" =~ /db/migration/V0*([0-9]+)__[^/]*\.sql$ ]] || return 0
    number="${BASH_REMATCH[1]}"
    [[ -e "$file" ]] && return 0
    directory="$(dirname "$file")"
    ROOT="$(git -C "$directory" rev-parse --show-toplevel 2>/dev/null)" || return 0
    taken="$(reservations 2>/dev/null)" || return 0
    require_reserved "$number" "$(current_branch)" "$taken" || return 2
    return 0
  fi
  grep -qE 'git push|gh pr create' <<<"$command" || return 0
  directory="$(jq -r '.cwd // empty' <<<"$input")"
  ROOT="$(git -C "${directory:-.}" rev-parse --show-toplevel 2>/dev/null)" || return 0
  status=0
  verify || status=$?
  [[ $status -eq 1 ]] && return 2
  return 0
}

check_number=""
case "${1:-}" in
  "") ;;
  --reserve)
    [[ $# -eq 2 ]] || usage
    reserve "$2"
    exit 0
    ;;
  --verify)
    status=0
    verify || status=$?
    exit $status
    ;;
  --hook)
    status=0
    hook || status=$?
    exit $status
    ;;
  --check)
    [[ $# -eq 2 && "$2" =~ ^[0-9]+$ ]] || usage
    check_number=$((10#$2))
    ;;
  *) usage ;;
esac

list_numbers() {
  git -C "$ROOT" ls-tree -r --name-only "$1" "$MIGRATION_DIR" \
    | sed -nE 's|.*/V([0-9]+)__.*\.sql$|\1|p' \
    | sed -E 's/^0+([0-9])/\1/'
}

max=0
available_refs=()
all_numbers=""

for ref in "${REFS[@]}"; do
  if ! git -C "$ROOT" rev-parse --verify -q "${ref}^{commit}" >/dev/null; then
    echo "Aviso: la referencia $ref no existe, se calcula solo con la otra." >&2
    continue
  fi
  available_refs+=("$ref")
  numbers="$(list_numbers "$ref")"
  duplicates="$(printf '%s\n' "$numbers" | grep -v '^$' | sort -n | uniq -d || true)"
  if [[ -n "$duplicates" ]]; then
    for n in $duplicates; do
      echo "Aviso: número de migración V$n duplicado dentro de $ref." >&2
    done
  fi
  all_numbers+="$numbers"$'\n'
  ref_max="$(printf '%s\n' "$numbers" | grep -v '^$' | sort -n | tail -1 || true)"
  if [[ -n "$ref_max" && "$ref_max" -gt "$max" ]]; then
    max="$ref_max"
  fi
done

if [[ ${#available_refs[@]} -eq 0 ]]; then
  echo "Error: no existe ninguna de las referencias ${REFS[*]}." >&2
  exit 3
fi

next=$((max + 1))

tracked_paths=""
for ref in "${available_refs[@]}"; do
  tracked_paths+="$(git -C "$ROOT" ls-tree -r --name-only "$ref" "$MIGRATION_DIR")"$'\n'
done

if [[ -d "$ROOT/$MIGRATION_DIR" ]]; then
  for file in "$ROOT/$MIGRATION_DIR"V[0-9]*__*.sql; do
    [[ -e "$file" ]] || continue
    relative="$MIGRATION_DIR$(basename "$file")"
    number="$(basename "$file" | sed -E 's/^V0*([0-9]+)__.*/\1/')"
    if grep -qxF "$relative" <<<"$tracked_paths"; then
      continue
    fi
    if grep -qx "$number" <<<"$all_numbers"; then
      echo "Aviso: migración duplicada en el árbol de trabajo: $(basename "$file") usa V$number, que ya existe en ${available_refs[*]}." >&2
    fi
  done
fi

if [[ -z "$check_number" ]]; then
  echo "$next"
  exit 0
fi

if grep -qx "$check_number" <<<"$all_numbers"; then
  echo "V$check_number ya existe en ${available_refs[*]}. El próximo libre es V$next." >&2
  exit 1
fi

if [[ "$check_number" -ne "$next" ]]; then
  echo "V$check_number no es el próximo número: se esperaba V$next (máximo actual V$max + 1)." >&2
  exit 1
fi

echo "V$check_number es el próximo número libre."
exit 0
