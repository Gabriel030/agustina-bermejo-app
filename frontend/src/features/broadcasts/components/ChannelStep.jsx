import { Card } from '@/components/Card';
import { ChoiceChip } from '@/components/ChoiceChip';
import { Input } from '@/components/ui/input';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';
import { useWhatsAppSetting } from '@/features/institution';
import { CHANNEL_LABELS, WHATSAPP_API_CHANNEL } from '../lib/broadcastWizard';

const WHATSAPP_OFF_HINT = 'El Director lo activa desde Instituto > WhatsApp. Mientras tanto, los avisos salen solo por correo.';

export function ChannelStep({ state, onChange }) {
  const { data: whatsAppSetting } = useWhatsAppSetting();
  const whatsAppApiAvailable = Boolean(whatsAppSetting?.enabled) && whatsAppSetting.pendingRequirements.length === 0;

  return (
    <Card className="flex flex-col gap-5 p-5">
      <div className="flex flex-col gap-1.5">
        <label htmlFor="broadcast-name" className="text-size-13 font-semibold text-ink">
          Nombre interno
        </label>
        <Input id="broadcast-name" value={state.name} onChange={(event) => onChange({ name: event.target.value })} />
      </div>
      <div className="flex flex-col gap-1.5">
        <span className="text-size-13 font-semibold text-ink">Canal</span>
        <div role="group" aria-label="Canal" className="flex flex-wrap gap-2">
          {Object.entries(CHANNEL_LABELS).map(([key, label]) =>
            key === WHATSAPP_API_CHANNEL && !whatsAppApiAvailable ? (
              <TooltipProvider key={key}>
                <Tooltip>
                  <TooltipTrigger asChild>
                    <span tabIndex={0}>
                      <ChoiceChip selected={false} disabled>
                        {label}
                      </ChoiceChip>
                    </span>
                  </TooltipTrigger>
                  <TooltipContent>{WHATSAPP_OFF_HINT}</TooltipContent>
                </Tooltip>
              </TooltipProvider>
            ) : (
              <ChoiceChip key={key} selected={state.channel === key} onClick={() => onChange({ channel: key })}>
                {label}
              </ChoiceChip>
            ),
          )}
        </div>
      </div>
      <div className="flex flex-col gap-1.5">
        <span className="text-size-13 font-semibold text-ink">Categoría</span>
        <div role="group" aria-label="Categoría" className="flex flex-wrap gap-2">
          <ChoiceChip selected onClick={() => {}}>
            Institucional
          </ChoiceChip>
          <TooltipProvider>
            <Tooltip>
              <TooltipTrigger asChild>
                <span tabIndex={0}>
                  <ChoiceChip selected={false} disabled>
                    Promocional
                  </ChoiceChip>
                </span>
              </TooltipTrigger>
              <TooltipContent>Se habilita al validar el marco legal. Hasta entonces solo salen avisos institucionales.</TooltipContent>
            </Tooltip>
          </TooltipProvider>
        </div>
      </div>
    </Card>
  );
}
