#!/usr/bin/env bash
set -uo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work_dir="$(mktemp -d)"
trap 'rm -rf "$work_dir"' EXIT
exec < /dev/null

passed=0
failed=0

expect() {
  local name="$1" condition="$2"
  if eval "$condition"; then
    echo "OK     $name"
    passed=$((passed + 1))
  else
    echo "FALLO  $name"
    failed=$((failed + 1))
  fi
}

bin="$work_dir/bin"
mkdir -p "$bin"
cat > "$bin/tailscale" <<'STUB'
#!/usr/bin/env bash
echo "tailscale $*" >> "$STUB_DIR/calls.log"
case "$1" in
  status)
    printf '{"BackendState": "%s", "Self": {"DNSName": "servidor-instituto.tail1234.ts.net."}}\n' "${STUB_STATE:-Running}"
    ;;
esac
exit 0
STUB
cat > "$bin/curl" <<'STUB'
#!/usr/bin/env bash
[ "${STUB_DEV_UP:-1}" = 1 ]
STUB
cat > "$bin/ss" <<'STUB'
#!/usr/bin/env bash
printf 'State Recv-Q Send-Q Local Address:Port\nLISTEN 0 4096 100.120.176.45:8080\n'
STUB
chmod +x "$bin"/*

run_serve() {
  : > "$work_dir/calls.log"
  STUB_DIR="$work_dir" PATH="$bin:$PATH" TS_BIN="$bin/tailscale" CURL_BIN="$bin/curl" \
    STAGING_ENV_FILE="$work_dir/staging.env" bash "$script_dir/serve-dev.sh" "$@" > "$work_dir/out.txt" 2> "$work_dir/err.txt"
}

: > "$work_dir/staging.env"

run_serve apply
expect "apply publishes https 443 toward the loopback port" \
  "grep -q 'tailscale serve --bg --https=443 http://127.0.0.1:8088' '$work_dir/calls.log'"
expect "apply prints the passkey rp id without the trailing dot" \
  "grep -q '^  PASSKEY_RP_ID=servidor-instituto.tail1234.ts.net\$' '$work_dir/out.txt'"
expect "apply prints https origins and secure refresh cookie" \
  "grep -q 'PASSKEY_ALLOWED_ORIGINS=https://servidor-instituto.tail1234.ts.net\$' '$work_dir/out.txt' && grep -q 'REFRESH_COOKIE_SECURE=true' '$work_dir/out.txt'"

run_serve apply
first_calls="$(grep -c "serve --bg" "$work_dir/calls.log")"; export first_calls
expect "apply twice issues the same single serve command each time" "[ '$first_calls' = 1 ]"

STUB_STATE=NeedsLogin run_serve apply
expect "apply fails when tailscale is not running" "[ ! -s '$work_dir/calls.log' ] || ! grep -q 'serve --bg' '$work_dir/calls.log'"

STUB_DEV_UP=0 run_serve apply; code=$?
expect "apply fails when the dev caddy does not answer on loopback" "[ '$code' != 0 ] && grep -q 'docker-compose.tailscale.yml' '$work_dir/err.txt'"

echo 'STAGING_SPRING_PROFILES=prod,local,demo' > "$work_dir/staging.env"
run_serve apply --funnel; code=$?
expect "funnel is refused while demo accounts are enabled" "[ '$code' != 0 ] && ! grep -q 'funnel' '$work_dir/calls.log'"

run_serve apply --funnel --allow-demo-accounts
expect "funnel is allowed with the explicit flag" "grep -q 'tailscale funnel --bg --https=443' '$work_dir/calls.log'"

echo 'STAGING_SPRING_PROFILES=prod' > "$work_dir/staging.env"
run_serve apply --funnel
expect "funnel is allowed without demo accounts" "grep -q 'tailscale funnel --bg --https=443' '$work_dir/calls.log'"

run_serve off
expect "off removes serve and funnel on the https port" \
  "grep -q 'tailscale serve --https=443 off' '$work_dir/calls.log' && grep -q 'tailscale funnel --https=443 off' '$work_dir/calls.log'"

run_serve bogus; code=$?
expect "unknown option exits 2" "[ '$code' = 2 ]"

STUB_DIR="$work_dir" PATH="$bin:$PATH" TS_BIN="$bin/tailscale" SS_BIN="$bin/ss" UFW_BIN="$work_dir/nope" IPTABLES_BIN="$work_dir/nope" \
  bash "$script_dir/diagnose.sh" > "$work_dir/diag.txt" 2>&1
expect "diagnose prints every section and changes nothing" \
  "grep -q '== 1. Tailscale' '$work_dir/diag.txt' && grep -q '== 5. Cómo leer esto' '$work_dir/diag.txt' && grep -q '100.120.176.45:8080' '$work_dir/diag.txt' && ! grep -qE 'serve|funnel|up ' '$work_dir/calls.log'"

echo
echo "$passed pasaron, $failed fallaron"
[ "$failed" = 0 ]
