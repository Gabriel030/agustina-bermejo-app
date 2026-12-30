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

make_stubs() {
  local bin="$1"
  mkdir -p "$bin"
  cat > "$bin/git" <<'STUB'
#!/usr/bin/env bash
echo "git $*" >> "$STUB_DIR/calls.log"
case "$1" in
  fetch) exit 0 ;;
  rev-parse)
    case "$*" in
      *--git-dir*) echo .git ;;
      *--verify*refs/tags/*) [ "$STUB_TAG_EXISTS" = 1 ] && exit 0 || exit 1 ;;
      *--verify*) [ "$STUB_SHA_EXISTS" = 1 ] && exit 0 || exit 1 ;;
      *--short*) echo abc1234 ;;
      *) echo 0123456789abcdef ;;
    esac ;;
  status) [ "$STUB_TREE_DIRTY" = 1 ] && echo " M file" ; exit 0 ;;
  symbolic-ref) echo main ;;
  describe) exit 1 ;;
  checkout) case "$*" in *"$STUB_FAIL_CHECKOUT_REF"*) [ -n "$STUB_FAIL_CHECKOUT_REF" ] && exit 1 ;; esac; exit 0 ;;
  ls-tree) printf 'backend/src/main/resources/db/migration/V%s__old.sql\nbackend/src/main/resources/db/migration/V%s__new.sql\n' "$STUB_DB_VERSION" "$STUB_NEW_VERSION" ;;
  show) echo "$STUB_CHECKS_SQL" ;;
esac
STUB
  cat > "$bin/docker" <<'STUB'
#!/usr/bin/env bash
echo "docker $*" >> "$STUB_DIR/calls.log"
all="$*"
case "$1" in
  inspect)
    case "$all" in
      *Config.Image*) echo "$STUB_RUNNING_IMAGE" ;;
      *) echo "$STUB_HEALTH" ;;
    esac
    exit 0 ;;
  image) case "$*" in *"$STUB_MISSING_IMAGE"*) [ -n "$STUB_MISSING_IMAGE" ] && exit 1 ;; esac; exit 0 ;;
esac
[ "$1" = compose ] || exit 0
case "$all" in
  *"compose version"*) exit 0 ;;
  *" ps -q"*) echo cid ;;
  *" up "*)
    if [ "$STUB_MIGRATE" = 1 ]; then echo "$STUB_NEW_VERSION" > "$STUB_DIR/db_version"; fi
    exit 0 ;;
  *pg_dump*) printf '%s' "$STUB_DUMP_CONTENT"; exit "$STUB_DUMP_RC" ;;
  *pg_restore\ -l*)
    cat >/dev/null
    echo x >> "$STUB_DIR/list_calls"
    if [ "$STUB_RESTORE_LIST_FAIL_FROM" -gt 0 ] && [ "$(wc -l < "$STUB_DIR/list_calls")" -ge "$STUB_RESTORE_LIST_FAIL_FROM" ]; then exit 1; fi
    exit "$STUB_RESTORE_LIST_RC" ;;
  *pg_restore\ -U*) cat >/dev/null; exit "$STUB_RESTORE_RC" ;;
  *"exec -T postgres sh -c"*)
    input="$(cat)"
    case "$input" in
      *flyway_schema_history*) cat "$STUB_DIR/db_version" ;;
      *) echo "$STUB_CHECKS_OUTPUT"; exit "$STUB_CHECKS_RC" ;;
    esac ;;
esac
exit 0
STUB
  cat > "$bin/smoke" <<'STUB'
#!/usr/bin/env bash
echo "smoke $*" >> "$STUB_DIR/calls.log"
[ -f "$MAINTENANCE_DIR/ON" ] && echo "smoke-saw-maintenance-on" >> "$STUB_DIR/calls.log"
exit "$STUB_SMOKE_RC"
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
  cp "$script_dir/deploy.sh" "$script_dir/rollback.sh" "$script_dir/deploy-common.sh" "$scenario/repo/deploy/"
  printf 'APP_VERSION=v1.1.0\nSITE_ADDRESS=escuela.example.com\nPOSTGRES_PASSWORD=never-printed\n' > "$scenario/repo/deploy/.env"
  : > "$scenario/repo/docker-compose.prod.yml"
  make_stubs "$scenario/bin"
  echo 5 > "$scenario/stubs/db_version"
  : > "$scenario/stubs/calls.log"
  export STUB_DIR="$scenario/stubs"
  export STUB_DOCKER_CHAIN=1
  export PATH="$scenario/bin:$ORIGINAL_PATH"
  export BACKUP_DIR="$scenario/backups"
  export DEPLOY_MIN_FREE_MB=1
  export DEPLOY_HEALTH_TIMEOUT=2
  export DEPLOY_POLL_SECONDS=0
  export DEPLOY_SMOKE_CMD="$scenario/bin/smoke"
  export MAINTENANCE_DIR="$scenario/flag"
  export SMOKE_BASE_URL=""
  export STUB_SHA_EXISTS=0 STUB_TAG_EXISTS=1 STUB_TREE_DIRTY=0 STUB_DB_VERSION=5 STUB_NEW_VERSION=6
  export STUB_DUMP_CONTENT="dump-bytes" STUB_DUMP_RC=0 STUB_HEALTH=healthy
  export STUB_SMOKE_RC=0 STUB_MIGRATE=0
  export STUB_RUNNING_IMAGE="agustina-bermejo-backend:v1.0.0" STUB_MISSING_IMAGE="" STUB_FAIL_CHECKOUT_REF=""
  export STUB_RESTORE_LIST_RC=0 STUB_RESTORE_LIST_FAIL_FROM=0 STUB_RESTORE_RC=0 STUB_CHECKS_RC=0
  export STUB_CHECKS_SQL="select 1"
  export STUB_CHECKS_OUTPUT="===== Diagnostico de solo lectura previo a las migraciones pendientes ====="
  output="$scenario/output.txt"
}

run_deploy() {
  (cd "$scenario/repo" && bash deploy/deploy.sh "$@") > "$output" 2>&1
  status=$?
  export status
}

calls() { cat "$STUB_DIR/calls.log"; }

ORIGINAL_PATH="$PATH"

. "$script_dir/deploy-common.sh"
checks_sql="$script_dir/../docs/release/pre-migration-checks.sql"

emulate_diagnostic() {
  awk -v current_version="$1" '
    /^select :current_version < [0-9]+ as run_block/ { threshold = $4 }
    /^\\if :run_block/ { in_block = 1; shown = (current_version < threshold) }
    /^\\endif/ { in_block = 0 }
    /^\\echo/ { if (!in_block || shown) print }
  ' "$checks_sql"
}

new_scenario real-diagnostic
latest_threshold="$(grep -oE '^select :current_version < [0-9]+' "$checks_sql" | awk '{print $NF}' | sort -n | tail -n 1)"
emulate_diagnostic 527 > "$scenario/at527.txt"
emulate_diagnostic 500 > "$scenario/at500.txt"
emulate_diagnostic "$latest_threshold" > "$scenario/atlatest.txt"

destructive_below() {
  grep '\[DESTRUCTIVO\]' "$1" | grep -oE '\[V[0-9]+' | tr -d '[V' | awk -v limit="$2" '$1 < limit' | wc -l
}

expect "real SQL at V527 flags V528 and no older block as destructive" 'diagnostic_marks_destructive "$scenario/at527.txt" && grep "\[DESTRUCTIVO\]" "$scenario/at527.txt" | grep -q "\[V528\]" && [ "$(destructive_below "$scenario/at527.txt" 528)" -eq 0 ]'
expect "real SQL with every migration applied is not destructive although the always-on V470 blocks say ABORTA" '! diagnostic_marks_destructive "$scenario/atlatest.txt" && grep -q "V470 ABORTA" "$scenario/atlatest.txt"'
expect "real SQL at V500 lists non-destructive pending blocks without flagging them" 'grep -q "\[V508\]\|\[V507/V508\]" "$scenario/at500.txt" && [ "$(destructive_below "$scenario/at500.txt" 528)" -eq 0 ]'
expect "real SQL from an empty base flags the old destructive blocks" '[ "$(emulate_diagnostic 0 | grep -c "\[DESTRUCTIVO\]")" -ge 12 ]'

new_scenario happy
run_deploy v1.1.0 --yes
expect "happy path exits 0" '[ "$status" -eq 0 ]'
expect "happy path builds with GIT_SHA and runs smoke with --require-migrations" 'calls | grep -q "smoke --require-migrations https://escuela.example.com"'
expect "happy path leaves a non-empty backup" '[ -s "$(ls "$BACKUP_DIR"/*.dump | head -n 1)" ]'
expect "happy path saves the pre-migration diagnostic next to the backup" 'ls "$BACKUP_DIR"/*.pre-migration-checks.txt >/dev/null 2>&1'
expect "happy path never prints secrets" '! grep -q never-printed "$output"'

new_scenario deploy-by-sha
sed -i 's/^APP_VERSION=.*/APP_VERSION=e99d7d7b5/' "$scenario/repo/deploy/.env"
STUB_TAG_EXISTS=0 STUB_SHA_EXISTS=1 run_deploy e99d7d7b5 --yes
expect "a commit SHA is accepted in place of a tag and is the one checked out" '[ "$status" -eq 0 ] && calls | grep -q "checkout --quiet e99d7d7b5" && calls | grep -q "ls-tree -r --name-only e99d7d7b5"'
new_scenario deploy-by-unknown-sha
STUB_TAG_EXISTS=0 STUB_SHA_EXISTS=0 run_deploy e99d7d7b5 --yes
expect "an unknown SHA is rejected before touching anything" '[ "$status" -ne 0 ] && grep -q "tampoco es el SHA" "$output" && ! calls | grep -qE "pg_dump|checkout"'
new_scenario deploy-by-non-hex-name
STUB_TAG_EXISTS=0 STUB_SHA_EXISTS=1 run_deploy produccion-1 --yes
expect "a name that is neither a tag nor hexadecimal is rejected" '[ "$status" -ne 0 ] && grep -q "tampoco es el SHA" "$output"'
new_scenario missing-docker-network-rules
STUB_DOCKER_CHAIN=0 run_deploy v1.1.0 --yes
expect "missing Docker network rules stop the deploy before touching anything" '[ "$status" -ne 0 ] && grep -q "reglas de red de Docker" "$output" && ! calls | grep -qE "pg_dump|checkout|up -d"'

