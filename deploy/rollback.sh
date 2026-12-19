#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$script_dir/.." && pwd)"
# shellcheck source=deploy/deploy-common.sh
. "$script_dir/deploy-common.sh"

usage() {
  cat <<'USAGE'
Uso: deploy/rollback.sh <tag-o-sha-anterior> [--restore <copia.dump> [--accept-drop-database]] [--env-file deploy/.env] [--dry-run]

Sin --restore: vuelve solo el código a la imagen del tag anterior, sin reconstruir (las imágenes
de cada versión siguen en el servidor).
Con --restore: además restaura la copia de la base (se pierde lo cargado desde esa copia). Antes
verifica con pg_restore -l que la copia se pueda leer, toma una copia de la base actual
(pre-rollback-*.dump en BACKUP_DIR, obligatorio) y pide escribir RESTAURAR; solo
--accept-drop-database salta esa pregunta (--yes no la salta).
Prende el modo mantenimiento durante la vuelta y lo apaga solo si todo terminó bien con la prueba
posterior en verde; si el operador ya lo había prendido lo respeta; si algo falla lo deja prendido.
USAGE
}

tag=""

accept_drop_database=false
restore_file=""
pre_rollback_file=""
while [ $# -gt 0 ]; do
  case "$1" in
    --restore) [ $# -ge 2 ] || die "--restore necesita la ruta de la copia"; restore_file="$2"; shift ;;
    --env-file) [ $# -ge 2 ] || die "--env-file necesita un valor"; ENV_FILE="$2"; shift ;;
    --yes) ;;
    --accept-drop-database) accept_drop_database=true ;;
    --dry-run) DRY_RUN=true ;;
    -h|--help) usage; exit 0 ;;
    -*) echo "Opción desconocida: $1" >&2; usage >&2; exit 2 ;;
    *) [ -z "$tag" ] || { usage >&2; exit 2; }; tag="$1" ;;
  esac
  shift
done
[ -n "$tag" ] || { usage >&2; exit 2; }

ENV_FILE="$(absolute_path "$ENV_FILE")"
if [ -n "$restore_file" ]; then
  restore_file="$(absolute_path "$restore_file")"
fi
if [ -n "${BACKUP_DIR:-}" ]; then
  BACKUP_DIR="$(absolute_path "$BACKUP_DIR")"
fi

cd "$repo_root"
umask 077

on_exit() {
  local rc=$?
  trap - EXIT
  if [ "$rc" -ne 0 ]; then
    maintenance_report_failure
  fi
  exit "$rc"
}
trap on_exit EXIT

say "== Prechequeos =="
check_docker
check_env_file
release_ref="$(resolve_release_ref "$tag")" || die "El tag $tag no existe en git (tampoco es el SHA de un commit)."
check_clean_tree
smoke_url="$(resolve_smoke_url)"
if [ -n "$restore_file" ]; then
  [ -f "$restore_file" ] || die "No existe la copia $restore_file."
  [ -s "$restore_file" ] || die "La copia $restore_file está vacía."
  check_backup_dir
  check_free_disk
  if [ "$DRY_RUN" = false ]; then
    compose exec -T postgres pg_restore -l < "$restore_file" >/dev/null 2>&1 \
      || die "La copia $restore_file no es legible por pg_restore: no se toca nada."
  fi
fi
if [ "$DRY_RUN" = false ]; then
  check_images_exist "$tag" || die "No se puede volver a $tag (¿se podó?). Reconstruirla con 'git checkout $tag' y 'docker compose build', o usar deploy/deploy.sh $tag."
fi

print_restore_failure() {
  cat >&2 <<STEPS

FALLÓ la restauración de la base. Puede haber quedado vacía o a medias y backend y caddy están parados.
Copia de la base anterior a la restauración: $pre_rollback_file
Para reintentar con la copia elegida:

  docker compose --env-file $ENV_FILE -f $COMPOSE_FILE exec -T postgres sh -c 'dropdb -U "\$POSTGRES_USER" --force "\$POSTGRES_DB" && createdb -U "\$POSTGRES_USER" "\$POSTGRES_DB"'
  docker compose --env-file $ENV_FILE -f $COMPOSE_FILE exec -T postgres sh -c 'pg_restore -U "\$POSTGRES_USER" -d "\$POSTGRES_DB" --no-owner' < $restore_file

Si eso también falla, volver al estado de antes con la misma secuencia usando $pre_rollback_file.
STEPS
}

if [ -n "$restore_file" ]; then
  warn "Se va a BORRAR la base actual y restaurar $restore_file: se pierde todo lo cargado desde esa copia."
  confirm "Para continuar escribí RESTAURAR" RESTAURAR "$accept_drop_database" || die "Restauración cancelada; no se tocó nada."
  maintenance_begin "Estamos restaurando una versión anterior del sistema."
  say "== Copia de la base actual y restauración =="
  pre_rollback_file="$BACKUP_DIR/pre-rollback-$(date +%Y%m%d-%H%M%S).dump"
  if [ "$DRY_RUN" = true ]; then
    echo "[dry-run] pg_dump -Fc de la base actual hacia $pre_rollback_file"
  else
    compose exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' > "$pre_rollback_file.partial" \
      || { rm -f "$pre_rollback_file.partial"; die "Falló pg_dump de la base actual: no se restaura sin copia."; }
    if [ ! -s "$pre_rollback_file.partial" ]; then
      rm -f "$pre_rollback_file.partial"
      die "La copia de la base actual salió vacía: no se restaura sin copia."
    fi
    compose exec -T postgres pg_restore -l < "$pre_rollback_file.partial" >/dev/null 2>&1 \
      || { rm -f "$pre_rollback_file.partial"; die "La copia de la base actual no es legible por pg_restore: no se restaura sin copia."; }
    mv "$pre_rollback_file.partial" "$pre_rollback_file"
    say "Copia de la base actual: $pre_rollback_file"
  fi
  run_step compose stop caddy backend
  if [ "$DRY_RUN" = true ]; then
    echo "[dry-run] dropdb, createdb y pg_restore --no-owner de $restore_file"
  else
    compose exec -T postgres sh -c 'dropdb -U "$POSTGRES_USER" --force "$POSTGRES_DB" && createdb -U "$POSTGRES_USER" "$POSTGRES_DB"' \
      || { print_restore_failure; exit 1; }
    compose exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --no-owner' < "$restore_file" \
      || { print_restore_failure; exit 1; }
  fi
fi

maintenance_begin "Estamos volviendo a una versión anterior del sistema."
say "== Vuelta del código a $tag =="
switch_to_version "$release_ref" "$tag" || die "No se pudo volver el código a $tag (ver los mensajes de arriba)."
if [ "$DRY_RUN" = false ]; then
  wait_until_healthy || die "Se volvió a $tag pero los servicios no quedaron sanos: mirar 'docker compose logs --tail=100 backend caddy'."
fi
say "== Prueba posterior =="
smoke_cmd="${DEPLOY_SMOKE_CMD:-$script_dir/smoke.sh}"
run_step "$smoke_cmd" "$smoke_url"
maintenance_finish_ok
say "Listo: corre $tag y la prueba posterior pasó."
