#!/usr/bin/env bash

DRY_RUN=false
MAINTENANCE_OWNED=false
ENV_FILE="deploy/.env"
COMPOSE_FILE="${DEPLOY_COMPOSE_FILE:-docker-compose.prod.yml}"
export MIGRATIONS_PATH="backend/src/main/resources/db/migration"
export CHECKS_PATH="docs/release/pre-migration-checks.sql"
DB_VERSION_SQL="select coalesce(max(version::int),0) from flyway_schema_history where success and version is not null;"

say() { echo "$*"; }
warn() { echo "AVISO: $*" >&2; }
die() { echo "ERROR: $*" >&2; exit 1; }

compose_flags() {
  local file out=""
  for file in $COMPOSE_FILE; do
    out="${out:+$out }-f $(printf '%q' "$file")"
  done
  printf '%s' "$out"
}

compose() {
  local args=() file
  for file in $COMPOSE_FILE; do
    args+=(-f "$file")
  done
  docker compose --env-file "$ENV_FILE" "${args[@]}" "$@"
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
  printf 'echo %q | docker compose --env-file %q %s exec -T postgres sh -c %q' \
    "$DB_VERSION_SQL" "$ENV_FILE" "$(compose_flags)" \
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
  local file
  for file in $COMPOSE_FILE; do
    [ -f "$file" ] || die "No existe $file (correr el script desde el checkout del repo)."
  done
}

absolute_path() {
  realpath -m -- "$1"
}

image_tag() {
  local ref="${1%%@*}" last
  last="${ref##*/}"
  case "$last" in
    *:*) printf '%s' "${last##*:}" ;;
  esac
}

image_for() {
  local service="$1" version="$2" override
  case "$service" in
    backend) override="${BACKEND_IMAGE:-$(read_env_value BACKEND_IMAGE)}" ;;
    frontend) override="${FRONTEND_IMAGE:-$(read_env_value FRONTEND_IMAGE)}" ;;
    *) override="" ;;
  esac
  if [ -n "$override" ]; then
    printf '%s' "$override"
  else
    printf 'agustina-bermejo-%s:%s' "$service" "$version"
  fi
}

resolve_release_ref() {
  local name="$1"
  if git rev-parse -q --verify "refs/tags/${name}^{commit}" >/dev/null; then
    printf 'refs/tags/%s' "$name"
  elif [[ "$name" =~ ^[0-9a-f]{7,40}$ ]] && git rev-parse -q --verify "${name}^{commit}" >/dev/null; then
    printf '%s' "$name"
  else
    return 1
  fi
}

check_images_exist() {
  local version="$1" service image missing=""
  for service in backend frontend; do
    image="$(image_for "$service" "$version")"
    docker image inspect "$image" >/dev/null 2>&1 || missing="$missing $image"
  done
  if [ -n "$missing" ]; then
    echo "Faltan imágenes locales de la versión $version:$missing" >&2
    return 1
  fi
}

published_http_url() {
  local host port
  host="${BIND_IP:-$(read_env_value BIND_IP)}"
  port="${HTTP_PORT:-$(read_env_value HTTP_PORT)}"
  case "$host" in
    ""|0.0.0.0) host="localhost" ;;
  esac
  printf 'http://%s:%s' "$host" "${port:-80}"
}

docker_network_rules_state() {
  command -v iptables >/dev/null 2>&1 || { printf 'unknown'; return 0; }
  iptables -t nat -S >/dev/null 2>&1 || { printf 'unknown'; return 0; }
  if iptables -t nat -S DOCKER >/dev/null 2>&1; then
    printf 'present'
  else
    printf 'missing'
  fi
}

check_docker_network_rules() {
  [ "$(docker_network_rules_state)" != missing ] \
    || die "Faltan las reglas de red de Docker (cadena DOCKER de iptables): los contenedores no podrían publicar puertos. Reiniciar Docker (systemctl restart docker) y repetir; ver «El firewall y las reglas de Docker» en docs/deploy/README.md."
}

resolve_smoke_url() {
  local url="${SMOKE_BASE_URL:-}" site
  if [ -z "$url" ]; then
    site="$(read_env_value SITE_ADDRESS)"
    case "$site" in
      "") die "Falta SITE_ADDRESS en $ENV_FILE o SMOKE_BASE_URL para la prueba posterior." ;;
      :80) url="$(published_http_url)" ;;
      :*) url="http://localhost$site" ;;
      http://*|https://*) url="$site" ;;
      *) url="https://$site" ;;
    esac
  fi
  printf '%s' "$url"
}

