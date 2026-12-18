import { Lock } from 'lucide-react';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { StatusPill } from '@/components/StatusPill';
import { Switch } from '@/components/ui/switch';
import { isBillingModule, moduleLabel } from '@/features/platform/lib/instituteView';
import { FEATURE_CATALOG } from '@/features/platform/lib/featureCatalog';
import { formatDateTime } from '@/lib/billing';

function statusOf(row) {
  if (row.pending) return { tone: 'warning', text: 'Pendiente de aplicar' };
  if (!row.reported) return { tone: 'neutral', text: 'Sin informar' };
  return row.enabled ? { tone: 'success', text: 'Activo' } : { tone: 'neutral', text: 'Inactivo' };
}

function ModuleRow({ row, onToggle }) {
  const status = statusOf(row);
  const billing = isBillingModule(row.code);
  const description = FEATURE_CATALOG[row.code]?.description;
  const label = moduleLabel(row.code);
  const nameId = `module-${row.code}-name`;
  const requested = row.pending ? (row.pending.enabled ? 'Activar' : 'Apagar') : null;
  return (
    <li className="flex items-center gap-3 px-4 py-3">
      <div className="flex min-w-0 flex-1 flex-col gap-0.5">
        <span id={nameId} className="flex items-center gap-1.5 font-heading text-size-14 font-semibold text-ink">
          {label}
          {billing && (
            <InfoTip label="Por qué no se cambia desde acá">
              El modo de facturación se cambia en la instalación del instituto, con vista previa y confirmación.
            </InfoTip>
          )}
        </span>
        {description && <span className="text-size-13 text-ink-soft">{description}</span>}
        <div className="mt-1 flex flex-wrap items-center gap-2">
          <StatusPill tone={status.tone}>{status.text}</StatusPill>
          {row.pending && (
            <span className="text-size-12 text-ink-soft">
              {requested}, pedido el {formatDateTime(row.pending.requestedAt)}
            </span>
          )}
        </div>
      </div>
      {billing ? (
        <span className="flex items-center gap-1.5 text-size-12 text-ink-soft">
          <Lock className="size-3.5" aria-hidden="true" />
          Solo desde la instalación
        </span>
      ) : (
        <Switch
          checked={row.enabled}
          disabled={Boolean(row.pending)}
          aria-labelledby={nameId}
          title={row.pending ? 'Hay un pedido pendiente de aplicar' : undefined}
          onCheckedChange={(next) => onToggle(row.code, next)}
        />
      )}
    </li>
  );
}

export function InstituteModulesTab({ rows, onToggle }) {
  return (
    <Card className="p-0">
      <ul className="divide-y divide-line">
        {rows.map((row) => (
          <ModuleRow key={row.code} row={row} onToggle={onToggle} />
        ))}
      </ul>
    </Card>
  );
}
