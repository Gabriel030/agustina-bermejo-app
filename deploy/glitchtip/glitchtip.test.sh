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
cat > "$bin/docker" <<'STUB'
#!/usr/bin/env bash
echo "docker $*" >> "$STUB_DIR/calls.log"
case "$*" in
  *"ps glitchtip --format"*) echo "${STUB_HEALTH:-healthy}" ;;
  *"ps -q"*) echo "abc123" ;;
esac
exit 0
STUB
cat > "$bin/openssl" <<'STUB'
#!/usr/bin/env bash
echo "valorAleatorio$RANDOM$RANDOM+/="
STUB
chmod +x "$bin"/*

run() {
  : > "$work_dir/calls.log"
  STUB_DIR="$work_dir" DOCKER_BIN="$bin/docker" OPENSSL_BIN="$bin/openssl" ENV_FILE="$work_dir/.env" WAIT_SECONDS=5 \
    bash "$script_dir/glitchtip.sh" "$@" > "$work_dir/out.txt" 2> "$work_dir/err.txt"
}

printf 'GLITCHTIP_SECRET_KEY=cambiar-por-una-clave\nGLITCHTIP_POSTGRES_PASSWORD=cambiar-por-una-contrasena\nOTRA=queda\n' > "$work_dir/.env"
run init
expect "init replaces both placeholders" "! grep -q 'cambiar-' '$work_dir/.env'"
expect "init keeps unrelated variables" "grep -q '^OTRA=queda\$' '$work_dir/.env'"
expect "init never prints the secrets" "! grep -q 'valorAleatorio' '$work_dir/out.txt'"
expect "generated values have no slash, plus or equals" "! grep -E '^GLITCHTIP_(SECRET_KEY|POSTGRES_PASSWORD)=.*[/+=]' '$work_dir/.env'"
expect "env file is mode 600" "[ \"\$(stat -f %Lp '$work_dir/.env' 2>/dev/null || stat -c %a '$work_dir/.env')\" = 600 ]"

cp "$work_dir/.env" "$work_dir/before.env"
run init
expect "init twice leaves the file unchanged" "cmp -s '$work_dir/.env' '$work_dir/before.env'"

printf 'GLITCHTIP_SECRET_KEY=cambiar-por-una-clave\nGLITCHTIP_POSTGRES_PASSWORD=real\n' > "$work_dir/.env"
run up; code=$?
expect "up refuses to start with a placeholder secret" "[ '$code' != 0 ] && ! grep -q ' up ' '$work_dir/calls.log'"

printf 'GLITCHTIP_SECRET_KEY=real1\nGLITCHTIP_POSTGRES_PASSWORD=real2\n' > "$work_dir/.env"
run up
expect "up starts only the two glitchtip services with the overlay" \
  "grep -q 'compose --env-file $work_dir/.env -f docker-compose.prod.yml -f deploy/glitchtip/docker-compose.glitchtip.yml up -d glitchtip-postgres glitchtip' '$work_dir/calls.log'"
expect "up reports healthy" "grep -q 'glitchtip healthy' '$work_dir/out.txt'"

STUB_HEALTH=starting run up; code=$?
expect "up fails when it never becomes healthy" "[ '$code' != 0 ] && grep -q 'no llegó a healthy' '$work_dir/err.txt'"

run internal-dsn 'https://abc123clave@glitchtip.example.test/7'
expect "internal-dsn rewrites the host and keeps key and id" "[ \"\$(cat '$work_dir/out.txt')\" = 'http://abc123clave@glitchtip:8000/7' ]"
run internal-dsn 'basura'; code=$?
expect "internal-dsn rejects a malformed dsn" "[ '$code' != 0 ]"

run bogus; code=$?
expect "unknown command exits 2" "[ '$code' = 2 ]"

echo
echo "$passed pasaron, $failed fallaron"
[ "$failed" = 0 ]