new_scenario smoke-url-uses-published-port
printf 'APP_VERSION=v1.1.0\nSITE_ADDRESS=:80\nHTTP_PORT=8081\n' > "$scenario/repo/deploy/.env"
run_deploy v1.1.0 --yes
expect "a plain HTTP site is smoke tested on the published port" '[ "$status" -eq 0 ] && calls | grep -q "smoke --require-migrations http://localhost:8081"'

new_scenario smoke-url-uses-bind-address
printf 'APP_VERSION=v1.1.0\nSITE_ADDRESS=:80\nHTTP_PORT=8080\nBIND_IP=100.64.0.1\n' > "$scenario/repo/deploy/.env"
run_deploy v1.1.0 --yes
expect "a plain HTTP site bound to one address is smoke tested on it" '[ "$status" -eq 0 ] && calls | grep -q "smoke --require-migrations http://100.64.0.1:8080"'

new_scenario missing-tag
STUB_TAG_EXISTS=0 run_deploy v9.9.9 --yes
expect "missing tag fails" '[ "$status" -ne 0 ]'
expect "missing tag message" 'grep -q "no existe en git" "$output"'
expect "missing tag does not take a backup or touch containers" '! calls | grep -qE "pg_dump|up -d|checkout"'

new_scenario dirty-tree
STUB_TREE_DIRTY=1 run_deploy v1.1.0 --yes
expect "dirty tree fails" '[ "$status" -ne 0 ]'
expect "dirty tree message" 'grep -q "sin commitear" "$output"'
expect "dirty tree does not checkout" '! calls | grep -q checkout'

