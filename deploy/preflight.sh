#!/usr/bin/env bash
set -uo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$script_dir/.." && pwd)"
# shellcheck source=deploy/deploy-common.sh
. "$script_dir/deploy-common.sh"

usage() {
  cat <<'USAGE'
Uso: deploy/preflight.sh [--env-file deploy/.env]

Verificación de instalación de SOLO LECTURA: no cambia nada ni imprime valores de variables.
Correrla en la PC servidor antes del primer despliegue y después de cada cambio.
Variables:
  BACKUP_DIR           directorio de copias (obligatorio)
  DEPLOY_MIN_FREE_MB   espacio libre mínimo en BACKUP_DIR (por defecto 2048)
Salida: una línea por chequeo (OK / AVISO / FALLO) y un resumen VERDE o ROJO.
Código de salida: 0 = VERDE (los AVISO no lo tiñen de rojo), 1 = ROJO, 2 = uso incorrecto.
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --env-file) [ $# -ge 2 ] || die "--env-file necesita un valor"; ENV_FILE="$2"; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opción desconocida: $1" >&2; usage >&2; exit 2 ;;
  esac
  shift
done
ENV_FILE="$(absolute_path "$ENV_FILE")"
cd "$repo_root" || exit 1

oks=0
warns=0
fails=0
ok() { echo "OK     $*"; oks=$((oks + 1)); }
aviso() { echo "AVISO  $*"; warns=$((warns + 1)); }
fallo() { echo "FALLO  $*"; fails=$((fails + 1)); }

check_docker_present() {
  if ! command -v docker >/dev/null 2>&1; then
    fallo "Docker no está instalado o no está en el PATH"
    return
  fi
  ok "Docker presente: $(docker --version 2>/dev/null | head -n 1)"
  if docker compose version >/dev/null 2>&1; then
    ok "Docker Compose v2 presente: $(docker compose version --short 2>/dev/null | head -n 1)"
  else
    fallo "Falta Docker Compose v2 (el comando 'docker compose')"
  fi
}

check_backup_space() {
  local min_mb="${DEPLOY_MIN_FREE_MB:-2048}" free_kb
  if [ -z "${BACKUP_DIR:-}" ]; then
    fallo "Falta la variable BACKUP_DIR"
    return
  fi
  if [ ! -d "$BACKUP_DIR" ] || [ ! -w "$BACKUP_DIR" ]; then
    fallo "BACKUP_DIR ($BACKUP_DIR) no existe o no tiene permiso de escritura"
    return
  fi
  free_kb="$(df -Pk "$BACKUP_DIR" | awk 'NR==2 {print $4}')"
  if ! [[ "$free_kb" =~ ^[0-9]+$ ]]; then
    fallo "No se pudo medir el espacio libre en $BACKUP_DIR"
  elif [ $((free_kb / 1024)) -lt "$min_mb" ]; then
    fallo "Poco espacio en BACKUP_DIR: $((free_kb / 1024)) MB libres, se piden al menos $min_mb MB"
  else
    ok "Espacio en BACKUP_DIR: $((free_kb / 1024)) MB libres (mínimo $min_mb MB)"
  fi
}

check_required_variables() {
  local name missing="" required="SITE_ADDRESS APP_VERSION POSTGRES_PASSWORD JWT_SECRET BROADCAST_UNSUBSCRIBE_SECRET MFA_ENCRYPTION_KEY CORS_ALLOWED_ORIGINS FRONTEND_BASE_URL BACKEND_BASE_URL MAIL_FROM_ADDRESS"
  if [ ! -f "$ENV_FILE" ]; then
    fallo "No existe el archivo de entorno $ENV_FILE"
    return
  fi
  case "$(read_env_value TRANSACTIONAL_MAIL_PROVIDER)" in
    ""|smtp|mock) ;;
    *) fallo "TRANSACTIONAL_MAIL_PROVIDER no es válido (usar smtp o mock)" ;;
  esac
  if grep '^BROADCAST_[A-Z]*_\(DAILY_LIMIT\|RESERVED_FOR_TRANSACTIONAL\)=' "$ENV_FILE" | grep -qv '^BROADCAST_\(MAIL\|WHATSAPP\)_'; then
    aviso "Hay topes de correo con un nombre viejo: renombrarlos a BROADCAST_MAIL_DAILY_LIMIT y BROADCAST_MAIL_RESERVED_FOR_TRANSACTIONAL"
  fi
  if [ "$(read_env_value TRANSACTIONAL_MAIL_PROVIDER)" = smtp ]; then
    required="$required MAIL_SMTP_HOST MAIL_SMTP_PORT MAIL_SMTP_ENCRYPTION MAIL_SMTP_USERNAME MAIL_SMTP_PASSWORD MAIL_HOURLY_LIMIT"
  fi
  for name in $required; do
    [ -n "$(read_env_value "$name")" ] || missing="$missing $name"
  done
  if [ -n "$missing" ]; then
    fallo "Variables obligatorias vacías o ausentes en $ENV_FILE:$missing"
  else
    ok "Variables obligatorias presentes (solo se verifica que no estén vacías; no se imprimen valores)"
  fi
  if [ "$(read_env_value TRANSACTIONAL_MAIL_PROVIDER)" = mock ]; then
    aviso "TRANSACTIONAL_MAIL_PROVIDER=mock: no se envían mails reales (pasar a smtp cuando estén cargadas las claves)"
  fi
}

