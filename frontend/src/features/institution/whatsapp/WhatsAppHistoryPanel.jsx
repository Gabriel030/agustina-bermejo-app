import { History, Power } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { GlassCard } from '@/components/GlassCard';
import { LoadErrorState } from '@/components/LoadErrorState';
import { formatDateTime } from '@/lib/billing';
import { cn } from '@/lib/utils';
import { AUDIT_FETCH_SIZE } from './useWhatsApp';
import { stateLabel, whatsAppChanges } from './whatsAppApi';

export function WhatsAppHistoryPanel({ query }) {
  if (query.isError) return <GlassCard><LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="el historial" /></GlassCard>;
  if (query.isPending) return <GlassCard className="h-40" aria-busy="true" aria-label="Cargando historial" />;
  const changes = whatsAppChanges(query.data.content);
  const truncated = query.data.totalElements > AUDIT_FETCH_SIZE;
  if (changes.length === 0 && truncated) {
    return (
      <GlassCard>
        <EmptyState
          icon={<History className="mx-auto size-6 text-ink-faint" aria-hidden="true" />}
          title={`No hay cambios de WhatsApp entre los últimos ${AUDIT_FETCH_SIZE} de auditoría`}
          description="Puede haber cambios anteriores que no se muestran acá."
        />
      </GlassCard>
    );
  }
  if (changes.length === 0) {
    return (
      <GlassCard>
        <EmptyState
          icon={<History className="mx-auto size-6 text-ink-faint" aria-hidden="true" />}
          title="Sin cambios todavía"
          description="Acá queda quién encendió o apagó WhatsApp, y por qué."
        />
      </GlassCard>
    );
  }
  return (
    <>
      <GlassCard className="overflow-hidden p-0">
        <ul className="divide-y divide-border">
          {changes.map((change) => (
            <li key={change.id} className="flex items-start gap-3.5 px-4 py-3.5">
              <span
                className={cn('flex size-8 shrink-0 items-center justify-center rounded-full', change.after ? 'bg-success-bg text-success-ink' : 'bg-warning-bg text-warning-ink')}
                aria-hidden="true"
              >
                <Power className="size-4" />
              </span>
              <div className="flex min-w-0 flex-1 flex-col gap-0.5">
                <div className="flex flex-wrap items-center gap-2 font-semibold text-ink">
                  {stateLabel(change.after)}
                  <span className="text-size-12 font-normal tabular-nums text-ink-faint">{formatDateTime(change.changedAt)}</span>
                </div>
                <div className="text-size-13 text-ink-soft">
                  {change.actor?.fullName ?? 'Sin dato'} · {change.reason}
                </div>
              </div>
            </li>
          ))}
        </ul>
      </GlassCard>
      {truncated && <p className="px-2 text-size-12 text-ink-faint">Se muestran los {AUDIT_FETCH_SIZE} cambios más recientes.</p>}
    </>
  );
}
