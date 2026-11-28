#!/usr/bin/env bash
set -euo pipefail

DDNS_DOMAIN="${DDNS_DOMAIN:?DDNS_DOMAIN es obligatorio}"
DDNS_TOKEN_FILE="${DDNS_TOKEN_FILE:-/run/secrets/ddns_token}"
DDNS_INTERVAL_SECONDS="${DDNS_INTERVAL_SECONDS:-300}"
DDNS_UPDATE_URL="${DDNS_UPDATE_URL:-https://update.dedyn.io/}"
DDNS_IP_SOURCE_1="${DDNS_IP_SOURCE_1:-https://api.ipify.org}"
DDNS_IP_SOURCE_2="${DDNS_IP_SOURCE_2:-https://ifconfig.me/ip}"
STATE_FILE="${DDNS_STATE_FILE:-/tmp/last_ip}"

log() {
  printf '%s ddns: %s\n' "$(date -u +%FT%TZ)" "$*"
}

valid_ipv4() {
  local ip="$1" octet
  local -a octets
  [[ "$ip" =~ ^[0-9]{1,3}(\.[0-9]{1,3}){3}$ ]] || return 1
  IFS=. read -r -a octets <<< "$ip"
  for octet in "${octets[@]}"; do
    (( 10#$octet <= 255 )) || return 1
  done
}

fetch_ip() {
  local url="$1"
  { curl -fsS --max-time 10 --ipv4 "$url" 2>/dev/null || true; } | tr -d '[:space:]'
}

public_ip() {
  local first second
  first="$(fetch_ip "$DDNS_IP_SOURCE_1")"
  second="$(fetch_ip "$DDNS_IP_SOURCE_2")"
  valid_ipv4 "$first" && [[ "$first" == "$second" ]] || return 1
  printf '%s' "$first"
}

push_ip() {
  local ip="$1" token body status response
  token="$(tr -d '[:space:]' < "$DDNS_TOKEN_FILE")"
  body="$(mktemp)"
  status="$(printf 'header = "Authorization: Token %s"\n' "$token" | curl -sS --max-time 20 \
    --config - \
    -o "$body" -w '%{http_code}' \
    --get \
    --data-urlencode "hostname=${DDNS_DOMAIN}" \
    --data-urlencode "myipv4=${ip}" \
    "$DDNS_UPDATE_URL" || true)"
  response="$(tr -d '\n' < "$body")"
  rm -f "$body"
  if [[ "$status" == "200" && "$response" == good* ]]; then
    return 0
  fi
  log "la actualizacion fallo: HTTP ${status:-sin respuesta} ${response}"
  return 1
}

run_once() {
  local ip last
  if ! ip="$(public_ip)"; then
    log "las dos fuentes de IP no coinciden, no son IPv4 validas o no respondieron; no se actualiza"
    return 1
  fi
  last="$(cat "$STATE_FILE" 2>/dev/null || true)"
  if [[ "$ip" == "$last" ]]; then
    return 0
  fi
  if push_ip "$ip"; then
    printf '%s' "$ip" > "$STATE_FILE"
    log "IP actualizada de '${last:-ninguna}' a ${ip}"
    return 0
  fi
  return 1
}

if [[ ! -r "$DDNS_TOKEN_FILE" || ! -s "$DDNS_TOKEN_FILE" ]]; then
  log "no se puede leer el token en ${DDNS_TOKEN_FILE} (falta, esta vacio o el usuario $(id -u):$(id -g) no tiene permiso); revisar chown/chmod del archivo del host"
  exit 1
fi

if [[ "${1:-}" == "--once" ]]; then
  run_once
  exit $?
fi

while true; do
  run_once || true
  sleep "$DDNS_INTERVAL_SECONDS"
done
