#!/usr/bin/env bash
set -uo pipefail
scripts="$(cd "$(dirname "${BASH_SOURCE[0]}")/../scripts" && pwd)"
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
. "$here/lib-test.sh"
use_scripts_as_opt_backup

work=$(mktemp -d)
cleanup() {
  rm -f "$scripts/cron.env" "$work/crond" "$work/crontab"
  rmdir "$work"
}
trap cleanup EXIT
printf '#!/usr/bin/env bash\nexit 0\n' > "$work/crond"
chmod +x "$work/crond"

start_scheduler() {
  env -u BACKUP_SCHEDULE "$@" PATH="$work:$PATH" PGPASSWORD=test BACKUP_CRONTAB_FILE="$work/crontab" \
    bash "$scripts/entrypoint.sh" cron > /dev/null
}
backup_schedule() { grep '/opt/backup/backup.sh' "$work/crontab" | cut -d' ' -f1-5; }

start_scheduler
check "por defecto el backup corre cada hora" "0 * * * *" "$(backup_schedule)"

start_scheduler BACKUP_SCHEDULE='0 */6 * * *'
check "BACKUP_SCHEDULE reemplaza el calendario por defecto" "0 */6 * * *" "$(backup_schedule)"

finish
