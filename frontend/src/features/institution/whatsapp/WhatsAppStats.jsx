import { FileCheck, Gauge, Lock } from 'lucide-react';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { cn } from '@/lib/utils';

const LIMIT_INFO = 'El tope diario se define en el servidor: no se puede cambiar desde esta pantalla.';

function IconBox({ icon: Icon, tone }) {
  return (
    <span className={cn('flex size-11 shrink-0 items-center justify-center rounded-card', tone)} aria-hidden="true">
      <Icon className="size-5" />
    </span>
  );
}

export function WhatsAppStats({ dailyLimit, approvedTemplates, totalTemplates }) {
  const loaded = approvedTemplates !== null;
  const none = loaded && approvedTemplates === 0;
  let caption = 'No se pudo cargar';
  if (loaded) caption = none ? 'Ninguna lista para enviar' : 'Listas para enviar';

  return (
    <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
      <Card className="flex flex-wrap items-center gap-4 p-5" role="region" aria-label="Tope diario">
        <IconBox icon={Gauge} tone="bg-accent-soft text-primary" />
        <div className="flex min-w-0 flex-1 basis-40 flex-col gap-0.5">
          <span className="text-size-12 font-bold uppercase tracking-wide text-ink-faint">Tope diario</span>
          <span className="font-heading text-size-20 font-bold tabular-nums text-ink">{dailyLimit}</span>
          <span className="text-size-12 text-ink-soft">mensajes por día</span>
        </div>
        <div className="flex w-full flex-col gap-1.5 sm:w-44">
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
      </Card>
      <Card className="flex items-center gap-4 p-5" role="region" aria-label="Plantillas aprobadas">
        <IconBox icon={FileCheck} tone={none ? 'bg-warning-bg text-warning-ink' : 'bg-success-bg text-success-ink'} />
        <div className="flex min-w-0 flex-col gap-0.5">
          <span className="text-size-12 font-bold uppercase tracking-wide text-ink-faint">Plantillas aprobadas</span>
          <span className="font-heading text-size-20 font-bold tabular-nums text-ink">{loaded ? `${approvedTemplates} de ${totalTemplates}` : '—'}</span>
          <span className="text-size-12 text-ink-soft">{caption}</span>
        </div>
      </Card>
    </div>
  );
}
