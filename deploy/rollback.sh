#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$script_dir/.." && pwd)"
# shellcheck source=deploy/deploy-common.sh
. "$script_dir/deploy-common.sh"

usage() {
  cat <<'USAGE'
Uso: deploy/rollback.sh <tag-anterior> [--restore <copia.dump>] [--env-file deploy/.env] [--yes] [--dry-run]

Sin --restore: vuelve solo el código a la imagen del tag anterior, sin reconstruir (las imágenes
de cada versión siguen en el servidor).
Con --restore: además restaura la copia de la base (se pierde lo cargado desde esa copia) y pide
confirmación explícita; hay que escribir RESTAURAR salvo que se pase --yes.
USAGE
}

tag=""
restore_file=""
while [ $# -gt 0 ]; do
  case "$1" in
    --restore) [ $# -ge 2 ] || die "--restore necesita la ruta de la copia"; restore_file="$2"; shift ;;
    --env-file) [ $# -ge 2 ] || die "--env-file necesita un valor"; ENV_FILE="$2"; shift ;;
    --yes) ASSUME_YES=true ;;
    --dry-run) DRY_RUN=true ;;
    -h|--help) usage; exit 0 ;;
    -*) echo "Opción desconocida: $1" >&2; usage >&2; exit 2 ;;
    *) [ -z "$tag" ] || { usage >&2; exit 2; }; tag="$1" ;;
  esac
  shift
done
[ -n "$tag" ] || { usage >&2; exit 2; }

cd "$repo_root"

say "== Prechequeos =="
check_docker
check_env_file
git rev-parse -q --verify "refs/tags/${tag}^{commit}" >/dev/null || die "El tag $tag no existe en git."
check_clean_tree
if [ -n "$restore_file" ]; then
  [ -f "$restore_file" ] || die "No existe la copia $restore_file."
  [ -s "$restore_file" ] || die "La copia $restore_file está vacía."
fi
if [ "$DRY_RUN" = false ]; then
  for service in backend frontend; do
    image="agustina-bermejo-$service:$tag"
    docker image inspect "$image" >/dev/null 2>&1 \
      || die "No existe la imagen $image (¿se podó?). Reconstruirla con 'git checkout $tag' y 'docker compose build', o usar deploy/deploy.sh $tag."
  done
fi

if [ -n "$restore_file" ]; then
  warn "Se va a BORRAR la base actual y restaurar $restore_file: se pierde todo lo cargado desde esa copia."
  confirm "Para continuar escribí RESTAURAR" RESTAURAR || die "Restauración cancelada; no se tocó nada."
  say "== Restauración de la base =="
  run_step compose stop caddy backend
  run_step compose exec -T postgres sh -c 'dropdb -U "$POSTGRES_USER" --force "$POSTGRES_DB" && createdb -U "$POSTGRES_USER" "$POSTGRES_DB"'
  if [ "$DRY_RUN" = true ]; then
    echo "[dry-run] pg_restore --no-owner de $restore_file"
  else
    compose exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --no-owner' < "$restore_file"
  fi
fi

say "== Vuelta del código a $tag =="
switch_to_version "refs/tags/$tag" "$tag"
if [ "$DRY_RUN" = false ]; then
  wait_until_healthy || die "Se volvió a $tag pero los servicios no quedaron sanos: mirar 'docker compose logs --tail=100 backend caddy'."
fi
say "Listo: corre $tag. Verificar con deploy/smoke.sh (runbook, «Prueba posterior al despliegue»)."
