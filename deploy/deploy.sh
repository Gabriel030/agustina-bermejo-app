#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$script_dir/.." && pwd)"
# shellcheck source=deploy/deploy-common.sh
. "$script_dir/deploy-common.sh"

usage() {
  cat <<'USAGE'
Uso: deploy/deploy.sh <tag> [--env-file deploy/.env] [--yes] [--dry-run]

Despliega el tag indicado en ESTE servidor (se corre en el servidor, desde el checkout del repo).
Variables:
  BACKUP_DIR              obligatoria: directorio existente, fuera del volumen de Docker
  SMOKE_BASE_URL          URL pública para la prueba posterior (por defecto https://<SITE_ADDRESS>)
  DEPLOY_MIN_FREE_MB      espacio libre mínimo en BACKUP_DIR (por defecto 2048)
  DEPLOY_HEALTH_TIMEOUT   segundos de espera a que los servicios estén sanos (por defecto 300)
Pasos: prechequeos, copia de la base, diagnóstico previo a las migraciones, checkout y build,
arranque, espera a healthy y deploy/smoke.sh --require-migrations. Si falla antes de que corran
migraciones vuelve solo a la versión anterior; si ya corrieron, imprime los pasos de restauración.
USAGE
}

tag=""
while [ $# -gt 0 ]; do
  case "$1" in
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

phase="prechecks"
previous_ref=""
previous_version=""
version_before=""
backup_file=""
umask 077

recover() {
  local rc="$1"
  case "$phase" in
    switching|starting|verifying) ;;
    *) return 0 ;;
  esac
  echo >&2
  echo "FALLÓ el despliegue de $tag (etapa: $phase)." >&2
  if [ "$phase" != "switching" ]; then
    local current=""
    if [ -n "$version_before" ] && current="$(read_db_version)" && [ "$current" = "$version_before" ]; then
      :
    else
      print_restore_steps "$backup_file" "$previous_version"
      return 0
    fi
  fi
  if [ -z "$previous_version" ]; then
    warn "No se conoce la versión anterior: no se puede volver sola. Seguir la sección «Rollback» del runbook."
    return 0
  fi
  say "Las migraciones no corrieron: se vuelve solo el código a $previous_version, sin reconstruir." >&2
  if switch_to_version "$previous_ref" "$previous_version" >&2; then
    say "Se volvió a $previous_version. La base no se tocó (copia en $backup_file)." >&2
  else
    warn "El rollback automático también falló. Seguir la sección «Rollback» del runbook; copia en $backup_file."
  fi
  return "$rc"
}

on_exit() {
  local rc=$?
  trap - EXIT
  if [ "$rc" -ne 0 ]; then
    recover "$rc" || true
  fi
  exit "$rc"
}
trap on_exit EXIT

say "== 1/6 Prechequeos =="
check_docker
check_env_file
check_backup_dir
check_free_disk
git rev-parse --git-dir >/dev/null 2>&1 || die "No es un checkout de git."
if [ "$DRY_RUN" = true ]; then
  echo "[dry-run] git fetch --tags"
else
  git fetch --tags --quiet || die "No se pudieron traer los tags de git (git fetch --tags)."
fi
git rev-parse -q --verify "refs/tags/${tag}^{commit}" >/dev/null || die "El tag $tag no existe en git."
check_clean_tree
env_version="$(read_env_value APP_VERSION)"
if [ "$env_version" != "$tag" ]; then
  die "APP_VERSION en $ENV_FILE es '${env_version:-<vacío>}' y se despliega $tag. Poner APP_VERSION=$tag en $ENV_FILE y repetir."
fi

say "== 2/6 Versión actual (para poder volver) =="
previous_ref="$(git symbolic-ref -q --short HEAD || git rev-parse HEAD)"
backend_cid="$(compose ps -q backend 2>/dev/null || true)"
if [ -n "$backend_cid" ]; then
  previous_image="$(docker inspect --format '{{.Config.Image}}' "$backend_cid" 2>/dev/null || true)"
  previous_version="${previous_image##*:}"
fi
if [ -z "$previous_version" ] || [ "$previous_version" = "$previous_image" ]; then
  previous_version="$(git describe --tags --exact-match 2>/dev/null || true)"
fi
say "Versión actual: ${previous_version:-desconocida} (ref de git: $previous_ref)"
if [ "$DRY_RUN" = false ]; then
  version_before="$(read_db_version)" || die "No se pudo leer la versión de Flyway de la base viva (¿está arriba postgres?)."
  say "Versión de Flyway en la base: V$version_before"
fi

