#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$script_dir/.." && pwd)"
# shellcheck source=deploy/deploy-common.sh
. "$script_dir/deploy-common.sh"

usage() {
  cat <<'USAGE'
Uso: deploy/deploy.sh <tag-o-sha> [--env-file deploy/.env] [--accept-destructive] [--yes] [--dry-run]

Despliega el tag (o el SHA de un commit, de 7 a 40 caracteres hexadecimales) en ESTE servidor; APP_VERSION en el .env debe ser igual al valor pasado (se corre en el servidor, desde el checkout del repo).
Variables:
  BACKUP_DIR              obligatoria: directorio existente, fuera del volumen de Docker
  SMOKE_BASE_URL          URL pública para la prueba posterior (por defecto https://<SITE_ADDRESS>)
  DEPLOY_MIN_FREE_MB      espacio libre mínimo en BACKUP_DIR (por defecto 2048)
  DEPLOY_HEALTH_TIMEOUT   segundos de espera a que los servicios estén sanos (por defecto 300)
Opciones:
  --accept-destructive    acepta sin preguntar el diagnóstico con migraciones destructivas, ilegible
                          o con errores (sin esta opción siempre se pide confirmación a mano)
  --yes                   no pregunta lo que no es destructivo; NO acepta lo destructivo
  --dry-run               imprime lo que haría y no cambia nada
Modo mantenimiento: lo prende al empezar (si el operador ya lo había prendido lo respeta y no lo
apaga), lo apaga solo si todo terminó bien con la prueba posterior en verde; si algo falla lo deja
prendido e imprime cómo apagarlo (deploy/maintenance.sh off).
Pasos: prechequeos, copia de la base, diagnóstico previo a las migraciones, checkout y build,
arranque, espera a healthy y deploy/smoke.sh --require-migrations. Si falla antes de que corran
migraciones vuelve solo a la versión anterior; si ya corrieron, imprime los pasos de restauración.
USAGE
}

tag=""
accept_destructive=false

while [ $# -gt 0 ]; do
  case "$1" in
    --env-file) [ $# -ge 2 ] || die "--env-file necesita un valor"; ENV_FILE="$2"; shift ;;
    --yes) ;;
    --accept-destructive) accept_destructive=true ;;
    --dry-run) DRY_RUN=true ;;
    -h|--help) usage; exit 0 ;;
    -*) echo "Opción desconocida: $1" >&2; usage >&2; exit 2 ;;
    *) [ -z "$tag" ] || { usage >&2; exit 2; }; tag="$1" ;;
  esac
  shift
done
[ -n "$tag" ] || { usage >&2; exit 2; }

ENV_FILE="$(absolute_path "$ENV_FILE")"
if [ -n "${BACKUP_DIR:-}" ]; then
  BACKUP_DIR="$(absolute_path "$BACKUP_DIR")"
fi

cd "$repo_root"

phase="prechecks"
previous_ref=""
previous_version=""
previous_image=""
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

on_signal() {
  trap - EXIT INT TERM
  {
    echo
    echo "INTERRUMPIDO durante el despliegue de $tag (etapa: $phase). No se recuperó nada automáticamente."
    echo "Estado: copia de la base en ${backup_file:-<todavía sin copia>}; versión anterior ${previous_version:-desconocida}."
    echo "Revisar 'git status', 'docker compose ps' y 'git rev-parse HEAD'. Para volver al código anterior:"
    echo "  deploy/rollback.sh ${previous_version:-<tag-anterior>} --env-file $ENV_FILE"
    echo "Si ya corrieron migraciones, ver los pasos de restauración de la sección «Rollback» del runbook."
  } >&2
  maintenance_report_failure
  exit 130
}
trap on_signal INT TERM

on_exit() {
  local rc=$?
  trap - EXIT
  if [ "$rc" -ne 0 ]; then
    recover "$rc" || true
    maintenance_report_failure
  fi
  exit "$rc"
}
trap on_exit EXIT

say "== 1/6 Prechequeos =="
check_docker
check_docker_network_rules
check_env_file
check_backup_dir
check_free_disk
git rev-parse --git-dir >/dev/null 2>&1 || die "No es un checkout de git."
if [ "$DRY_RUN" = true ]; then
  echo "[dry-run] git fetch --tags"
else
  git fetch --tags --quiet || die "No se pudieron traer los tags de git (git fetch --tags)."
fi
release_ref="$(resolve_release_ref "$tag")" || die "El tag $tag no existe en git (tampoco es el SHA de un commit)."
check_clean_tree
env_version="$(read_env_value APP_VERSION)"
if [ "$env_version" != "$tag" ]; then
  die "APP_VERSION en $ENV_FILE es '${env_version:-<vacío>}' y se despliega $tag. Poner APP_VERSION=$tag en $ENV_FILE y repetir."
