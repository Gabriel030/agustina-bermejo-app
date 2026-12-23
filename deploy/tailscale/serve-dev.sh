#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'USAGE'
Uso: deploy/tailscale/serve-dev.sh <apply|status|off> [--funnel] [--allow-demo-accounts]

Publica el DEV con HTTPS y un dominio válido (https://<nombre>.<tailnet>.ts.net) usando
`tailscale serve`: solo lo ven los dispositivos de la tailnet. Es idempotente.

  apply    Deja configurado el HTTPS hacia el Caddy de DEV (puerto de loopback TS_SERVE_PORT).
  status   Muestra lo que Tailscale está publicando.
  off      Quita la publicación (serve y funnel).
  --funnel Publica en internet con `tailscale funnel`. Se rechaza si el DEV tiene cuentas demo
           salvo que se pase también --allow-demo-accounts.

Variables: TS_SERVE_PORT (8088), TS_HTTPS_PORT (443), TS_BIN (tailscale),
STAGING_ENV_FILE (deploy/.env.staging), CURL_BIN (curl).
USAGE
}

ts_bin="${TS_BIN:-tailscale}"
curl_bin="${CURL_BIN:-curl}"
serve_port="${TS_SERVE_PORT:-8088}"
https_port="${TS_HTTPS_PORT:-443}"
env_file="${STAGING_ENV_FILE:-deploy/.env.staging}"

command_name=""
use_funnel=false
allow_demo=false
for argument in "$@"; do
  case "$argument" in
    apply|status|off) command_name="$argument" ;;
    --funnel) use_funnel=true ;;
    --allow-demo-accounts) allow_demo=true ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opción desconocida: $argument" >&2; usage >&2; exit 2 ;;
  esac
done
if [ -z "$command_name" ]; then
  usage >&2
  exit 2
fi

fail() { echo "FALLO: $1" >&2; exit 1; }

require_tailscale_running() {
  command -v "$ts_bin" >/dev/null 2>&1 || fail "no está instalado $ts_bin"
  local state
  state="$("$ts_bin" status --json --peers=false 2>/dev/null | grep -o '"BackendState": *"[^"]*"' | head -n1 || true)"
  case "$state" in
    *Running*) ;;
    *) fail "Tailscale no está en estado Running (estado leído: ${state:-desconocido})" ;;
  esac
}

own_dns_name() {
  "$ts_bin" status --json --peers=false 2>/dev/null \
    | grep -o '"DNSName": *"[^"]*"' | head -n1 | sed -e 's/.*: *"//' -e 's/\.*"$//'
}

demo_accounts_enabled() {
  [ -f "$env_file" ] && grep -Eq '^STAGING_SPRING_PROFILES=.*demo' "$env_file"
}

apply_publication() {
  require_tailscale_running
  local target="http://127.0.0.1:${serve_port}"
  "$curl_bin" -fsS -o /dev/null --max-time 5 "$target/" \
    || fail "el DEV no responde en $target. Levantar con el overlay deploy/staging/docker-compose.tailscale.yml (ver docs/deploy/tailscale.md, paso 3)"

  local mode="serve"
  if [ "$use_funnel" = true ]; then
    if demo_accounts_enabled && [ "$allow_demo" != true ]; then
      fail "el DEV tiene cuentas demo con clave conocida: no se publica en internet. Quitar el perfil demo o pasar --allow-demo-accounts sabiendo el riesgo"
    fi
    mode="funnel"
  fi

  "$ts_bin" "$mode" --bg --https="$https_port" "$target"

  local dns_name
  dns_name="$(own_dns_name)"
  [ -n "$dns_name" ] || fail "no pude leer el nombre del servidor en la tailnet"
  local suffix=""
  [ "$https_port" = "443" ] || suffix=":$https_port"
  echo "Publicado ($mode): https://${dns_name}${suffix}"
  echo "En deploy/.env.staging:"
  echo "  CORS_ALLOWED_ORIGINS=https://${dns_name}${suffix}"
  echo "  FRONTEND_BASE_URL=https://${dns_name}${suffix}"
  echo "  BACKEND_BASE_URL=https://${dns_name}${suffix}/api"
  echo "  REFRESH_COOKIE_SECURE=true"
  echo "  PASSKEY_RP_ID=${dns_name}"
  echo "  PASSKEY_ALLOWED_ORIGINS=https://${dns_name}${suffix}"
}

case "$command_name" in
  apply) apply_publication ;;
  status)
    require_tailscale_running
    "$ts_bin" serve status
    ;;
  off)
    require_tailscale_running
    "$ts_bin" serve --https="$https_port" off
    "$ts_bin" funnel --https="$https_port" off || true
    echo "Publicación quitada del puerto $https_port"
    ;;
esac
