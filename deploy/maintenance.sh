#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$script_dir/.." && pwd)"
# shellcheck source=deploy/deploy-common.sh
. "$script_dir/deploy-common.sh"

usage() {
  cat <<'USAGE'
Uso: deploy/maintenance.sh on [--message "texto"] | off | status [--env-file deploy/.env]

Prende o apaga el modo mantenimiento sin reiniciar nada: Caddy lee el archivo ON en cada pedido.
Con el modo prendido, los usuarios ven una página de aviso (503) y la API responde 503 con el código
MAINTENANCE_MODE. Siguen pasando /healthz, /api/actuator/health y las IP de MAINTENANCE_BYPASS_IPS
(por defecto la VPN 100.64.0.0/10, el propio servidor 127.0.0.1 y la red de Docker 172.16.0.0/12), para que el
administrador pruebe mientras los demás ven el aviso.
Variables:
  MAINTENANCE_DIR   carpeta del servidor montada solo-lectura en Caddy (por defecto deploy/maintenance)
Opciones:
  --message "texto"  mensaje opcional bajo el aviso (hasta 300 caracteres, una sola línea)
Es idempotente: prender lo ya prendido o apagar lo ya apagado no falla.
USAGE
}

action=""
message=""
has_message=false

while [ $# -gt 0 ]; do
  case "$1" in
    on|off|status) [ -z "$action" ] || { usage >&2; exit 2; }; action="$1" ;;
    --message) [ $# -ge 2 ] || die "--message necesita un texto"; message="$2"; has_message=true; shift ;;
    --env-file) [ $# -ge 2 ] || die "--env-file necesita un valor"; ENV_FILE="$2"; shift ;;
    -h|--help) usage; exit 0 ;;
    -*) echo "Opción desconocida: $1" >&2; usage >&2; exit 2 ;;
    *) usage >&2; exit 2 ;;
  esac
  shift
done
[ -n "$action" ] || { usage >&2; exit 2; }
if [ "$has_message" = true ] && [ "$action" != on ]; then
  die "--message solo se usa con 'on'."
fi

ENV_FILE="$(absolute_path "$ENV_FILE")"
dir="$(maintenance_dir)"

case "$action" in
  on)
    if [ "$has_message" = true ]; then
      maintenance_on "$message"
    else
      maintenance_on
    fi
    say "Modo mantenimiento PRENDIDO (carpeta $dir)."
    say "Para apagarlo: deploy/maintenance.sh off"
    ;;
  off)
    maintenance_off
    say "Modo mantenimiento APAGADO (carpeta $dir)."
    ;;
  status)
    if [ -f "$dir/ON" ]; then
      say "Modo mantenimiento: PRENDIDO desde $(date -r "$dir/ON" '+%Y-%m-%d %H:%M:%S')"
      if [ -s "$dir/MESSAGE" ]; then
        say "Mensaje (ya escapado para HTML): $(cat "$dir/MESSAGE")"
      else
        say "Mensaje: ninguno"
      fi
    else
      say "Modo mantenimiento: APAGADO"
    fi
    ;;
esac
