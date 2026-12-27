#!/usr/bin/env bash
set -uo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

check() {
  if [ "$2" = "$3" ]; then
    echo "ok   $1"
  else
    failures=$((failures + 1))
    echo "FAIL $1"
    echo "  esperado: $2"
    echo "  obtenido: $3"
  fi
}

mkdir -p "$work/bin"
cat > "$work/bin/curl" <<'SH'
#!/usr/bin/env bash
args="$*"
case "$args" in
  *api.telegram.org*) echo telegram >> "$FAKE_DIR/notifications" ;;
  *ipify*|*ifconfig*) [ "$FAKE_PUSH" = "noip" ] || echo "203.0.113.7" ;;
  *update.dedyn.io*)
    out=""
    while [ $# -gt 0 ]; do [ "$1" = "-o" ] && out="$2"; shift; done
    if [ "$FAKE_PUSH" = "fail" ]; then echo "badauth" > "$out"; printf '401'; else echo "good" > "$out"; printf '200'; fi ;;
esac
exit 0
SH
chmod +x "$work/bin/curl"
printf 'token-de-prueba' > "$work/token"

run_loop() {
  rm -f "$work/notifications" "$work/last_ip"
  PATH="$work/bin:$PATH" FAKE_DIR="$work" FAKE_PUSH="$1" DDNS_DOMAIN=test.dedyn.io DDNS_TOKEN_FILE="$work/token" \
    DDNS_STATE_FILE="$work/last_ip" DDNS_INTERVAL_SECONDS=0 DDNS_MAX_ITERATIONS="$2" \
    ALERT_TELEGRAM_BOT_TOKEN=t ALERT_TELEGRAM_CHAT_ID=c bash "$here/update.sh" > "$work/output.log" 2>&1
  grep -c telegram "$work/notifications" 2> /dev/null || echo 0
}

check "dos fallos seguidos no avisan" "0" "$(run_loop fail 2)"
check "tres fallos seguidos avisan una sola vez" "1" "$(run_loop fail 5)"
check "el aviso dice cuantas veces fallo" "1" "$(grep -c 'no se pudo actualizar 3 veces seguidas' "$work/output.log")"
check "sin fuentes de IP que coincidan tambien se avisa" "1" "$(run_loop noip 3)"
check "una actualizacion exitosa no avisa" "0" "$(run_loop ok 3)"

[ "$failures" -eq 0 ] && echo "todos los chequeos pasaron"
exit "$failures"
