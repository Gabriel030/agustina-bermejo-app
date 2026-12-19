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

new_scenario() {
  scenario="$work_dir/$1"
  mkdir -p "$scenario/repo/deploy"
  cp "$script_dir/maintenance.sh" "$script_dir/deploy-common.sh" "$scenario/repo/deploy/"
  : > "$scenario/repo/deploy/.env"
  export MAINTENANCE_DIR="$scenario/flag"
  output="$scenario/output.txt"
}

run_maintenance() {
  (cd "$scenario/repo" && bash deploy/maintenance.sh "$@") > "$output" 2>&1
  status=$?
  export status
}

new_scenario on-without-message
run_maintenance on
expect "on exits 0 and creates the flag" '[ "$status" -eq 0 ] && [ -f "$MAINTENANCE_DIR/ON" ]'
expect "on without a message writes an empty MESSAGE" '[ -f "$MAINTENANCE_DIR/MESSAGE" ] && [ ! -s "$MAINTENANCE_DIR/MESSAGE" ]'
expect "on tells how to turn it off" 'grep -q "maintenance.sh off" "$output"'
expect "on leaves no temporary files behind" '[ "$(ls -A "$MAINTENANCE_DIR" | wc -l)" -eq 2 ]'
expect "flag files are readable by the Caddy container" '[ "$(stat -c %a "$MAINTENANCE_DIR/ON")" = 644 ] && [ "$(stat -c %a "$MAINTENANCE_DIR/MESSAGE")" = 644 ]'

run_maintenance on
expect "on is idempotent" '[ "$status" -eq 0 ] && [ -f "$MAINTENANCE_DIR/ON" ]'

run_maintenance on --message "Volvemos a las 18:00"
expect "on with a message stores it" '[ "$(cat "$MAINTENANCE_DIR/MESSAGE")" = "Volvemos a las 18:00" ]'
run_maintenance on
expect "on without a message keeps the previous message" '[ "$(cat "$MAINTENANCE_DIR/MESSAGE")" = "Volvemos a las 18:00" ]'

run_maintenance status
expect "status reports PRENDIDO with the message" '[ "$status" -eq 0 ] && grep -q "PRENDIDO" "$output" && grep -q "Volvemos a las 18:00" "$output"'

run_maintenance off
expect "off removes the flag and the message" '[ "$status" -eq 0 ] && [ ! -e "$MAINTENANCE_DIR/ON" ] && [ ! -e "$MAINTENANCE_DIR/MESSAGE" ]'
run_maintenance off
expect "off is idempotent" '[ "$status" -eq 0 ]'
run_maintenance status
expect "status reports APAGADO" '[ "$status" -eq 0 ] && grep -q "APAGADO" "$output"'

new_scenario html-escaping
run_maintenance on --message '<script>alert("x")</script> & '"'"'y'"'"
expect "message is HTML-escaped" '[ "$(cat "$MAINTENANCE_DIR/MESSAGE")" = "&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt; &amp; &#39;y&#39;" ]'

new_scenario newlines-and-control
run_maintenance on --message "$(printf 'linea1\nlinea2\r\tfin\001')"
expect "newlines and control characters collapse into a single line" '[ "$(wc -l < "$MAINTENANCE_DIR/MESSAGE")" -eq 0 ] && ! grep -q "$(printf "\001")" "$MAINTENANCE_DIR/MESSAGE" && grep -q "linea1 linea2" "$MAINTENANCE_DIR/MESSAGE"'

new_scenario long-message
run_maintenance on --message "$(printf 'a%.0s' $(seq 1 500))"
expect "message is cut to 300 characters" '[ "$(wc -c < "$MAINTENANCE_DIR/MESSAGE")" -eq 300 ]'

new_scenario template-delimiters
run_maintenance on --message '{{ readFile "/etc/passwd" }}'
expect "template delimiters are stored as plain text and never evaluated by the script" '[ "$status" -eq 0 ] && grep -q "readFile" "$MAINTENANCE_DIR/MESSAGE"'

new_scenario directory-from-env-file
unset MAINTENANCE_DIR
printf 'MAINTENANCE_DIR=%s/from-env\n' "$scenario" > "$scenario/repo/deploy/.env"
run_maintenance on
expect "MAINTENANCE_DIR is read from the env file" '[ "$status" -eq 0 ] && [ -f "$scenario/from-env/ON" ]'

new_scenario default-directory
unset MAINTENANCE_DIR
run_maintenance on
expect "the default directory is deploy/maintenance in the repo" '[ "$status" -eq 0 ] && [ -f "$scenario/repo/deploy/maintenance/ON" ]'

new_scenario bad-usage
run_maintenance
expect "no action fails with usage" '[ "$status" -eq 2 ]'
run_maintenance blink
expect "unknown action fails" '[ "$status" -eq 2 ]'
run_maintenance off --message "x"
expect "--message only works with on" '[ "$status" -ne 0 ] && grep -q "solo se usa con" "$output"'
run_maintenance on --message
expect "--message without text fails" '[ "$status" -ne 0 ]'

echo
echo "RESULTADO: $passed OK, $failed fallidos"
[ "$failed" -eq 0 ]
