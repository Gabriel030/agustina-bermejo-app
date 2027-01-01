#!/usr/bin/env bash
set -euo pipefail
umask 077

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TEMPLATE="$SCRIPT_DIR/.env.example"
DEFAULT_OUTPUT="$SCRIPT_DIR/.env"

usage() {
  cat <<'EOF'
Uso: deploy/provision-institute.sh <slug> <dominio> [--output <archivo>]

Arma el .env de un instituto nuevo a partir de deploy/.env.example, con los
secretos generados. No pisa un archivo que ya exista.

  slug       identificador corto, minúsculas, números y guiones (ej. escuela-norte)
  dominio    dominio público sin esquema (ej. escuela-norte.dedyn.io)
  --output   archivo de salida (por defecto deploy/.env)

Quedan para completar a mano: MAIL_SMTP_HOST, MAIL_SMTP_USERNAME, MAIL_SMTP_PASSWORD,
GOOGLE_OAUTH_CLIENT_ID, VITE_GOOGLE_CLIENT_ID, MP_ACCESS_TOKEN, MP_WEBHOOK_SECRET y APP_VERSION.
EOF
}

fail() {
  echo "Error: $1" >&2
  exit 1
}

generate_password() {
  openssl rand -base64 32 | tr -d '/+=\n'
}

generate_key() {
  openssl rand -base64 48 | tr -d '/+=\n'
}

set_variable() {
  local file="$1" name="$2" value="$3"
  if ! grep -Eq "^(# ?)?${name}=" "$file"; then
    fail "la variable ${name} no está en ${TEMPLATE}"
  fi
  sed -E -i.bak "s|^(# ?)?${name}=.*$|${name}=${value}|" "$file"
  rm -f "${file}.bak"
}

parse_arguments() {
  OUTPUT="$DEFAULT_OUTPUT"
  POSITIONAL=()
  while [ $# -gt 0 ]; do
    case "$1" in
      -h|--help) usage; exit 0 ;;
      --output) [ $# -ge 2 ] || fail "--output necesita un valor"; OUTPUT="$2"; shift 2 ;;
      --*) fail "opción desconocida: $1" ;;
      *) POSITIONAL+=("$1"); shift ;;
    esac
  done
  [ "${#POSITIONAL[@]}" -eq 2 ] || { usage >&2; exit 1; }
  SLUG="${POSITIONAL[0]}"
  DOMAIN="${POSITIONAL[1]}"
}

validate_inputs() {
  [[ "$SLUG" =~ ^[a-z0-9]([a-z0-9-]{0,38}[a-z0-9])?$ ]] || fail "slug inválido: '$SLUG'"
  [[ "$DOMAIN" =~ ^[a-z0-9]([a-z0-9.-]*[a-z0-9])?\.[a-z]{2,}$ ]] || fail "dominio inválido: '$DOMAIN' (sin esquema ni barras)"
  [ -f "$TEMPLATE" ] || fail "no existe $TEMPLATE"
  command -v openssl >/dev/null 2>&1 || fail "hace falta openssl para generar los secretos"
  if [ -e "$OUTPUT" ]; then
    fail "$OUTPUT ya existe; no se pisa. Borralo a propósito o usá --output con otra ruta"
  fi
}

build_env_file() {
  staging="$(mktemp "${TMPDIR:-/tmp}/provision-institute.XXXXXX")"
  trap 'rm -f "$staging" "${staging}.bak"' EXIT
  cp "$TEMPLATE" "$staging"

  set_variable "$staging" COMPOSE_PROJECT_NAME "$SLUG"
  set_variable "$staging" SITE_ADDRESS "$DOMAIN"
  set_variable "$staging" CORS_ALLOWED_ORIGINS "https://${DOMAIN}"
  set_variable "$staging" FRONTEND_BASE_URL "https://${DOMAIN}"
  set_variable "$staging" BACKEND_BASE_URL "https://${DOMAIN}/api"
  set_variable "$staging" MAIL_FROM_ADDRESS "no-reply@${DOMAIN}"
  set_variable "$staging" POSTGRES_PASSWORD "$(generate_password)"
  set_variable "$staging" JWT_SECRET "$(generate_key)"
  set_variable "$staging" BROADCAST_UNSUBSCRIBE_SECRET "$(generate_key)"
  set_variable "$staging" MFA_ENCRYPTION_KEY "$(openssl rand -base64 32 | tr -d '\n')"
  set_variable "$staging" ACTUATOR_USER "actuator"
  set_variable "$staging" ACTUATOR_PASSWORD "$(generate_password)"
  set_variable "$staging" GLITCHTIP_SECRET_KEY "$(generate_key)"
  set_variable "$staging" GLITCHTIP_POSTGRES_PASSWORD "$(generate_password)"

  mkdir -p "$(dirname "$OUTPUT")"
  chmod 600 "$staging"
  ( set -o noclobber; : > "$OUTPUT" ) 2>/dev/null || fail "$OUTPUT apareció mientras tanto; no se pisa"
  cat "$staging" > "$OUTPUT"
  chmod 600 "$OUTPUT"
}

print_next_steps() {
  cat <<EOF
Listo: $OUTPUT (permisos 600) para el instituto '$SLUG' en https://${DOMAIN}.

Completar a mano antes del primer despliegue:
  APP_VERSION (el tag de git a desplegar), MAIL_SMTP_HOST, MAIL_SMTP_USERNAME, MAIL_SMTP_PASSWORD,
  GOOGLE_OAUTH_CLIENT_ID y VITE_GOOGLE_CLIENT_ID (el mismo valor), y si se usan,
  MP_ACCESS_TOKEN y MP_WEBHOOK_SECRET.

Registrar la instalación en el panel central (desde Plataforma > Institutos > Registrar, o
  POST /platform/institutes con nombre, dirección web, ambiente PROD o DEV y servidor), copiar la
  credencial que se muestra una sola vez y completar:
  PLATFORM_PANEL_CLIENT_ENABLED=true, PLATFORM_PANEL_URL y PLATFORM_PANEL_CREDENTIAL.

Después: docs/deploy/README.md, sección «Primer despliegue».
EOF
}

parse_arguments "$@"
validate_inputs
build_env_file
print_next_steps