check_docker_network() {
  case "$(docker_network_rules_state)" in
    present) ok "Reglas de red de Docker presentes" ;;
    missing) fallo "Faltan las reglas de red de Docker (cadena DOCKER de iptables): reiniciar Docker antes de desplegar" ;;
    *) aviso "No se pudieron leer las reglas de iptables (correr como root para verificarlas)" ;;
  esac
}

published_ports() {
  docker ps --format '{{.Label "com.docker.compose.service"}}|{{.Ports}}' 2>/dev/null || true
}

check_published_ports() {
  local rows service ports bad
  command -v docker >/dev/null 2>&1 || return
  rows="$(published_ports)"
  for service in postgres backend; do
    bad="$(printf '%s\n' "$rows" | awk -F'|' -v s="$service" '$1 == s && $2 ~ /->/ {print $2}')"
    if [ -n "$bad" ]; then
      fallo "El servicio $service publica puertos al host ($bad): no debe publicar ninguno"
    else
      ok "El servicio $service no publica puertos"
    fi
  done
  for service in prometheus alertmanager grafana; do
    ports="$(printf '%s\n' "$rows" | awk -F'|' -v s="$service" '$1 == s {print $2}')"
    if grep -qE '(^|, )(0\.0\.0\.0|\[::\]|\*):[0-9]+->' <<< "$ports"; then
      fallo "El servicio $service está expuesto a toda la red ($ports): publicarlo solo en 127.0.0.1 o en la IP de la VPN"
    else
      ok "El servicio $service no está expuesto a la red del local"
    fi
  done
}

wildcard_listener() {
  awk -v p=":$1" '$1 == "LISTEN" && $4 ~ /^(0\.0\.0\.0|\*|\[::\]|::)/ && $4 ~ p"$" {found = 1} END {exit !found}'
}

check_ssh_listening() {
  local listeners
  if ! command -v ss >/dev/null 2>&1; then
    aviso "No hay 'ss': no se pudo verificar dónde escucha SSH"
    return
  fi
  listeners="$(ss -ltnp 2>/dev/null || true)"
  if ! printf '%s\n' "$listeners" | awk '$1 == "LISTEN" && $4 ~ /:22$/ {found = 1} END {exit !found}'; then
    aviso "Nadie escucha en el puerto 22 (¿SSH apagado o en otro puerto?)"
  elif printf '%s\n' "$listeners" | wildcard_listener 22; then
    if ufw_is_active && ! ufw_allows_ssh_from_anywhere; then
      ok "SSH escucha en todas las interfaces pero ufw solo lo deja pasar por una interfaz concreta"
    else
      fallo "SSH escucha en todas las interfaces de la red del local: dejarlo solo en la IP de la VPN (ListenAddress) o cerrar el 22 con ufw"
    fi
  else
    ok "SSH escucha solo en direcciones puntuales (VPN o loopback), no en toda la red"
  fi
}

ufw_status() {
  ufw status 2>/dev/null || true
}

ufw_is_active() {
  local status
  command -v ufw >/dev/null 2>&1 || return 1
  status="$(ufw_status)"
  grep -q '^Status: active' <<< "$status"
}

ufw_allows_ssh_from_anywhere() {
  local status
  status="$(ufw_status)"
  grep -qE '^22(/tcp)?[[:space:]]+ALLOW[[:space:]]+Anywhere' <<< "$status"
}

check_ufw() {
  if ! command -v ufw >/dev/null 2>&1; then
    aviso "ufw no está instalado: no hay firewall del servidor"
  elif ufw_is_active; then
    ok "ufw activo"
  else
    aviso "ufw instalado pero inactivo o sin permiso para leerlo (correr como root para verlo)"
  fi
}

check_time() {
  local zone synced
  if ! command -v timedatectl >/dev/null 2>&1; then
    aviso "No hay 'timedatectl': no se pudo verificar hora, zona ni NTP"
    return
  fi
  zone="$(timedatectl show -p Timezone --value 2>/dev/null || true)"
  synced="$(timedatectl show -p NTPSynchronized --value 2>/dev/null || true)"
  if [ -n "$zone" ]; then
    ok "Zona horaria: $zone; hora local: $(date '+%Y-%m-%d %H:%M:%S')"
  else
    aviso "No se pudo leer la zona horaria"
  fi
  if [ "$synced" = yes ]; then
    ok "Reloj sincronizado por NTP"
  else
    fallo "El reloj no está sincronizado por NTP (los tokens y las copias dependen de la hora)"
  fi
}

say "== Verificación de instalación (solo lectura) =="
check_docker_present
check_backup_space
check_required_variables
check_docker_network
check_published_ports
check_ssh_listening
check_ufw
check_time

say
if [ "$fails" -eq 0 ]; then
  say "RESULTADO: VERDE ($oks OK, $warns avisos)"
  exit 0
fi
say "RESULTADO: ROJO ($fails fallos, $warns avisos, $oks OK)"
exit 1
