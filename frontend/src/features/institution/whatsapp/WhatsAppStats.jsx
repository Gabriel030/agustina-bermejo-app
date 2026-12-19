import { FileCheck, Gauge, Lock } from 'lucide-react';
import { InfoTip } from '@/components/InfoTip';
import { dailyLimitProblem, DAILY_LIMIT_MAX, DAILY_LIMIT_MIN } from './whatsAppApi';
import { StatCard } from '@/components/StatCard';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';

const LIMIT_INFO = 'Solo la Dirección puede cambiar el tope diario.';
const LIMIT_HELP = `Cada mensaje enviado tiene costo con el proveedor. Entre ${DAILY_LIMIT_MIN} y ${DAILY_LIMIT_MAX}.`;

function StatValue({ value, legend }) {
  return (
    <>
      <div className="font-heading text-size-26 font-bold leading-tight text-ink">{value}</div>
      <div className="text-size-12 text-ink-soft">{legend}</div>
    </>
  );
}

export function WhatsAppStats({ dailyLimit, draft, onDraftChange, readOnly, approvedTemplates, totalTemplates }) {
  const problem = dailyLimitProblem(draft);
  const loaded = approvedTemplates !== null;
  const none = loaded && approvedTemplates === 0;
  let caption = 'No se pudo cargar';
  if (loaded) caption = none ? 'Ninguna lista para enviar' : 'Listas para enviar';

  return (
    <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
      <div role="region" aria-label="Tope diario" className="min-w-0">
        <StatCard label="Tope diario" icon={Gauge} className="h-full">
          <StatValue value={dailyLimit} legend="mensajes por día" />
          <div className="mt-3 flex w-full flex-col gap-1.5 sm:w-56">
            <div className="flex items-center gap-1">
              <Label htmlFor="whatsapp-daily-limit" className="text-size-13 font-medium text-ink-soft">
                Cambiar tope
              </Label>
              {readOnly && <InfoTip label="Por qué no se puede cambiar el tope">{LIMIT_INFO}</InfoTip>}
            </div>
            <div className="relative">
              {readOnly && <Lock aria-hidden="true" className="pointer-events-none absolute top-1/2 left-3 size-3.5 -translate-y-1/2 text-ink-faint" />}
              <Input
                id="whatsapp-daily-limit"
                type="text"
                inputMode="numeric"
                value={draft ?? String(dailyLimit)}
                onChange={(event) => onDraftChange(event.target.value)}
                disabled={readOnly}
                readOnly={readOnly}
                aria-invalid={problem ? 'true' : undefined}
                aria-describedby="whatsapp-daily-limit-help"
                className={readOnly ? 'pr-20 pl-8 tabular-nums' : 'pr-20 tabular-nums'}
              />
              <span aria-hidden="true" className="pointer-events-none absolute top-1/2 right-3 -translate-y-1/2 text-size-12 text-ink-faint">
                mensajes
              </span>
            </div>
            <p id="whatsapp-daily-limit-help" role={problem ? 'alert' : undefined} className={problem ? 'text-size-12 text-danger-ink' : 'text-size-12 text-ink-faint'}>
              {problem ?? LIMIT_HELP}
            </p>
          </div>
        </StatCard>
      </div>
      <div role="region" aria-label="Plantillas aprobadas" className="min-w-0">
        <StatCard label="Plantillas aprobadas" icon={FileCheck} className="h-full">
          <StatValue value={loaded ? `${approvedTemplates} de ${totalTemplates}` : '—'} legend={caption} />
        </StatCard>
      </div>
    </div>
  );
}