new_scenario app-version-mismatch
sed -i 's/^APP_VERSION=.*/APP_VERSION=v0.9.0/' "$scenario/repo/deploy/.env"
run_deploy v1.1.0 --yes
expect "APP_VERSION mismatch fails" '[ "$status" -ne 0 ] && grep -q "APP_VERSION en" "$output"'

new_scenario missing-backup-dir
BACKUP_DIR="$scenario/does-not-exist" run_deploy v1.1.0 --yes
expect "missing BACKUP_DIR fails" '[ "$status" -ne 0 ] && grep -q "BACKUP_DIR" "$output"'

new_scenario empty-backup
STUB_DUMP_CONTENT="" run_deploy v1.1.0 --yes
expect "empty backup fails" '[ "$status" -ne 0 ]'
expect "empty backup message" 'grep -q "salió vacía" "$output"'
expect "empty backup stops before checkout and up" '! calls | grep -qE "checkout|up -d"'
expect "empty backup leaves no dump behind" '! ls "$BACKUP_DIR"/*.dump* >/dev/null 2>&1'

new_scenario smoke-fails-before-migrations
STUB_SMOKE_RC=1 STUB_MIGRATE=0 run_deploy v1.1.0 --yes
expect "smoke failure without migrations fails the deploy" '[ "$status" -ne 0 ]'
expect "smoke failure without migrations rolls back code only" 'grep -q "vuelve solo el código a v1.0.0" "$output"'
expect "smoke failure without migrations restores previous APP_VERSION" 'grep -q "^APP_VERSION=v1.0.0$" "$scenario/repo/deploy/.env"'
expect "smoke failure without migrations never restores the database" '! calls | grep -qE "pg_restore -U|dropdb"'
expect "smoke failure without migrations checks out previous ref and starts without build" 'calls | grep -q "checkout --quiet 0123456789abcdef" && calls | tail -n 3 | grep -q "up -d --no-build"'