fi
smoke_url="$(resolve_smoke_url)"

say "== 2/6 Versión actual (para poder volver) y migraciones pendientes =="
previous_ref="$(git rev-parse HEAD)"
backend_cid="$(compose ps -q backend 2>/dev/null || true)"
if [ -n "$backend_cid" ]; then
  previous_image="$(docker inspect --format '{{.Config.Image}}' "$backend_cid" 2>/dev/null || true)"
  previous_version="$(image_tag "$previous_image")"
fi
case "$previous_version" in
  ""|local)
    if [ "$DRY_RUN" = true ]; then
      warn "No se pudo determinar la versión anterior (imagen '${previous_image:-<ninguna>}'): el despliegue real se negaría."
    else
      die "No se pudo determinar una versión anterior válida (imagen del backend en marcha: '${previous_image:-<ninguna>}'). Sin ella el rollback automático no es posible; para un primer despliegue o una imagen 'local' seguir el runbook manual."
    fi
    ;;
esac
say "Versión actual: ${previous_version:-desconocida} (commit: $previous_ref)"
pending=""
if [ "$DRY_RUN" = true ]; then
  echo "[dry-run] verificar que existan las imágenes locales de ${previous_version:-la versión anterior} y leer la versión de Flyway"
else
  check_images_exist "$previous_version" || die "El rollback a $previous_version no sería posible. Reconstruir esa versión o seguir el runbook manual antes de desplegar."
  version_before="$(read_db_version)" || die "No se pudo leer la versión de Flyway de la base viva (¿está arriba postgres?)."
  say "Versión de Flyway en la base: V$version_before"
  tag_max_version=0
  while IFS= read -r path; do
    file="${path##*/}"
    number="${file#V}"
    number="${number%%__*}"
    if [[ "$number" =~ ^[0-9]+$ ]]; then
      if [ "$number" -gt "$tag_max_version" ]; then
        tag_max_version="$number"
      fi
      if [ "$number" -gt "$version_before" ]; then
        pending="$pending $file"
      fi
    fi
  done < <(git ls-tree -r --name-only "$release_ref" -- "$MIGRATIONS_PATH" | sort -V)
  if [ "$version_before" -gt "$tag_max_version" ]; then
    die "El tag $tag es más viejo que la base: la base está en V$version_before y el tag trae hasta V$tag_max_version. Para volver atrás usar deploy/rollback.sh."
  fi
fi

maintenance_begin "Estamos actualizando el sistema a la versión $tag."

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
if [ "$DRY_RUN" = true ]; then
  echo "[dry-run] listar las migraciones del tag $tag con versión mayor a la de la base"
  echo "[dry-run] correr $CHECKS_PATH (del tag) contra la base viva en solo lectura y guardar la salida en $checks_output"
elif [ -z "$pending" ]; then
  say "El tag $tag no trae migraciones nuevas."
else
  say "Migraciones nuevas que correrán al arrancar:"
  for file in $pending; do say "  - $file"; done
  checks_failed=false
  git show "$release_ref:$CHECKS_PATH" \
    | compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -X -q' > "$checks_output" 2>&1 \
    || checks_failed=true
  say "Salida del diagnóstico guardada en $checks_output (guardarla antes del release; V528 es IRREVERSIBLE)."
  reason=""
  if [ "$checks_failed" = true ]; then
    reason="el diagnóstico terminó con error"
  elif ! grep -q 'Diagnostico de solo lectura' "$checks_output"; then
    reason="la salida del diagnóstico no es la esperada (falta su leyenda)"
  elif grep -q 'ERROR:' "$checks_output"; then
    reason="el diagnóstico informó errores de SQL"
  elif diagnostic_marks_destructive "$checks_output"; then
    reason="el release trae migraciones destructivas o irreversibles"
  fi
  if [ -n "$reason" ]; then
    warn "$reason (ver $checks_output). Se trata como destructivo."
    confirm "Revisaste el diagnóstico y querés continuar? Escribí 's'" s "$accept_destructive" || die "Despliegue cancelado antes de tocar nada."
  fi
fi

say "== 5/6 Cambio de versión =="
phase="switching"
run_step git checkout --quiet "$release_ref"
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
smoke_cmd="${DEPLOY_SMOKE_CMD:-$script_dir/smoke.sh}"
SMOKE_DB_VERSION_CMD="$(db_version_command)"
export SMOKE_DB_VERSION_CMD
run_step "$smoke_cmd" --require-migrations "$smoke_url"

phase="done"
maintenance_finish_ok
say
say "Despliegue de $tag terminado. Copia previa: ${backup_file}"
say "Podar imágenes viejas a mano conservando las 3 últimas versiones (runbook, «Actualizar a una versión nueva», paso 7)."
