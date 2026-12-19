import { FileCheck, Gauge, Lock } from 'lucide-react';
import { InfoTip } from '@/components/InfoTip';
import { StatCard } from '@/components/StatCard';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';

const LIMIT_INFO = 'El tope diario se define en el servidor: no se puede cambiar desde esta pantalla.';

function StatValue({ value, legend }) {
  return (
    <>
      <div className="font-heading text-size-26 font-bold leading-tight text-ink">{value}</div>
      <div className="text-size-12 text-ink-soft">{legend}</div>
    </>
  );
}

export function WhatsAppStats({ dailyLimit, approvedTemplates, totalTemplates }) {
  const loaded = approvedTemplates !== null;
  const none = loaded && approvedTemplates === 0;
  let caption = 'No se pudo cargar';
  if (loaded) caption = none ? 'Ninguna lista para enviar' : 'Listas para enviar';

  return (
    <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
      <div role="region" aria-label="Tope diario" className="min-w-0">
        <StatCard label="Tope diario" icon={Gauge} className="h-full">
          <StatValue value={dailyLimit} legend="mensajes por día" />
          <div className="mt-3 flex w-full flex-col gap-1.5 sm:w-44">
            <div className="flex items-center gap-1">
              <Label htmlFor="whatsapp-daily-limit" className="text-size-13 font-medium text-ink-soft">
                Cambiar tope
              </Label>
              <InfoTip label="Por qué no se puede cambiar el tope">{LIMIT_INFO}</InfoTip>
            </div>
            <div className="relative">
              <Lock aria-hidden="true" className="pointer-events-none absolute top-1/2 left-3 size-3.5 -translate-y-1/2 text-ink-faint" />
              <Input id="whatsapp-daily-limit" value={dailyLimit} disabled readOnly className="pr-20 pl-8 tabular-nums" />
              <span aria-hidden="true" className="pointer-events-none absolute top-1/2 right-3 -translate-y-1/2 text-size-12 text-ink-faint">
                mensajes
              </span>
            </div>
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