new_scenario smoke-fails-after-migrations
STUB_SMOKE_RC=1 STUB_MIGRATE=1 run_deploy v1.1.0 --yes
expect "smoke failure after migrations fails the deploy" '[ "$status" -ne 0 ]'
expect "restore steps carry BACKUP_DIR for rollback.sh" 'grep -q "BACKUP_DIR=$BACKUP_DIR deploy/rollback.sh v1.0.0 --restore" "$output"'
expect "smoke failure after migrations prints the restore steps" 'grep -q "Las migraciones ya corrieron" "$output" && grep -q "pg_restore" "$output" && grep -q "rollback.sh v1.0.0 --restore" "$output"'
expect "smoke failure after migrations does not roll back or restore" '! calls | grep -qE "checkout --quiet 0123456789abcdef|dropdb" && grep -q "^APP_VERSION=v1.1.0$" "$scenario/repo/deploy/.env"'

new_scenario unhealthy-before-migrations
STUB_HEALTH=starting run_deploy v1.1.0 --yes
expect "unhealthy services roll back code only" '[ "$status" -ne 0 ] && grep -q "vuelve solo el código a v1.0.0" "$output"'

DESTRUCTIVE_OUTPUT="===== Diagnostico de solo lectura previo =====
[DESTRUCTIVO] [V528] borra permission_module_mode"

new_scenario destructive-needs-confirmation
STUB_CHECKS_OUTPUT="$DESTRUCTIVE_OUTPUT" run_deploy v1.1.0
expect "destructive migrations without terminal cancel before touching anything" '[ "$status" -ne 0 ] && ! calls | grep -qE "checkout|up -d"'
new_scenario yes-does-not-skip-destructive
STUB_CHECKS_OUTPUT="$DESTRUCTIVE_OUTPUT" run_deploy v1.1.0 --yes
expect "--yes does not accept destructive diagnostics" '[ "$status" -ne 0 ] && grep -q "confirmar a mano" "$output" && ! calls | grep -qE "checkout|up -d"'
new_scenario accept-destructive
STUB_CHECKS_OUTPUT="$DESTRUCTIVE_OUTPUT" run_deploy v1.1.0 --accept-destructive
expect "--accept-destructive continues the deploy" '[ "$status" -eq 0 ] && calls | grep -q "up -d --no-build"'
new_scenario diagnostic-psql-fails
STUB_CHECKS_RC=1 run_deploy v1.1.0 --yes
expect "a failing diagnostic is treated as destructive" '[ "$status" -ne 0 ] && grep -q "terminó con error" "$output" && ! calls | grep -qE "checkout|up -d"'
new_scenario diagnostic-without-legend
STUB_CHECKS_OUTPUT="algo raro" run_deploy v1.1.0 --yes
expect "a diagnostic without its legend is treated as destructive" '[ "$status" -ne 0 ] && grep -q "falta su leyenda" "$output"'
new_scenario diagnostic-with-sql-errors
STUB_CHECKS_OUTPUT="Diagnostico de solo lectura
ERROR: relation x does not exist" run_deploy v1.1.0 --yes
expect "a diagnostic with SQL errors is treated as destructive" '[ "$status" -ne 0 ] && grep -q "errores de SQL" "$output"'