diagnostic_marks_destructive() {
  grep -q '\[DESTRUCTIVO\]' "$1"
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
  local prompt="$1" expected="$2" accepted="$3" answer
  if [ "$accepted" = true ]; then
    say "$prompt (aceptado por opción explícita)"
    return 0
  fi
  if [ ! -t 0 ]; then
    die "Hace falta confirmar a mano y no hay terminal interactiva. Para aceptarlo sin preguntar hay una opción explícita (ver --help)."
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
  run_step git checkout --quiet "$ref" || return 1
  set_env_version "$version" || return 1
  APP_VERSION="$version" run_step compose up -d --no-build || return 1
}

print_restore_steps() {
  local backup="$1" previous="$2"
  cat >&2 <<STEPS

Las migraciones ya corrieron: Flyway no se deshace y este script NO restaura la base solo.
Para volver atrás (se pierde lo cargado desde la copia), ejecutar:

  BACKUP_DIR=${BACKUP_DIR:-<directorio-de-copias>} deploy/rollback.sh $previous --restore $backup --env-file $ENV_FILE

o, a mano (runbook «Rollback», con migraciones nuevas):

  docker compose --env-file $ENV_FILE $(compose_flags) stop caddy backend
  docker compose --env-file $ENV_FILE $(compose_flags) exec -T postgres sh -c 'dropdb -U "\$POSTGRES_USER" --force "\$POSTGRES_DB" && createdb -U "\$POSTGRES_USER" "\$POSTGRES_DB"'
  docker compose --env-file $ENV_FILE $(compose_flags) exec -T postgres sh -c 'pg_restore -U "\$POSTGRES_USER" -d "\$POSTGRES_DB" --no-owner' < $backup
  git checkout $previous && APP_VERSION=$previous docker compose --env-file $ENV_FILE $(compose_flags) up -d --no-build

STEPS
}

maintenance_dir() {
  local dir="${MAINTENANCE_DIR:-$(read_env_value MAINTENANCE_DIR)}"
  if [ -z "$dir" ]; then
    dir="${repo_root:-$(pwd)}/deploy/maintenance"
  fi
  absolute_path "$dir"
}

maintenance_is_on() {
  [ -f "$(maintenance_dir)/ON" ]
}

sanitize_maintenance_message() {
  local text
  text="$(printf '%s' "$1" | tr '\r\n\t' '   ' | tr -d '\000-\037\177')"
  text="${text:0:300}"
  text="${text//&/"&amp;"}"
  text="${text//</"&lt;"}"
  text="${text//>/"&gt;"}"
  text="${text//\"/"&quot;"}"
  text="${text//\'/"&#39;"}"
  printf '%s' "$text"
}

write_atomically() {
  local target="$1" content="$2" tmp
  tmp="$(mktemp "${target}.XXXXXX")"
  printf '%s' "$content" > "$tmp"
  chmod 644 "$tmp"
  mv -f "$tmp" "$target"
}

maintenance_on() {
  local dir message="${1-}" has_message=false
  [ "$#" -ge 1 ] && has_message=true
  dir="$(maintenance_dir)"
  mkdir -p "$dir"
  chmod 755 "$dir"
  if [ "$has_message" = true ] || [ ! -f "$dir/MESSAGE" ]; then
    write_atomically "$dir/MESSAGE" "$(sanitize_maintenance_message "$message")"
  fi
  write_atomically "$dir/ON" ""
}

maintenance_off() {
  local dir
  dir="$(maintenance_dir)"
  rm -f "$dir/ON" "$dir/MESSAGE"
}

maintenance_begin() {
  [ "$MAINTENANCE_OWNED" = true ] && return 0
  if [ "$DRY_RUN" = true ]; then
    echo "[dry-run] prender el modo mantenimiento en $(maintenance_dir)"
    return 0
  fi
  if maintenance_is_on; then
    say "El modo mantenimiento ya estaba prendido por el operador: se respeta y no se apaga al terminar."
    return 0
  fi
  maintenance_on "${1-}"
  MAINTENANCE_OWNED=true
  say "Modo mantenimiento prendido: los usuarios ven el aviso hasta que termine."
}

maintenance_finish_ok() {
  if [ "$DRY_RUN" = true ]; then
    echo "[dry-run] apagar el modo mantenimiento si lo prendió este script y la prueba posterior pasó"
    return 0
  fi
  if [ "$MAINTENANCE_OWNED" = true ]; then
    maintenance_off
    MAINTENANCE_OWNED=false
    say "Modo mantenimiento apagado: el sistema vuelve a estar disponible."
  elif maintenance_is_on; then
    say "El modo mantenimiento sigue prendido porque lo prendió el operador. Para apagarlo: deploy/maintenance.sh off"
  fi
}

maintenance_report_failure() {
  if [ "$MAINTENANCE_OWNED" = true ]; then
    {
      echo
      echo "El modo mantenimiento quedó PRENDIDO: los usuarios siguen viendo el aviso."
      echo "Cuando el sistema esté verificado, apagarlo con:"
      echo "  deploy/maintenance.sh off --env-file $ENV_FILE"
    } >&2
  fi
}
