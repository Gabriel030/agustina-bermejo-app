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
exit 0
SH
cat > "$work/bin/openssl" <<'SH'
#!/usr/bin/env bash
case "$1" in
  s_client) [ "$FAKE_CERT" = "unreadable" ] || echo "CERTIFICADO" ;;
  x509)
    case "$*" in
      *-checkend*) [ "$FAKE_CERT" != "expiring" ] ;;
      *-enddate*) echo "notAfter=Jan  1 00:00:00 2027 GMT" ;;
      *) cat ;;
    esac ;;
esac
SH
chmod +x "$work/bin/curl" "$work/bin/openssl"

run_check() {
  PATH="$work/bin:$PATH" FAKE_CERT="$1" UPTIME_RUN_ONCE=true UPTIME_CERT_HOST="${2-app.example.org:443}" bash "$here/check.sh" 2>&1
}

check "un certificado lejos del vencimiento no avisa" "0" "$(run_check valid | grep -c 'CERTIFICADO')"
check "un certificado por vencer avisa con la fecha de vencimiento" "1" "$(run_check expiring | grep -c 'CERTIFICADO POR VENCER.*notAfter=Jan  1 00:00:00 2027 GMT')"
check "un certificado ilegible avisa" "1" "$(run_check unreadable | grep -c 'CERTIFICADO: no se pudo leer')"
check "sin UPTIME_CERT_HOST no se chequea el certificado" "0" "$(run_check expiring '' | grep -c 'CERTIFICADO')"

[ "$failures" -eq 0 ] && echo "todos los chequeos pasaron"
exit "$failures"
