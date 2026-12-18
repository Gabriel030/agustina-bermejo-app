import { MessageCircle, TriangleAlert } from 'lucide-react';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { Switch } from '@/components/ui/switch';
import { cn } from '@/lib/utils';
import { isUnavailable, stateLabel } from './whatsAppApi';

const AUDIENCE_TIP = 'Salen solo a quienes aceptaron recibir WhatsApp y con una plantilla aprobada. El correo no cambia.';

function statusLine(setting) {
  if (isUnavailable(setting)) return setting.enabled ? 'Activado, pero no está saliendo nada.' : 'Todavía no se puede activar.';
  return setting.enabled ? 'Los avisos masivos salen también por WhatsApp.' : 'Los envíos masivos por WhatsApp están detenidos. El correo sigue igual.';
}

function iconTone(setting) {
  if (setting.enabled) return 'bg-success-bg text-success-ink';
  return isUnavailable(setting) ? 'bg-warning-bg text-warning-ink' : 'bg-neutral-bg text-ink-faint';
}

export function WhatsAppStatusCard({ setting, enabled, readOnly, approvedTemplates, onToggle }) {
  const unavailable = isUnavailable(setting);
  const withoutTemplates = setting.enabled && approvedTemplates === 0;

  return (
    <Card className="flex flex-col gap-5 p-5" aria-label="Estado de WhatsApp" role="region">
      <div className="flex flex-wrap items-center gap-4">
        <span className={cn('flex size-12 shrink-0 items-center justify-center rounded-card', iconTone(setting))} aria-hidden="true">
          <MessageCircle className="size-6" />
        </span>
        <div className="flex min-w-0 flex-1 basis-56 flex-col gap-1">
          <div className="flex flex-wrap items-center gap-1 font-heading text-size-20 font-bold text-ink">
            Envío por WhatsApp
            <InfoTip label="Quiénes reciben los mensajes">{AUDIENCE_TIP}</InfoTip>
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
              {stateLabel(enabled)}
            </span>
            <Switch checked={enabled} disabled={unavailable && !setting.enabled} aria-label="Envío por WhatsApp" onCheckedChange={onToggle} />
          </div>
        )}
      </div>
      {readOnly && <ReadOnlyNotice role="status">Los cambios los hace el director.</ReadOnlyNotice>}
      {unavailable && !setting.enabled && (
        <>
          <Notice tone="warning" role="status" icon={TriangleAlert} title="Para activarlo falta">
            <ul className="mt-1 flex flex-col gap-1.5">
              {setting.pendingRequirements.map((requirement) => (
                <li key={requirement} className="flex items-center gap-2">
                  <span className="size-4 shrink-0 rounded-full border-2 border-warning" aria-hidden="true" />
                  {requirement}
                </li>
              ))}
            </ul>
          </Notice>
          <p className="text-size-13 text-ink-soft">Pedile a soporte técnico que complete estos requisitos.</p>
        </>
      )}
      {unavailable && setting.enabled && (
        <Notice tone="danger" role="alert" icon={TriangleAlert} title="El proveedor no está disponible.">
          Por ahora no sale ningún mensaje por WhatsApp, pero podés desactivarlo.
        </Notice>
      )}
      {withoutTemplates && (
        <Notice tone="danger" role="alert" icon={TriangleAlert} title="Ninguna plantilla aprobada.">
          Hasta que haya una, los envíos por WhatsApp no salen.
        </Notice>
      )}
    </Card>
  );
}
