#!/usr/bin/env bash
set -uo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work_dir="$(mktemp -d)"
trap 'rm -rf "$work_dir"' EXIT

exec < /dev/null
passed=0
failed=0
ORIGINAL_PATH="$PATH"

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

make_stubs() {
  local bin="$1"
  mkdir -p "$bin"
  cat > "$bin/docker" <<'STUB'
#!/usr/bin/env bash
echo "docker $*" >> "$STUB_DIR/calls.log"
case "$1" in
  --version) echo "Docker version 27.0.0, build abc" ;;
  compose) [ "$STUB_NO_COMPOSE" = 1 ] && exit 1; echo "2.29.0" ;;
  ps) printf '%s\n' "$STUB_PS" ;;
esac
exit 0
STUB
  cat > "$bin/ss" <<'STUB'
#!/usr/bin/env bash
printf '%s\n' "State Recv-Q Send-Q Local Address:Port Peer Address:Port Process"
printf '%s\n' "$STUB_SS"
STUB
  cat > "$bin/ufw" <<'STUB'
#!/usr/bin/env bash
printf '%s\n' "$STUB_UFW"
STUB
  cat > "$bin/timedatectl" <<'STUB'
#!/usr/bin/env bash
case "$*" in
  *Timezone*) echo "America/Argentina/Buenos_Aires" ;;
  *NTPSynchronized*) echo "$STUB_NTP" ;;
esac
STUB
  cat > "$bin/iptables" <<'STUB'
#!/usr/bin/env bash
case "$*" in
  *DOCKER*) [ "$STUB_DOCKER_CHAIN" = 1 ] || exit 1 ;;
esac
exit 0
STUB
  chmod +x "$bin"/*
}

new_scenario() {
  scenario="$work_dir/$1"
  mkdir -p "$scenario/repo/deploy" "$scenario/backups" "$scenario/stubs"
  cp "$script_dir/preflight.sh" "$script_dir/deploy-common.sh" "$scenario/repo/deploy/"
  cat > "$scenario/repo/deploy/.env" <<'ENV'
SITE_ADDRESS=:80
APP_VERSION=abc123456789
POSTGRES_PASSWORD=never-printed-secret
JWT_SECRET=never-printed-jwt
BROADCAST_UNSUBSCRIBE_SECRET=x1
MFA_ENCRYPTION_KEY=never-printed-mfa
CORS_ALLOWED_ORIGINS=http://192.168.1.10
FRONTEND_BASE_URL=http://192.168.1.10
BACKEND_BASE_URL=http://192.168.1.10
MAIL_FROM_ADDRESS=a@example.com
TRANSACTIONAL_MAIL_PROVIDER=mock
ENV
  make_stubs "$scenario/bin"
  : > "$scenario/stubs/calls.log"
  export STUB_DIR="$scenario/stubs"
  export STUB_DOCKER_CHAIN=1
  export PATH="$scenario/bin:$ORIGINAL_PATH"
  export BACKUP_DIR="$scenario/backups"
  export DEPLOY_MIN_FREE_MB=1
  export STUB_NO_COMPOSE=0 STUB_NTP=yes
  export STUB_PS="caddy|0.0.0.0:80->80/tcp, :::80->80/tcp
postgres|5432/tcp
backend|8080/tcp
grafana|127.0.0.1:3001->3000/tcp
prometheus|9090/tcp"
  export STUB_SS="LISTEN 0 128 100.101.102.103:22 0.0.0.0:* users:((\"sshd\",pid=1))
LISTEN 0 4096 0.0.0.0:80 0.0.0.0:*"
  export STUB_UFW="Status: active
22/tcp on tailscale0       ALLOW       Anywhere"
  output="$scenario/output.txt"
}

run_preflight() {
  (cd "$scenario/repo" && bash deploy/preflight.sh "$@") > "$output" 2>&1
  status=$?
  export status
}

new_scenario green
run_preflight
expect "a healthy installation is VERDE with exit 0" '[ "$status" -eq 0 ] && grep -q "RESULTADO: VERDE" "$output"'
expect "it never prints variable values" '! grep -qE "never-printed|x1$" "$output"'
expect "it only reads: no docker command other than version, compose version and ps" '! grep -vE "^docker (--version|compose version|ps)" "$STUB_DIR/calls.log" | grep -q .'
expect "it warns about the mock mail provider without failing" 'grep -q "AVISO.*TRANSACTIONAL_MAIL_PROVIDER=mock" "$output"'

new_scenario no-docker
mkdir -p "$scenario/bin-minimal"
for tool in bash dirname awk grep df date sed cat head tail tr realpath; do
  ln -sf "$(command -v "$tool")" "$scenario/bin-minimal/$tool"
done
export PATH="$scenario/bin-minimal"
run_preflight
expect "missing Docker is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  Docker no está instalado" "$output" && grep -q "RESULTADO: ROJO" "$output"'
export PATH="$ORIGINAL_PATH"

new_scenario no-compose
STUB_NO_COMPOSE=1 run_preflight
expect "missing Compose v2 is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  Falta Docker Compose v2" "$output"'

new_scenario missing-backup-dir
BACKUP_DIR="$scenario/nope" run_preflight
expect "a missing BACKUP_DIR is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  BACKUP_DIR" "$output"'
new_scenario unset-backup-dir
unset BACKUP_DIR
run_preflight
expect "an unset BACKUP_DIR is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  Falta la variable BACKUP_DIR" "$output"'
new_scenario low-disk
DEPLOY_MIN_FREE_MB=999999999 run_preflight
expect "low free space is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  Poco espacio" "$output"'

new_scenario missing-variable
sed -i '/^MFA_ENCRYPTION_KEY=/d; s/^JWT_SECRET=.*/JWT_SECRET=/' "$scenario/repo/deploy/.env"
run_preflight
expect "empty or absent required variables are named and ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  Variables obligatorias.*JWT_SECRET.*MFA_ENCRYPTION_KEY" "$output" && ! grep -q "never-printed" "$output"'
new_scenario unknown-mail-provider
sed -i 's/^TRANSACTIONAL_MAIL_PROVIDER=.*/TRANSACTIONAL_MAIL_PROVIDER=other/' "$scenario/repo/deploy/.env"
run_preflight
expect "an unknown mail provider is ROJO" '[ "$status" -eq 1 ] && grep -q "TRANSACTIONAL_MAIL_PROVIDER no es válido" "$output"'

