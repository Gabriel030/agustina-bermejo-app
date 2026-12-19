#!/bin/sh
set -eu

config=/tmp/alertmanager.yml
digest_start="${ALERT_DIGEST_START:-08:00}"
digest_end="${ALERT_DIGEST_END:-09:00}"
digest_timezone="${ALERT_DIGEST_TIMEZONE:-America/Argentina/Buenos_Aires}"

if [ -n "${ALERT_WEBHOOK_URL:-}" ]; then
  printf '%s' "$ALERT_WEBHOOK_URL" > /tmp/webhook_url
fi

if [ -n "${ALERT_TELEGRAM_BOT_TOKEN:-}" ] && [ -n "${ALERT_TELEGRAM_CHAT_ID:-}" ]; then
  printf '%s' "$ALERT_TELEGRAM_BOT_TOKEN" > /tmp/telegram_token
fi

if [ -n "${ALERT_WATCHDOG_URL:-}" ]; then
  printf '%s' "$ALERT_WATCHDOG_URL" > /tmp/watchdog_url
fi

channels() {
  resolved="$1"
  body=""
  if [ -n "${ALERT_WEBHOOK_URL:-}" ]; then
    body="${body}
    webhook_configs:
      - url_file: /tmp/webhook_url
        send_resolved: ${resolved}"
  fi
  if [ -n "${ALERT_TELEGRAM_BOT_TOKEN:-}" ] && [ -n "${ALERT_TELEGRAM_CHAT_ID:-}" ]; then
    body="${body}
    telegram_configs:
      - bot_token_file: /tmp/telegram_token
        chat_id: ${ALERT_TELEGRAM_CHAT_ID}
        send_resolved: ${resolved}"
  fi
  printf '%s' "$body"
}

critical_body="$(channels true)"
digest_body="$(channels false)"

if [ -z "$critical_body" ]; then
  echo "WARNING: no hay ALERT_WEBHOOK_URL ni Telegram configurados: las alertas se evaluan pero no se envian a nadie"
fi

if [ -n "${ALERT_WATCHDOG_URL:-}" ]; then
  heartbeat_route="receiver: heartbeat"
  heartbeat_receiver="  - name: heartbeat
    webhook_configs:
      - url_file: /tmp/watchdog_url
        send_resolved: false"
else
  echo "INFO: ALERT_WATCHDOG_URL vacio: el latido (regla Watchdog) no se envia a ningun monitor externo"
  heartbeat_route="receiver: discard"
  heartbeat_receiver=""
fi

cat > "$config" <<CONFIG
route:
  receiver: critical
  group_by: [alertname]
  group_wait: 30s
  group_interval: 5m
  repeat_interval: 4h
  routes:
    - matchers: [alertname="Watchdog"]
      ${heartbeat_route}
      group_by: [alertname]
      group_wait: 0s
      group_interval: 1m
      repeat_interval: 5m
    - matchers: [severity="warning"]
      receiver: digest
      group_by: [severity]
      group_wait: 30s
      group_interval: 15m
      repeat_interval: 24h
      active_time_intervals: [digest_window]
time_intervals:
  - name: digest_window
    time_intervals:
      - times:
          - start_time: "${digest_start}"
            end_time: "${digest_end}"
        location: ${digest_timezone}
receivers:
  - name: discard
  - name: critical${critical_body}
  - name: digest${digest_body}
${heartbeat_receiver}
CONFIG

exec /bin/alertmanager --config.file="$config" --storage.path=/alertmanager
