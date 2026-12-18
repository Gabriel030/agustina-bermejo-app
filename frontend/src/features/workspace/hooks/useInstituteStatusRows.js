import { useMyModules } from '@/hooks/useMyModules';
import { useBackupStatus, formatBackupMoment } from '@/features/backups';
import { DEBT_BLOCK_CONTEXT_LABELS, RUN_STATUS_LABELS, RUN_STATUS_TONES, formatPeriod, useDebtBlockRules, useMonthlyRuns } from '@/features/billing';
import { useWhatsAppSetting } from '@/features/institution';
import { backupStatus, debtBlockStatus, monthlyRunStatus, whatsAppStatus } from '@/features/workspace/lib/instituteStatus';

function toRow(definition, query, build) {
  if (query.isError) return { ...definition, state: query.error?.status === 403 ? 'forbidden' : 'error', retry: () => query.refetch() };
  if (query.isPending) return { ...definition, state: 'loading' };
  return { ...definition, state: 'ready', ...build(query.data) };
}

export function useInstituteStatusRows() {
  const modules = useMyModules();
  const backups = useBackupStatus();
  const whatsApp = useWhatsAppSetting();
  const rules = useDebtBlockRules({ enabled: modules.billingEnabled });
  const runs = useMonthlyRuns({ size: 5, enabled: modules.billingEnabled });

  const rows = [
    toRow({ id: 'backup', label: 'Último backup', to: '/director/backups' }, backups, (data) => backupStatus(data, formatBackupMoment)),
    toRow({ id: 'whatsApp', label: 'WhatsApp por API', to: '/director/whatsapp' }, whatsApp, whatsAppStatus),
  ];
  if (modules.billingEnabled) {
    rows.push(
      toRow({ id: 'debtBlock', label: 'Bloqueo por deuda', to: '/director/bloqueo-por-deuda' }, rules, (data) => debtBlockStatus(data, DEBT_BLOCK_CONTEXT_LABELS)),
      toRow({ id: 'monthlyRun', label: 'Emisión mensual', to: '/director/emision-mensual' }, runs, (data) => monthlyRunStatus(data.items ?? [], RUN_STATUS_LABELS, RUN_STATUS_TONES, formatPeriod)),
    );
  }
  return rows;
}