new_scenario legacy-mail-limits
printf '%s\n' BROADCAST_OLD_DAILY_LIMIT=900 >> "$scenario/repo/deploy/.env"
run_preflight
expect "a mail limit with an old name is warned" 'grep -q "AVISO.*BROADCAST_MAIL_DAILY_LIMIT" "$output"'

new_scenario smtp-needs-smtp-settings
sed -i 's/^TRANSACTIONAL_MAIL_PROVIDER=.*/TRANSACTIONAL_MAIL_PROVIDER=smtp/' "$scenario/repo/deploy/.env"
run_preflight
expect "provider smtp requires the SMTP settings" '[ "$status" -eq 1 ] && grep -q "MAIL_SMTP_HOST" "$output" && grep -q "MAIL_HOURLY_LIMIT" "$output"'
new_scenario smtp-complete
sed -i 's/^TRANSACTIONAL_MAIL_PROVIDER=.*/TRANSACTIONAL_MAIL_PROVIDER=smtp/' "$scenario/repo/deploy/.env"
printf '%s\n' MAIL_SMTP_HOST=smtp.example.com MAIL_SMTP_PORT=587 MAIL_SMTP_ENCRYPTION=starttls MAIL_SMTP_USERNAME=a@example.com MAIL_SMTP_PASSWORD=never-printed-smtp MAIL_HOURLY_LIMIT=100 >> "$scenario/repo/deploy/.env"
run_preflight
expect "provider smtp with its settings loaded passes the variable check" 'grep -q "OK .*Variables obligatorias presentes" "$output" && ! grep -q "never-printed" "$output"'

new_scenario postgres-published
STUB_PS="postgres|0.0.0.0:5432->5432/tcp
backend|8080/tcp" run_preflight
expect "a published Postgres port is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  El servicio postgres publica puertos" "$output"'
new_scenario backend-published
STUB_PS="backend|0.0.0.0:8080->8080/tcp" run_preflight
expect "a published backend port is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  El servicio backend publica puertos" "$output"'
new_scenario grafana-on-lan
STUB_PS="grafana|0.0.0.0:3001->3000/tcp, :::3001->3000/tcp" run_preflight
expect "Grafana exposed to the LAN is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  El servicio grafana está expuesto" "$output"'
new_scenario prometheus-on-lan
STUB_PS="prometheus|0.0.0.0:9090->9090/tcp" run_preflight
expect "Prometheus exposed to the LAN is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  El servicio prometheus está expuesto" "$output"'
new_scenario grafana-on-vpn
STUB_PS="grafana|100.101.102.103:3001->3000/tcp" run_preflight
expect "Grafana published only on the VPN address is accepted" '[ "$status" -eq 0 ]'

new_scenario ssh-on-lan
STUB_SS="LISTEN 0 128 0.0.0.0:22 0.0.0.0:* users:((\"sshd\",pid=1))" STUB_UFW="Status: inactive" run_preflight
expect "SSH on every interface without a firewall is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  SSH escucha en todas las interfaces" "$output"'
new_scenario ssh-wildcard-with-ufw-only-vpn
STUB_SS="LISTEN 0 128 0.0.0.0:22 0.0.0.0:* users:((\"sshd\",pid=1))" run_preflight
expect "SSH on every interface but limited by ufw to the VPN interface is OK" '[ "$status" -eq 0 ] && grep -q "OK     SSH escucha en todas las interfaces pero ufw" "$output"'
new_scenario ssh-wildcard-with-ufw-open
STUB_SS="LISTEN 0 128 *:22 *:*" STUB_UFW="Status: active
22/tcp                     ALLOW       Anywhere" run_preflight
expect "SSH open to Anywhere in ufw is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  SSH escucha" "$output"'

new_scenario ufw-inactive
STUB_UFW="Status: inactive" run_preflight
expect "an inactive ufw is only an AVISO" '[ "$status" -eq 0 ] && grep -q "AVISO  ufw" "$output"'

new_scenario ntp-off
STUB_NTP=no run_preflight
expect "a clock out of sync is ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  El reloj no está sincronizado" "$output"'
expect "the time zone is reported" 'grep -q "Zona horaria: America/Argentina/Buenos_Aires" "$output"'

new_scenario docker-network-rules-missing
STUB_DOCKER_CHAIN=0 run_preflight
expect "missing Docker network rules are ROJO" '[ "$status" -eq 1 ] && grep -q "FALLO  Faltan las reglas de red de Docker" "$output"'

new_scenario unknown-option
run_preflight --bogus
expect "an unknown option exits 2" '[ "$status" -eq 2 ]'

echo
echo "RESULTADO: $passed OK, $failed fallidos"
[ "$failed" -eq 0 ]
