import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { DescriptionList } from '@/components/DescriptionList';
import { StatusPill } from '@/components/StatusPill';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { auditActionLabel, auditActionTone, auditEntityLabel, auditRoleLabel } from '@/features/audit/lib/auditLabels';
import { formatDateTime } from '@/lib/billing';
import { auditActorName, diffAuditValues, formatAuditValue, MASK } from '@/features/audit/lib/auditPayload';
import { AuditChangeSummary } from '@/features/audit/components/AuditChangeSummary';

function ValueBlock({ title, value }) {
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <h3 className="text-size-12 font-semibold uppercase tracking-wide text-ink-soft">{title}</h3>
      <pre className="min-h-16 overflow-auto whitespace-pre-wrap break-words rounded-control border border-border bg-neutral-bg p-2.5 text-size-12 tabular-nums">
        {value.text ?? <span className="text-ink-faint">Sin datos</span>}
      </pre>
    </div>
  );
}

function detailItemsOf(event, labelOf) {
  return [
    { label: 'Fecha y hora', value: `${formatDateTime(event.occurredAt)} h`, className: 'tabular-nums' },
    { label: 'Actor', value: auditActorName(event) },
    { label: 'Rol', value: <StatusPill tone="neutral">{auditRoleLabel(event.actorRole, labelOf)}</StatusPill> },
    { label: 'Motivo', value: event.reason || <span className="text-ink-faint">Sin motivo registrado</span> },
  ];
}

export function AuditDetailSheet({ event, onClose }) {
  const { labelOf } = useRoleCatalog();
  const before = formatAuditValue(event?.beforeValue);
  const after = formatAuditValue(event?.afterValue);
  const changes = event ? diffAuditValues(event.beforeValue, event.afterValue) : null;

  return (
    <Sheet open={Boolean(event)} onOpenChange={(open) => !open && onClose()}>
      <SheetContent side="right" className="w-full overflow-y-auto sm:max-w-xl">
        {event && (
          <>
            <SheetHeader>
              <StatusPill tone={auditActionTone(event.action)}>{auditActionLabel(event.action)}</StatusPill>
              <SheetTitle>
                {auditEntityLabel(event.entityType)} #{event.entityId}
              </SheetTitle>
              <SheetDescription className="sr-only">Detalle del evento de auditoría</SheetDescription>
            </SheetHeader>
            <div className="flex flex-col gap-4 px-4 pb-6">
              <DescriptionList items={detailItemsOf(event, labelOf)} />
              {changes && <AuditChangeSummary changes={changes} />}
              <div className="grid gap-3 md:grid-cols-2">
                <ValueBlock title="Antes" value={before} />
                <ValueBlock title="Después" value={after} />
              </div>
              {(before.plain || after.plain) && <p className="text-size-12 text-ink-faint">Un valor no es JSON válido: se muestra como texto.</p>}
              {(before.masked || after.masked) && (
                <p className="text-size-12 text-ink-faint">{MASK} Contraseñas, tokens y hashes se ocultan antes de mostrarse.</p>
              )}
            </div>
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}