new_scenario recovery-checkout-fails
STUB_SMOKE_RC=1 STUB_FAIL_CHECKOUT_REF=0123456789abcdef run_deploy v1.1.0 --yes
expect "failed checkout during recovery does not continue to env or up" '[ "$status" -ne 0 ] && grep -q "rollback automático también falló" "$output" && grep -q "^APP_VERSION=v1.1.0$" "$scenario/repo/deploy/.env" && [ "$(calls | grep -c "up -d --no-build")" -eq 1 ]'
new_scenario previous-ref-is-commit
STUB_SMOKE_RC=1 run_deploy v1.1.0 --yes
expect "recovery returns to the commit and not to a branch name" 'calls | grep -q "checkout --quiet 0123456789abcdef" && ! calls | grep -q "checkout --quiet main"'
new_scenario previous-version-local
STUB_RUNNING_IMAGE="agustina-bermejo-backend:local" run_deploy v1.1.0 --yes
expect "previous version local is rejected before touching anything" '[ "$status" -ne 0 ] && grep -q "versión anterior válida" "$output" && ! calls | grep -qE "pg_dump|checkout|up -d"'
new_scenario previous-version-empty
STUB_RUNNING_IMAGE="sin-tag" run_deploy v1.1.0 --yes
expect "previous image without tag is rejected" '[ "$status" -ne 0 ] && grep -q "versión anterior válida" "$output"'
new_scenario previous-version-registry-port
STUB_RUNNING_IMAGE="registry.local:5000/agustina-bermejo-backend:v1.0.0" run_deploy v1.1.0 --yes
expect "tag is parsed after the registry port" '[ "$status" -eq 0 ]'
new_scenario previous-version-registry-port-no-tag
STUB_RUNNING_IMAGE="registry.local:5000/agustina-bermejo-backend" run_deploy v1.1.0 --yes
expect "registry port is not mistaken for a tag" '[ "$status" -ne 0 ] && grep -q "versión anterior válida" "$output"'
new_scenario previous-image-missing
STUB_MISSING_IMAGE="agustina-bermejo-frontend:v1.0.0" run_deploy v1.1.0 --yes
expect "missing previous image is rejected before backup" '[ "$status" -ne 0 ] && grep -q "rollback a v1.0.0 no sería posible" "$output" && ! calls | grep -qE "pg_dump|checkout"'
new_scenario tag-older-than-database
echo 7 > "$scenario/stubs/db_version"
run_deploy v1.1.0 --yes
expect "a tag older than the database is rejected before backup" '[ "$status" -ne 0 ] && grep -q "más viejo que la base" "$output" && ! calls | grep -q pg_dump'
new_scenario empty-site-address
sed -i '/^SITE_ADDRESS=/d' "$scenario/repo/deploy/.env"
run_deploy v1.1.0 --yes
expect "missing SITE_ADDRESS fails in prechecks before the backup" '[ "$status" -ne 0 ] && grep -q "SITE_ADDRESS" "$output" && ! calls | grep -qE "pg_dump|checkout"'
new_scenario relative-backup-dir
mkdir -p "$scenario/cwd/rel-backups"
(cd "$scenario/cwd" && BACKUP_DIR=rel-backups bash "$scenario/repo/deploy/deploy.sh" v1.1.0 --yes --env-file "$scenario/repo/deploy/.env" > "$output" 2>&1; echo $? > "$scenario/rc") 
expect "relative BACKUP_DIR is resolved before changing directory" '[ "$(cat "$scenario/rc")" -eq 0 ] && ls "$scenario/cwd/rel-backups"/*.dump >/dev/null 2>&1'


