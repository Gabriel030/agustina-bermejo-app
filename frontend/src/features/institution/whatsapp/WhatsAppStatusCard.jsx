import { Info, LockKeyhole, MessageCircle, TriangleAlert } from 'lucide-react';
import { GlassCard } from '@/components/GlassCard';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip';
import { cn } from '@/lib/utils';
import { isUnavailable, stateLabel } from './whatsAppApi';

const AUDIENCE_TIP = 'Salen solo a quienes aceptaron recibir WhatsApp y con una plantilla aprobada. El correo no cambia.';

function statusLine(setting) {
  if (isUnavailable(setting)) return setting.enabled ? 'Encendido, pero no está saliendo nada.' : 'No se puede encender todavía.';
  return setting.enabled ? 'Los avisos masivos salen también por WhatsApp.' : 'Los envíos masivos por WhatsApp están detenidos. El correo sigue igual.';
}

function iconTone(setting) {
  if (setting.enabled) return 'bg-success-bg text-success-ink';
  return isUnavailable(setting) ? 'bg-warning-bg text-warning-ink' : 'bg-neutral-bg text-ink-faint';
}

export function WhatsAppStatusCard({ setting, readOnly, approvedTemplates, onToggle }) {
  const unavailable = isUnavailable(setting);
  const withoutTemplates = setting.enabled && approvedTemplates === 0;

  return (
    <GlassCard className="flex flex-col gap-5 p-5" aria-label="Estado de WhatsApp" role="region">
      <div className="flex flex-wrap items-center gap-4">
        <span className={cn('flex size-12 shrink-0 items-center justify-center rounded-card', iconTone(setting))} aria-hidden="true">
          <MessageCircle className="size-6" />
        </span>
        <div className="flex min-w-0 flex-1 basis-56 flex-col gap-1">
          <div className="flex flex-wrap items-center gap-1 font-heading text-size-20 font-bold text-ink">
            Envío por WhatsApp
            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  variant="subtle"
                  size="icon-xs"
                  aria-label="Quiénes reciben los mensajes"
                  className="relative rounded-full after:absolute after:-inset-2.5 after:content-['']"
                >
                  <Info className="size-4" aria-hidden="true" />
                </Button>
              </TooltipTrigger>
              <TooltipContent>{AUDIENCE_TIP}</TooltipContent>
            </Tooltip>
          </div>
          <p className="text-size-13 text-ink-soft">{statusLine(setting)}</p>
        </div>
        {readOnly ? (
          <StatusPill tone={setting.enabled ? 'success' : 'neutral'} dot>
            {stateLabel(setting.enabled)}
          </StatusPill>
        ) : (
          <div className="flex w-full items-center justify-between gap-2.5 border-t border-border pt-3.5 sm:w-auto sm:border-t-0 sm:pt-0">
            <span aria-hidden="true" className="text-size-13 font-semibold text-ink-soft">
              {stateLabel(setting.enabled)}
            </span>
            <Switch checked={setting.enabled} disabled={unavailable && !setting.enabled} aria-label="Envío por WhatsApp" onCheckedChange={onToggle} />
          </div>
        )}
      </div>
      {readOnly && (
        <Notice tone="accent" role="status" className="flex items-center gap-2.5 text-size-13">
          <LockKeyhole className="size-4 shrink-0" aria-hidden="true" />
          <span>Solo lectura. Los cambios los hace el director.</span>
        </Notice>
      )}
      {unavailable && !setting.enabled && (
        <Notice tone="warning" role="status" className="flex items-start gap-2.5 text-size-13">
          <TriangleAlert className="mt-0.5 size-4 shrink-0 text-warning-ink" aria-hidden="true" />
          <div className="flex flex-col gap-1.5">
            <b className="font-bold">Para encenderlo falta</b>
            <ul className="flex flex-col gap-1.5">
              {setting.pendingRequirements.map((requirement) => (
                <li key={requirement} className="flex items-center gap-2">
                  <span className="size-4 shrink-0 rounded-full border-2 border-warning" aria-hidden="true" />
                  {requirement}
                </li>
              ))}
            </ul>
            <span className="text-size-12 text-ink-faint">Se configura en el servidor, no desde esta pantalla.</span>
          </div>
        </Notice>
      )}
      {unavailable && setting.enabled && (
        <Notice tone="danger" role="alert" className="flex items-start gap-2.5 text-size-13">
          <TriangleAlert className="mt-0.5 size-4 shrink-0 text-danger-ink" aria-hidden="true" />
          <span>
            <b className="font-bold">El proveedor no está disponible.</b> Por ahora no sale ningún mensaje por WhatsApp, pero podés apagarlo.
          </span>
        </Notice>
      )}
      {withoutTemplates && (
        <Notice tone="danger" role="alert" className="flex items-start gap-2.5 text-size-13">
          <TriangleAlert className="mt-0.5 size-4 shrink-0 text-danger-ink" aria-hidden="true" />
          <span>
            <b className="font-bold">Ninguna plantilla aprobada.</b> Hasta que haya una, los envíos por WhatsApp no salen.
          </span>
        </Notice>
      )}
    </GlassCard>
  );
}
