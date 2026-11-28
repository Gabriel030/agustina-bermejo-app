#!/usr/bin/env bash
set -u

DDNS_DOMAIN="${DDNS_DOMAIN:?DDNS_DOMAIN es obligatorio}"
DDNS_TOKEN_FILE="${DDNS_TOKEN_FILE:-/run/secrets/ddns_token}"
DDNS_INTERVAL_SECONDS="${DDNS_INTERVAL_SECONDS:-300}"
DDNS_UPDATE_URL="${DDNS_UPDATE_URL:-https://update.dedyn.io/}"
DDNS_IP_SOURCE_1="${DDNS_IP_SOURCE_1:-https://api.ipify.org}"
DDNS_IP_SOURCE_2="${DDNS_IP_SOURCE_2:-https://ifconfig.me/ip}"
STATE_FILE="${DDNS_STATE_FILE:-/tmp/last_ip}"
IPV4_PATTERN='^([0-9]{1,3}\.){3}[0-9]{1,3}$'

log() {
  printf '%s ddns: %s\n' "$(date -u +%FT%TZ)" "$*"
}

fetch_ip() {
  local url="$1"
  curl -fsS --max-time 10 --ipv4 "$url" 2>/dev/null | tr -d '[:space:]'
}

public_ip() {
  local first second
  first="$(fetch_ip "$DDNS_IP_SOURCE_1")"
  second="$(fetch_ip "$DDNS_IP_SOURCE_2")"
  if [[ ! "$first" =~ $IPV4_PATTERN || "$first" != "$second" ]]; then
    return 1
  fi
  printf '%s' "$first"
}

push_ip() {
  local ip="$1" token body status response
  token="$(tr -d '[:space:]' < "$DDNS_TOKEN_FILE")"
  body="$(mktemp)"
  status="$(curl -sS --max-time 20 -o "$body" -w '%{http_code}' \
    -H "Authorization: Token ${token}" \
    --get \
    --data-urlencode "hostname=${DDNS_DOMAIN}" \
    --data-urlencode "myipv4=${ip}" \
    "$DDNS_UPDATE_URL")"
  response="$(tr -d '\n' < "$body")"
  rm -f "$body"
  if [[ "$status" == "200" && "$response" == good* ]]; then
    return 0
  fi
  log "la actualizacion fallo: HTTP ${status} ${response}"
  return 1
}

run_once() {
  local ip last
  if ! ip="$(public_ip)"; then
    log "las dos fuentes de IP no coinciden o no respondieron; no se actualiza"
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

if [[ ! -s "$DDNS_TOKEN_FILE" ]]; then
  log "falta el token en ${DDNS_TOKEN_FILE}"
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