new_scenario dry-run
run_deploy v1.1.0 --dry-run
expect "dry-run exits 0" '[ "$status" -eq 0 ]'
expect "dry-run prints what it would do" 'grep -q "\[dry-run\] git fetch --tags" "$output" && grep -q "\[dry-run\] .*up -d --no-build" "$output" && grep -q "\[dry-run\] .*smoke --require-migrations" "$output"'
expect "dry-run changes nothing" '! calls | grep -qE "checkout|up -d|build|pg_dump" && [ -z "$(ls "$BACKUP_DIR")" ] && grep -q "^APP_VERSION=v1.1.0$" "$scenario/repo/deploy/.env"'

new_scenario maintenance-happy
run_deploy v1.1.0 --yes
expect "deploy turns maintenance on before the backup and the smoke sees it on" '[ "$status" -eq 0 ] && calls | grep -q smoke-saw-maintenance-on'
expect "deploy turns maintenance off when everything went well" '[ ! -e "$MAINTENANCE_DIR/ON" ] && grep -q "Modo mantenimiento apagado" "$output"'

new_scenario maintenance-left-on-after-smoke-failure
STUB_SMOKE_RC=1 run_deploy v1.1.0 --yes
expect "deploy leaves maintenance on when the smoke fails" '[ "$status" -ne 0 ] && [ -f "$MAINTENANCE_DIR/ON" ]'
expect "deploy tells how to turn maintenance off" 'grep -q "quedó PRENDIDO" "$output" && grep -q "maintenance.sh off" "$output"'

new_scenario maintenance-left-on-after-backup-failure
STUB_DUMP_CONTENT="" run_deploy v1.1.0 --yes
expect "deploy leaves maintenance on when it fails after turning it on" '[ "$status" -ne 0 ] && [ -f "$MAINTENANCE_DIR/ON" ] && grep -q "maintenance.sh off" "$output"'

new_scenario maintenance-owned-by-operator
mkdir -p "$MAINTENANCE_DIR"
: > "$MAINTENANCE_DIR/ON"
printf 'Volvemos pronto' > "$MAINTENANCE_DIR/MESSAGE"
run_deploy v1.1.0 --yes
expect "deploy respects maintenance already turned on by the operator and does not turn it off" '[ "$status" -eq 0 ] && [ -f "$MAINTENANCE_DIR/ON" ] && [ "$(cat "$MAINTENANCE_DIR/MESSAGE")" = "Volvemos pronto" ] && grep -q "lo prendió el operador" "$output"'
new_scenario maintenance-owned-by-operator-failure
mkdir -p "$MAINTENANCE_DIR"
: > "$MAINTENANCE_DIR/ON"
STUB_SMOKE_RC=1 run_deploy v1.1.0 --yes
expect "a failed deploy does not claim maintenance that the operator turned on" '[ "$status" -ne 0 ] && [ -f "$MAINTENANCE_DIR/ON" ] && ! grep -q "quedó PRENDIDO" "$output"'

new_scenario maintenance-not-touched-on-precheck-failure
STUB_TAG_EXISTS=0 run_deploy v9.9.9 --yes
expect "a deploy that fails its prechecks never turns maintenance on" '[ "$status" -ne 0 ] && [ ! -e "$MAINTENANCE_DIR/ON" ]'

new_scenario maintenance-dry-run
run_deploy v1.1.0 --dry-run
expect "dry-run does not create the maintenance flag and says it would" '[ ! -e "$MAINTENANCE_DIR/ON" ] && grep -q "\[dry-run\] prender el modo mantenimiento" "$output"'

run_rollback() {
  (cd "$scenario/repo" && bash deploy/rollback.sh "$@") > "$output" 2>&1
  status=$?
  export status
}