say "== 3/6 Copia de la base =="
timestamp="$(date +%Y%m%d-%H%M%S)"
backup_file="$BACKUP_DIR/pre-deploy-${timestamp}-to-${tag}.dump"
if [ "$DRY_RUN" = true ]; then
  echo "[dry-run] pg_dump -Fc de la base viva hacia $backup_file y verificación de que no esté vacío"
else
  compose exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' > "$backup_file.partial" \
    || { rm -f "$backup_file.partial"; die "Falló pg_dump: no se despliega sin copia."; }
  if [ ! -s "$backup_file.partial" ]; then
    rm -f "$backup_file.partial"
    die "La copia de la base salió vacía: no se despliega sin copia."
  fi
  compose exec -T postgres pg_restore -l < "$backup_file.partial" >/dev/null \
    || { rm -f "$backup_file.partial"; die "La copia no es legible por pg_restore: no se despliega sin copia."; }
  mv "$backup_file.partial" "$backup_file"
  say "Copia guardada en $backup_file ($(wc -c < "$backup_file") bytes)"
fi

say "== 4/6 Migraciones pendientes y diagnóstico previo =="
checks_output="$backup_file.pre-migration-checks.txt"
pending=""
if [ "$DRY_RUN" = false ]; then
  while IFS= read -r path; do
    file="${path##*/}"
    number="${file#V}"
    number="${number%%__*}"
    if [[ "$number" =~ ^[0-9]+$ ]] && [ "$number" -gt "$version_before" ]; then
      pending="$pending $file"
    fi
  done < <(git ls-tree -r --name-only "refs/tags/$tag" -- "$MIGRATIONS_PATH" | sort -V)
fi
if [ "$DRY_RUN" = true ]; then
  echo "[dry-run] listar las migraciones del tag $tag con versión mayor a la de la base"
  echo "[dry-run] correr $CHECKS_PATH (del tag) contra la base viva en solo lectura y guardar la salida en $checks_output"
elif [ -z "$pending" ]; then
  say "El tag $tag no trae migraciones nuevas."
else
  say "Migraciones nuevas que correrán al arrancar:"
  for file in $pending; do say "  - $file"; done
  git show "refs/tags/$tag:$CHECKS_PATH" \
    | compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -X -q' > "$checks_output" 2>&1 \
    || warn "El diagnóstico previo terminó con error; revisar $checks_output."
  say "Salida del diagnóstico guardada en $checks_output (guardarla antes del release; V528 es IRREVERSIBLE)."
  if grep -qE 'ABORTA|DESCARTA|BORRA|IRREVERSIBLE' "$checks_output"; then
    warn "El release trae migraciones destructivas o irreversibles (ver $checks_output)."
    confirm "Revisaste el diagnóstico y querés continuar? Escribí 's'" s || die "Despliegue cancelado antes de tocar nada."
  fi
fi

say "== 5/6 Cambio de versión =="
phase="switching"
run_step git checkout --quiet "refs/tags/$tag"
git_sha="$(git rev-parse --short HEAD)"
build_time="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
APP_VERSION="$tag" GIT_SHA="$git_sha" BUILD_TIME="$build_time" run_step compose build
phase="starting"
APP_VERSION="$tag" GIT_SHA="$git_sha" BUILD_TIME="$build_time" run_step compose up -d --no-build
if [ "$DRY_RUN" = true ]; then
  echo "[dry-run] esperar a que postgres, backend y caddy estén sanos (timeout ${DEPLOY_HEALTH_TIMEOUT:-300}s)"
else
  wait_until_healthy || die "Los servicios no quedaron sanos a tiempo."
fi

say "== 6/6 Prueba posterior al despliegue =="
phase="verifying"
smoke_url="${SMOKE_BASE_URL:-}"
if [ -z "$smoke_url" ]; then
  site="$(read_env_value SITE_ADDRESS)"
  case "$site" in
    "") die "Falta SITE_ADDRESS en $ENV_FILE o SMOKE_BASE_URL para la prueba posterior." ;;
    :*) smoke_url="http://localhost$site" ;;
    http://*|https://*) smoke_url="$site" ;;
    *) smoke_url="https://$site" ;;
  esac
fi
smoke_cmd="${DEPLOY_SMOKE_CMD:-$script_dir/smoke.sh}"
SMOKE_DB_VERSION_CMD="$(db_version_command)"
export SMOKE_DB_VERSION_CMD
run_step "$smoke_cmd" --require-migrations "$smoke_url"

phase="done"
say
say "Despliegue de $tag terminado. Copia previa: ${backup_file}"
say "Podar imágenes viejas a mano conservando las 3 últimas versiones (runbook, «Actualizar a una versión nueva», paso 7)."
