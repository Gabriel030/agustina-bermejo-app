#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'USAGE'
Uso: deploy/glitchtip/glitchtip.sh <init|up|status|internal-dsn|measure> [argumento]

Activación de GlitchTip autoalojado (E29-A, S6). Se corre en el servidor, desde la carpeta del
despliegue (producción o DEV). Es idempotente. Nunca imprime secretos.

  init                 Reemplaza en el archivo de variables los marcadores «cambiar-...» de
                       GLITCHTIP_SECRET_KEY y GLITCHTIP_POSTGRES_PASSWORD por valores aleatorios.
                       Si ya tienen un valor real, no los toca.
  up                   Levanta glitchtip-postgres y glitchtip y espera a que estén healthy.
  status               Muestra el estado de los dos contenedores.
  internal-dsn <dsn>   Convierte el DSN que muestra la interfaz en el DSN interno
                       http://<clave>@glitchtip:8000/<id> para cargar en SENTRY_DSN y VITE_SENTRY_DSN.
  measure              Una muestra de memoria y CPU de los dos contenedores (para anotar en glitchtip.md).

Variables: ENV_FILE (deploy/.env), COMPOSE_FILES (docker-compose.prod.yml, separados por espacio),
WAIT_SECONDS (300), DOCKER_BIN (docker), OPENSSL_BIN (openssl).
Para el DEV: ENV_FILE=deploy/.env.staging COMPOSE_FILES="docker-compose.prod.yml deploy/staging/docker-compose.staging.yml".
USAGE
}

env_file="${ENV_FILE:-deploy/.env}"
compose_files="${COMPOSE_FILES:-docker-compose.prod.yml}"
wait_seconds="${WAIT_SECONDS:-300}"
docker_bin="${DOCKER_BIN:-docker}"
openssl_bin="${OPENSSL_BIN:-openssl}"
glitchtip_overlay="deploy/glitchtip/docker-compose.glitchtip.yml"

die() { echo "ERROR: $*" >&2; exit 1; }

compose() {
  local args=() file
  for file in $compose_files "$glitchtip_overlay"; do
    args+=(-f "$file")
  done
  "$docker_bin" compose --env-file "$env_file" "${args[@]}" "$@"
}

env_value() {
  grep -E "^$1=" "$env_file" 2>/dev/null | tail -n1 | cut -d= -f2- || true
}

needs_value() {
  local current
  current="$(env_value "$1")"
  [ -z "$current" ] || [[ "$current" == cambiar-* ]]
}

set_env_value() {
  local key="$1" value="$2" temporary
  temporary="$(mktemp)"
  grep -vE "^${key}=" "$env_file" > "$temporary" || true
  printf '%s=%s\n' "$key" "$value" >> "$temporary"
  cat "$temporary" > "$env_file"
  rm -f "$temporary"
}

generate_value() {
  "$openssl_bin" rand -base64 "$1" | tr -d '/+=\n'
}

init_secrets() {
  [ -f "$env_file" ] || die "no existe $env_file"
  local changed=0
  if needs_value GLITCHTIP_SECRET_KEY; then
    set_env_value GLITCHTIP_SECRET_KEY "$(generate_value 48)"
    echo "GLITCHTIP_SECRET_KEY: generada"
    changed=1
  else
    echo "GLITCHTIP_SECRET_KEY: ya tiene valor, no se toca"
  fi
  if needs_value GLITCHTIP_POSTGRES_PASSWORD; then
    set_env_value GLITCHTIP_POSTGRES_PASSWORD "$(generate_value 32)"
    echo "GLITCHTIP_POSTGRES_PASSWORD: generada"
    changed=1
  else
    echo "GLITCHTIP_POSTGRES_PASSWORD: ya tiene valor, no se toca"
  fi
  chmod 600 "$env_file"
  [ "$changed" = 0 ] || echo "Hecho. $env_file quedó con permisos 600."
}

bring_up() {
  needs_value GLITCHTIP_SECRET_KEY && die "GLITCHTIP_SECRET_KEY sigue siendo un marcador: correr primero init"
  needs_value GLITCHTIP_POSTGRES_PASSWORD && die "GLITCHTIP_POSTGRES_PASSWORD sigue siendo un marcador: correr primero init"
  compose up -d glitchtip-postgres glitchtip
  local waited=0 health
  while [ "$waited" -lt "$wait_seconds" ]; do
    health="$(compose ps glitchtip --format '{{.Health}}' 2>/dev/null || true)"
    if [ "$health" = "healthy" ]; then
      echo "glitchtip healthy"
      echo "Siguiente: createsuperuser y entrar por túnel SSH (docs/deploy/glitchtip.md, «Primer arranque»)"
      return 0
    fi
    sleep 5
    waited=$((waited + 5))
  done
  compose logs --tail=30 glitchtip >&2 || true
  die "glitchtip no llegó a healthy en ${wait_seconds}s"
}

internal_dsn() {
  local dsn="${1:-}"
  [ -n "$dsn" ] || die "falta el DSN"
  if ! [[ "$dsn" =~ ^https?://([^@/]+)@[^/]+/([0-9]+)$ ]]; then
    die "el DSN no tiene la forma esperada http(s)://<clave>@<host>/<id>"
  fi
  printf 'http://%s@glitchtip:8000/%s\n' "${BASH_REMATCH[1]}" "${BASH_REMATCH[2]}"
}

measure() {
  local ids
  ids="$(compose ps -q glitchtip glitchtip-postgres)"
  [ -n "$ids" ] || die "los contenedores de GlitchTip no están levantados"
  # shellcheck disable=SC2086
  "$docker_bin" stats --no-stream --format 'table {{.Name}}\t{{.MemUsage}}\t{{.CPUPerc}}' $ids
}

case "${1:-}" in
  init) init_secrets ;;
  up) bring_up ;;
  status) compose ps glitchtip glitchtip-postgres ;;
  internal-dsn) internal_dsn "${2:-}" ;;
  measure) measure ;;
  -h|--help) usage ;;
  *) usage >&2; exit 2 ;;
esac
