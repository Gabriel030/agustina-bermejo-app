#!/usr/bin/env bash
set -euo pipefail

DDNS_DOMAIN="${DDNS_DOMAIN:?DDNS_DOMAIN es obligatorio}"
DDNS_TOKEN_FILE="${DDNS_TOKEN_FILE:-/run/secrets/ddns_token}"
DDNS_INTERVAL_SECONDS="${DDNS_INTERVAL_SECONDS:-300}"
DDNS_UPDATE_URL="${DDNS_UPDATE_URL:-https://update.dedyn.io/}"
DDNS_IP_SOURCE_1="${DDNS_IP_SOURCE_1:-https://api.ipify.org}"
DDNS_IP_SOURCE_2="${DDNS_IP_SOURCE_2:-https://ifconfig.me/ip}"
STATE_FILE="${DDNS_STATE_FILE:-/tmp/last_ip}"
FAILURES_BEFORE_ALERT="${DDNS_FAILURES_BEFORE_ALERT:-3}"
MAX_ITERATIONS="${DDNS_MAX_ITERATIONS:-0}"
ALERT_LABEL="${ALERT_LABEL:-agustina-bermejo}"

log() {
  printf '%s ddns: %s\n' "$(date -u +%FT%TZ)" "$*"
}

json_escape() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g' | tr '\n' ' '
}

notify() {
  local message="[$ALERT_LABEL] $1"
  log "ALERT: $message"
  if [[ -n "${ALERT_WEBHOOK_URL:-}" ]]; then
    curl -fsS -m 15 -H 'Content-Type: application/json' \
      -d "$(printf '{"text":"%s","content":"%s"}' "$(json_escape "$message")" "$(json_escape "$message")")" \
      "$ALERT_WEBHOOK_URL" > /dev/null || log "webhook notification failed"
  fi
  if [[ -n "${ALERT_TELEGRAM_BOT_TOKEN:-}" && -n "${ALERT_TELEGRAM_CHAT_ID:-}" ]]; then
    curl -fsS -m 15 "https://api.telegram.org/bot${ALERT_TELEGRAM_BOT_TOKEN}/sendMessage" \
      --data-urlencode "chat_id=${ALERT_TELEGRAM_CHAT_ID}" --data-urlencode "text=${message}" > /dev/null || log "telegram notification failed"
  fi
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
  notify "DDNS: no se puede leer el token de $DDNS_DOMAIN; el registro no se va a actualizar"
  exit 1
fi

if [[ "${1:-}" == "--once" ]]; then
  run_once
  exit $?
fi

failures=0
iterations=0
while true; do
  if run_once; then
    if (( failures >= FAILURES_BEFORE_ALERT )); then
      notify "DDNS RECUPERADO: $DDNS_DOMAIN se actualiza de nuevo"
    fi
    failures=0
  else
    failures=$((failures + 1))
    if (( failures == FAILURES_BEFORE_ALERT )); then
      notify "DDNS: $DDNS_DOMAIN no se pudo actualizar $failures veces seguidas; si la IP publica cambio, el sitio queda inaccesible"
    fi
  fi
  iterations=$((iterations + 1))
  if (( MAX_ITERATIONS > 0 && iterations >= MAX_ITERATIONS )); then
    exit 0
  fi
  sleep "$DDNS_INTERVAL_SECONDS"
done
