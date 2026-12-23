import { Gauge, History, Power } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { formatDateTime } from '@/lib/billing';
import { cn } from '@/lib/utils';
import { AUDIT_FETCH_SIZE } from './useWhatsApp';
import { stateLabel } from './whatsAppApi';

const ENTRY_VIEWS = {
  switch: {
    Icon: Power,
    tone: (change) => (change.after ? 'bg-success-bg text-success-ink' : 'bg-warning-bg text-warning-ink'),
    title: (change) => stateLabel(change.after),
  },
  dailyLimit: {
    Icon: Gauge,
    tone: () => 'bg-neutral-bg text-ink-soft',
    title: (change) => `Tope diario: ${change.before} → ${change.after} mensajes`,
  },
};

export function WhatsAppHistoryPanel({ query, limitQuery, history }) {
  if (query.isError) return <Card><LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="el historial" /></Card>;
  if (query.isPending) return <Card className="h-40" aria-busy="true" aria-label="Cargando historial" />;
  const changes = history;
  const truncated = query.data.totalElements > AUDIT_FETCH_SIZE || (limitQuery.data?.totalElements ?? 0) > AUDIT_FETCH_SIZE;
  if (changes.length === 0 && truncated) {
    return (
      <Card>
        <EmptyState
          icon={<History className="mx-auto size-6 text-ink-faint" aria-hidden="true" />}
          title={`No hay cambios de WhatsApp entre los últimos ${AUDIT_FETCH_SIZE} de auditoría`}
          description="Puede haber cambios anteriores que no se muestran acá."
        />
      </Card>
    );
  }
  if (changes.length === 0) {
    return (
      <Card>
        <EmptyState
          icon={<History className="mx-auto size-6 text-ink-faint" aria-hidden="true" />}
          title="Sin cambios todavía"
          description="Acá queda quién activó o desactivó WhatsApp o cambió el tope diario, y por qué."
        />
      </Card>
    );
  }
  return (
    <>
      <Card className="overflow-hidden p-0">
        <ul className="divide-y divide-border">
          {changes.map((change) => {
            const { Icon, tone, title } = ENTRY_VIEWS[change.kind];
            return (
            <li key={change.id} className="flex items-start gap-3.5 px-4 py-3.5">
              <span className={cn('flex size-8 shrink-0 items-center justify-center rounded-full', tone(change))} aria-hidden="true">
                <Icon className="size-4" />
              </span>
              <div className="flex min-w-0 flex-1 flex-col gap-0.5">
                <div className="flex flex-wrap items-center gap-2 font-semibold text-ink">
                  {title(change)}
                  <span className="text-size-12 font-normal tabular-nums text-ink-faint">{formatDateTime(change.changedAt)}</span>
                </div>
                <div className="text-size-13 text-ink-soft">
                  {change.actor?.fullName ?? 'Sin dato'} · {change.reason}
                </div>
              </div>
            </li>
            );
          })}
        </ul>
      </Card>
      {truncated && <p className="px-2 text-size-12 text-ink-faint">Se muestran los {AUDIT_FETCH_SIZE} cambios más recientes.</p>}
    </>
  );
}
