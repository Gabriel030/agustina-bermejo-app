#!/usr/bin/env bash
set -uo pipefail

usage() {
  cat <<'USAGE'
Uso: deploy/tailscale/diagnose.sh

Solo lectura. Se corre en la PC servidor (con sudo para ufw e iptables) y junta lo que hace falta
para saber por qué un puerto del DEV responde desde el propio servidor pero no desde otro
dispositivo de la tailnet. No cambia nada.

Variables: DEV_PORTS (8080 8443), TS_BIN (tailscale), SS_BIN (ss), UFW_BIN (ufw), IPTABLES_BIN (iptables).
USAGE
}

case "${1:-}" in
  -h|--help) usage; exit 0 ;;
  "") ;;
  *) usage >&2; exit 2 ;;
esac

ts_bin="${TS_BIN:-tailscale}"
ss_bin="${SS_BIN:-ss}"
ufw_bin="${UFW_BIN:-ufw}"
iptables_bin="${IPTABLES_BIN:-iptables}"
dev_ports="${DEV_PORTS:-8080 8443}"

section() { printf '\n== %s ==\n' "$1"; }

section "1. Tailscale"
if command -v "$ts_bin" >/dev/null 2>&1; then
  "$ts_bin" version 2>&1 | head -n1
  "$ts_bin" ip -4 2>&1 | head -n1
  "$ts_bin" status 2>&1 | head -n15
  echo "Los nodos «Shared in» pertenecen a otra cuenta: las reglas de acceso las manda la cuenta dueña."
else
  echo "tailscale no está instalado"
fi

section "2. Quién escucha en los puertos del DEV"
for port in $dev_ports; do
  "$ss_bin" -ltn "sport = :$port" 2>&1 | tail -n +2
done

section "3. ufw (reglas sobre tailscale0)"
if command -v "$ufw_bin" >/dev/null 2>&1; then
  "$ufw_bin" status verbose 2>&1 | grep -E 'Status|Default|tailscale0|ALLOW|DENY' || echo "sin salida (¿falta sudo?)"
else
  echo "ufw no está instalado"
fi

section "4. iptables (cadena DOCKER-USER)"
if command -v "$iptables_bin" >/dev/null 2>&1; then
  "$iptables_bin" -S DOCKER-USER 2>&1 | head -n20
else
  echo "iptables no está instalado"
fi

section "5. Cómo leer esto"
cat <<'GUIDE'
- Si en (2) el puerto escucha en la IP 100.x y desde el servidor responde, pero desde la Mac da
  timeout mientras el 22 funciona: la causa más probable son las reglas de acceso de la cuenta
  dueña del nodo (Access controls), no el servidor. Pedir al administrador de esa cuenta el
  bloque del runbook (docs/deploy/tailscale.md, sección «Reglas de acceso»).
- Si en (3) hay reglas sobre tailscale0 que solo abren el 22, o en (4) hay un DROP, el bloqueo es
  del servidor: agregar la regla del runbook.
- Desde la Mac: `tailscale ping <nombre>` (debe contestar) y `nc -vz <IP 100.x> 8080`.
GUIDE
