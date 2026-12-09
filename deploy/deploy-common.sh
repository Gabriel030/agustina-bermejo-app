#!/usr/bin/env bash

DRY_RUN=false
ASSUME_YES=false
ENV_FILE="deploy/.env"
COMPOSE_FILE="${DEPLOY_COMPOSE_FILE:-docker-compose.prod.yml}"
export MIGRATIONS_PATH="backend/src/main/resources/db/migration"
export CHECKS_PATH="docs/release/pre-migration-checks.sql"
DB_VERSION_SQL="select coalesce(max(version::int),0) from flyway_schema_history where success and version is not null;"

say() { echo "$*"; }
warn() { echo "AVISO: $*" >&2; }
die() { echo "ERROR: $*" >&2; exit 1; }

compose() {
  docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" "$@"
}

run_step() {
  if [ "$DRY_RUN" = true ]; then
    echo "[dry-run] $*"
    return 0
  fi
  "$@"
}

read_env_value() {
  local key="$1" line
  line="$(grep -E "^${key}=" "$ENV_FILE" 2>/dev/null | tail -n 1 || true)"
  line="${line#"${key}"=}"
  line="${line%\"}"
  line="${line#\"}"
  printf '%s' "$line"
}

set_env_version() {
  local version="$1" tmp
  if [ "$DRY_RUN" = true ]; then
    echo "[dry-run] APP_VERSION=$version en $ENV_FILE"
    return 0
  fi
  tmp="$(mktemp "${ENV_FILE}.XXXXXX")"
  if grep -qE '^APP_VERSION=' "$ENV_FILE"; then
    sed -E "s|^APP_VERSION=.*|APP_VERSION=${version}|" "$ENV_FILE" > "$tmp"
  else
    cat "$ENV_FILE" > "$tmp"
    printf 'APP_VERSION=%s\n' "$version" >> "$tmp"
  fi
  chmod --reference="$ENV_FILE" "$tmp" 2>/dev/null || chmod 600 "$tmp"
  mv "$tmp" "$ENV_FILE"
}

db_version_command() {
  printf 'echo %q | docker compose --env-file %q -f %q exec -T postgres sh -c %q' \
    "$DB_VERSION_SQL" "$ENV_FILE" "$COMPOSE_FILE" \
    'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atq'
}

read_db_version() {
  local out
  out="$(bash -c "$(db_version_command)" 2>/dev/null | tr -d '[:space:]')" || out=""
  if [[ "$out" =~ ^[0-9]+$ ]]; then
    printf '%s' "$out"
    return 0
  fi
  return 1
}

check_docker() {
  command -v docker >/dev/null 2>&1 || die "Docker no está instalado o no está en el PATH."
  docker compose version >/dev/null 2>&1 || die "Falta Docker Compose v2 (el comando 'docker compose')."
}

check_env_file() {
  [ -f "$ENV_FILE" ] || die "No existe el archivo de entorno $ENV_FILE."
  [ -f "$COMPOSE_FILE" ] || die "No existe $COMPOSE_FILE (correr el script desde el checkout del repo)."
}

check_backup_dir() {
  [ -n "${BACKUP_DIR:-}" ] || die "Falta la variable BACKUP_DIR: directorio fuera del volumen de Docker donde guardar la copia."
  [ -d "$BACKUP_DIR" ] || die "BACKUP_DIR ($BACKUP_DIR) no existe. Crearlo antes (fuera del volumen de Docker)."
  [ -w "$BACKUP_DIR" ] || die "BACKUP_DIR ($BACKUP_DIR) no tiene permiso de escritura."
}

check_free_disk() {
  local min_mb="${DEPLOY_MIN_FREE_MB:-2048}" free_kb
  free_kb="$(df -Pk "$BACKUP_DIR" | awk 'NR==2 {print $4}')"
  [[ "$free_kb" =~ ^[0-9]+$ ]] || die "No se pudo medir el espacio libre en $BACKUP_DIR."
  if [ $((free_kb / 1024)) -lt "$min_mb" ]; then
    die "Poco espacio en $BACKUP_DIR: $((free_kb / 1024)) MB libres, se piden al menos $min_mb MB (DEPLOY_MIN_FREE_MB)."
  fi
}

check_clean_tree() {
  if [ -n "$(git status --porcelain)" ]; then
    die "El árbol de trabajo tiene cambios sin commitear. Dejarlo limpio antes de cambiar de versión."
  fi
}

confirm() {
  local prompt="$1" expected="${2:-s}" answer
  if [ "$ASSUME_YES" = true ]; then
    say "$prompt (confirmado con --yes)"
    return 0
  fi
  if [ ! -t 0 ]; then
    die "Hace falta confirmar a mano y no hay terminal interactiva. Repetir con --yes si es intencional."
  fi
  read -r -p "$prompt [$expected]: " answer
  [ "$answer" = "$expected" ]
}

wait_until_healthy() {
  local timeout="${DEPLOY_HEALTH_TIMEOUT:-300}" poll="${DEPLOY_POLL_SECONDS:-5}"
  local deadline service cid status pending
  deadline=$(($(date +%s) + timeout))
  while :; do
    pending=""
    for service in postgres backend caddy; do
      cid="$(compose ps -q "$service" 2>/dev/null || true)"
      if [ -z "$cid" ]; then
        pending="$pending $service(sin contenedor)"
        continue
      fi
      status="$(docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$cid" 2>/dev/null || echo desconocido)"
      case "$status" in
        healthy|running) ;;
        *) pending="$pending $service($status)" ;;
      esac
    done
    if [ -z "$pending" ]; then
      return 0
    fi
    if [ "$(date +%s)" -ge "$deadline" ]; then
      warn "Pasaron ${timeout}s y siguen sin estar sanos:$pending"
      return 1
    fi
    sleep "$poll"
  done
}

switch_to_version() {
  local ref="$1" version="$2"
  run_step git checkout --quiet "$ref"
  set_env_version "$version"
  APP_VERSION="$version" run_step compose up -d --no-build
}

print_restore_steps() {
  local backup="$1" previous="$2"
  cat >&2 <<STEPS

Las migraciones ya corrieron: Flyway no se deshace y este script NO restaura la base solo.
Para volver atrás (se pierde lo cargado desde la copia), ejecutar:

  deploy/rollback.sh $previous --restore $backup --env-file $ENV_FILE

o, a mano (runbook «Rollback», con migraciones nuevas):

  docker compose --env-file $ENV_FILE -f $COMPOSE_FILE stop caddy backend
  docker compose --env-file $ENV_FILE -f $COMPOSE_FILE exec -T postgres sh -c 'dropdb -U "\$POSTGRES_USER" --force "\$POSTGRES_DB" && createdb -U "\$POSTGRES_USER" "\$POSTGRES_DB"'
  docker compose --env-file $ENV_FILE -f $COMPOSE_FILE exec -T postgres sh -c 'pg_restore -U "\$POSTGRES_USER" -d "\$POSTGRES_DB" --no-owner' < $backup
  git checkout $previous && APP_VERSION=$previous docker compose --env-file $ENV_FILE -f $COMPOSE_FILE up -d --no-build

STEPS
}