new_scenario rollback-code
run_rollback v1.0.0 --yes
expect "rollback of code only starts the previous tag without build or restore" '[ "$status" -eq 0 ] && calls | grep -q "up -d --no-build" && ! calls | grep -qE " build|dropdb|pg_restore -U" && grep -q "^APP_VERSION=v1.0.0$" "$scenario/repo/deploy/.env"'

new_scenario rollback-restore
echo data > "$scenario/backup.dump"
run_rollback v1.0.0 --restore "$scenario/backup.dump" --accept-drop-database
expect "rollback with --restore restores the backup" '[ "$status" -eq 0 ] && calls | grep -q dropdb && calls | grep -q "pg_restore -U"'
expect "rollback takes a copy of the current database before dropping it" 'ls "$BACKUP_DIR"/pre-rollback-*.dump >/dev/null 2>&1 && [ "$(calls | grep -n -m1 pg_dump | cut -d: -f1)" -lt "$(calls | grep -n -m1 dropdb | cut -d: -f1)" ]'
new_scenario rollback-yes-does-not-skip-restore
echo data > "$scenario/backup.dump"
run_rollback v1.0.0 --restore "$scenario/backup.dump" --yes
expect "--yes does not skip the restore confirmation" '[ "$status" -ne 0 ] && grep -q "confirmar a mano" "$output" && ! calls | grep -qE "dropdb|stop|pg_dump"'
new_scenario rollback-corrupt-dump
echo data > "$scenario/backup.dump"
STUB_RESTORE_LIST_RC=1 run_rollback v1.0.0 --restore "$scenario/backup.dump" --accept-drop-database
expect "a corrupt dump touches nothing" '[ "$status" -ne 0 ] && grep -q "no es legible" "$output" && ! calls | grep -qE "dropdb|stop|pg_dump|up -d" && [ -z "$(ls "$BACKUP_DIR")" ]'
new_scenario rollback-unreadable-pre-rollback-copy
echo data > "$scenario/backup.dump"
STUB_RESTORE_LIST_FAIL_FROM=2 run_rollback v1.0.0 --restore "$scenario/backup.dump" --accept-drop-database
expect "an unreadable pre-rollback copy stops before touching the database" '[ "$status" -ne 0 ] && grep -q "copia de la base actual no es legible" "$output" && ! calls | grep -qE "dropdb|stop" && ! ls "$BACKUP_DIR"/pre-rollback-* >/dev/null 2>&1'
new_scenario rollback-restore-fails
echo data > "$scenario/backup.dump"
STUB_RESTORE_RC=1 run_rollback v1.0.0 --restore "$scenario/backup.dump" --accept-drop-database
expect "a failing pg_restore prints how to continue and does not start the app" '[ "$status" -ne 0 ] && grep -q "FALLÓ la restauración" "$output" && grep -q "pre-rollback-" "$output" && ! calls | grep -q "up -d"'
new_scenario rollback-image-missing
STUB_MISSING_IMAGE="agustina-bermejo-backend:v1.0.0" run_rollback v1.0.0 --yes
expect "rollback fails when the target image is missing" '[ "$status" -ne 0 ] && grep -q "No se puede volver" "$output" && ! calls | grep -q "up -d"'
new_scenario rollback-custom-image
printf 'BACKEND_IMAGE=registry.local:5000/custom-backend:v1.0.0\n' >> "$scenario/repo/deploy/.env"
STUB_MISSING_IMAGE="registry.local:5000/custom-backend:v1.0.0" run_rollback v1.0.0 --yes
expect "rollback takes image names from BACKEND_IMAGE" '[ "$status" -ne 0 ] && grep -q "custom-backend" "$output"'

new_scenario rollback-restore-needs-confirmation
echo data > "$scenario/backup.dump"
run_rollback v1.0.0 --restore "$scenario/backup.dump"
expect "rollback with --restore asks for confirmation" '[ "$status" -ne 0 ] && ! calls | grep -qE "dropdb|stop"'

new_scenario rollback-empty-backup
: > "$scenario/backup.dump"
run_rollback v1.0.0 --restore "$scenario/backup.dump" --yes
expect "rollback with an empty backup fails" '[ "$status" -ne 0 ] && grep -q "vacía" "$output"'

