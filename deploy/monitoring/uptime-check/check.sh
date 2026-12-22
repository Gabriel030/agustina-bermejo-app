#!/usr/bin/env bash
set -uo pipefail

url="${UPTIME_URL:-http://backend:8080/actuator/health}"
interval="${UPTIME_INTERVAL_SECONDS:-30}"
threshold="${UPTIME_FAILURES_BEFORE_ALERT:-3}"
timeout="${UPTIME_TIMEOUT_SECONDS:-5}"
label="${ALERT_LABEL:-agustina-bermejo}"
once="${UPTIME_RUN_ONCE:-false}"
cert_host="${UPTIME_CERT_HOST:-}"
cert_warn_days="${UPTIME_CERT_WARN_DAYS:-14}"
cert_check_every="${UPTIME_CERT_CHECK_EVERY_SECONDS:-86400}"

json_escape() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g' | tr '\n' ' '
}

notify() {
  local message="[$label] $1"
  echo "$(date -u +%FT%TZ) ALERT: $message"
  if [ -n "${ALERT_WEBHOOK_URL:-}" ]; then
    curl -fsS -m 15 -H 'Content-Type: application/json' \
      -d "$(printf '{"text":"%s","content":"%s"}' "$(json_escape "$message")" "$(json_escape "$message")")" \
      "$ALERT_WEBHOOK_URL" > /dev/null || echo "webhook notification failed"
  fi
  if [ -n "${ALERT_TELEGRAM_BOT_TOKEN:-}" ] && [ -n "${ALERT_TELEGRAM_CHAT_ID:-}" ]; then
    curl -fsS -m 15 "https://api.telegram.org/bot${ALERT_TELEGRAM_BOT_TOKEN}/sendMessage" \
      --data-urlencode "chat_id=${ALERT_TELEGRAM_CHAT_ID}" --data-urlencode "text=${message}" > /dev/null || echo "telegram notification failed"
  fi
}

check_certificate() {
  [ -n "$cert_host" ] || return 0
  local certificate expiry
  certificate="$(openssl s_client -servername "${cert_host%%:*}" -connect "$cert_host" < /dev/null 2> /dev/null | openssl x509 2> /dev/null)"
  if [ -z "$certificate" ]; then
    notify "CERTIFICADO: no se pudo leer el certificado de $cert_host"
    return 0
  fi
  if ! printf '%s\n' "$certificate" | openssl x509 -noout -checkend "$((cert_warn_days * 86400))" > /dev/null 2>&1; then
    expiry="$(printf '%s\n' "$certificate" | openssl x509 -noout -enddate 2> /dev/null)"
    notify "CERTIFICADO POR VENCER: el de $cert_host vence en menos de $cert_warn_days dias ($expiry)"
  fi
}

failures=0
down_since=""
last_cert_check=0
echo "uptime-check: $url every ${interval}s, alert after $threshold consecutive failures"

while true; do
  now="$(date +%s)"
  if [ $((now - last_cert_check)) -ge "$cert_check_every" ]; then
    last_cert_check="$now"
    check_certificate
  fi
  if curl -fsS -m "$timeout" -o /dev/null "$url" 2> /dev/null; then
    if [ -n "$down_since" ]; then
      notify "RECUPERADO: $url responde de nuevo (caido desde $down_since)"
      down_since=""
    fi
    failures=0
    if [ -n "${UPTIME_HEARTBEAT_URL:-}" ]; then
      curl -fsS -m 10 "$UPTIME_HEARTBEAT_URL" > /dev/null || echo "heartbeat ping failed"
    fi
  else
    failures=$((failures + 1))
    echo "$(date -u +%FT%TZ) check failed ($failures/$threshold)"
    if [ "$failures" -eq "$threshold" ]; then
      down_since="$(date -u +%FT%TZ)"
      notify "CAIDA: $url no responde ($threshold chequeos seguidos fallaron)"
    fi
  fi
  [ "$once" = "true" ] && exit 0
  sleep "$interval"
done