new_scenario rollback-dry-run
run_rollback v1.0.0 --dry-run
expect "rollback dry-run changes nothing" '[ "$status" -eq 0 ] && grep -q "\[dry-run\]" "$output" && ! calls | grep -qE "checkout|up -d" && grep -q "^APP_VERSION=v1.1.0$" "$scenario/repo/deploy/.env"'

new_scenario rollback-maintenance-happy
run_rollback v1.0.0 --yes
expect "rollback turns maintenance on, the smoke sees it, and it is turned off at the end" '[ "$status" -eq 0 ] && calls | grep -q smoke-saw-maintenance-on && [ ! -e "$MAINTENANCE_DIR/ON" ]'
expect "rollback runs the smoke without requiring migrations" 'calls | grep -q "smoke https://escuela.example.com" && ! calls | grep -q "require-migrations"'
new_scenario rollback-maintenance-smoke-fails
STUB_SMOKE_RC=1 run_rollback v1.0.0 --yes
expect "rollback leaves maintenance on when the smoke fails and says how to turn it off" '[ "$status" -ne 0 ] && [ -f "$MAINTENANCE_DIR/ON" ] && grep -q "maintenance.sh off" "$output"'
new_scenario rollback-maintenance-owned-by-operator
mkdir -p "$MAINTENANCE_DIR"
: > "$MAINTENANCE_DIR/ON"
run_rollback v1.0.0 --yes
expect "rollback respects maintenance turned on by the operator" '[ "$status" -eq 0 ] && [ -f "$MAINTENANCE_DIR/ON" ]'
new_scenario rollback-restore-maintenance
echo data > "$scenario/backup.dump"
run_rollback v1.0.0 --restore "$scenario/backup.dump" --accept-drop-database
expect "rollback with restore turns maintenance on before dropping the database" '[ "$status" -eq 0 ] && [ ! -e "$MAINTENANCE_DIR/ON" ] && grep -q "Modo mantenimiento prendido" "$output"'
new_scenario rollback-cancelled-restore
echo data > "$scenario/backup.dump"
run_rollback v1.0.0 --restore "$scenario/backup.dump" --yes
expect "a cancelled restore never turns maintenance on" '[ "$status" -ne 0 ] && [ ! -e "$MAINTENANCE_DIR/ON" ]'

new_scenario multiple-compose-files
mkdir -p "$scenario/repo/deploy/staging"
: > "$scenario/repo/deploy/staging/docker-compose.staging.yml"
DEPLOY_COMPOSE_FILE="docker-compose.prod.yml deploy/staging/docker-compose.staging.yml" run_deploy v1.1.0 --yes
expect "a list of compose files is accepted and the deploy finishes" '[ "$status" -eq 0 ]'
expect "every compose call carries each file with its own -f" 'calls | grep "docker compose" | grep -q -- "-f docker-compose.prod.yml -f deploy/staging/docker-compose.staging.yml up -d --no-build"'
expect "the Flyway version command carries each file with its own -f" '[ "$(DEPLOY_COMPOSE_FILE="docker-compose.prod.yml deploy/staging/docker-compose.staging.yml" bash -c ". $script_dir/deploy-common.sh; db_version_command")" != "" ] && DEPLOY_COMPOSE_FILE="docker-compose.prod.yml deploy/staging/docker-compose.staging.yml" bash -c ". $script_dir/deploy-common.sh; db_version_command" | grep -q -- "-f docker-compose.prod.yml -f deploy/staging/docker-compose.staging.yml exec"'

new_scenario multiple-compose-files-one-missing
DEPLOY_COMPOSE_FILE="docker-compose.prod.yml deploy/staging/docker-compose.staging.yml" run_deploy v1.1.0 --yes
expect "a missing overlay file stops the deploy before touching anything" '[ "$status" -ne 0 ] && grep -q "No existe deploy/staging/docker-compose.staging.yml" "$output" && ! calls | grep -qE "pg_dump|checkout|up -d"'

echo
echo "RESULTADO: $passed OK, $failed fallidos"
[ "$failed" -eq 0 ]
