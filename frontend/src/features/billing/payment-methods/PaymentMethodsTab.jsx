import { CircleCheck, Circle } from 'lucide-react';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { StatusPill } from '@/components/StatusPill';
import { Switch } from '@/components/ui/switch';
import { useMyModules } from '@/hooks/useMyModules';
import { SETTING_CATALOG, switchStateLabel } from './paymentMethods';

const NOT_ENABLED_TIP = 'El instituto no tiene este medio habilitado. Lo habilita el dueño de la plataforma.';
const NOTIFICATIONS_TIP =
  'Interruptor maestro del instituto. Si está apagado, no sale ningún aviso de cobranza a los alumnos. Si está encendido, rigen los recordatorios y las preferencias de cada usuario.';
const GATEWAY_REQUIREMENTS_TIP = 'La pasarela online cobra con tarjeta solo si el instituto cumple lo que sigue.';

function SettingRow({ entry, checked, readOnly, tip, onToggle }) {
  const catalog = SETTING_CATALOG[entry.key];
  const Icon = catalog.icon;
  const available = entry.platformEnabled;
  const on = available && checked;
  const stateText = switchStateLabel(on);
  return (
    <li className="flex items-center gap-3 px-5 py-3">
      <span
        className={`flex size-10 shrink-0 items-center justify-center rounded-card ${available ? 'bg-accent-soft text-primary' : 'bg-neutral-bg text-ink-faint'}`}
        aria-hidden="true"
      >
        <Icon className="size-5" />
      </span>
      <div className="flex min-w-0 flex-1 flex-col gap-0.5">
        <span className="flex items-center gap-1">
          <span id={`setting-${entry.key}-name`} className="font-heading text-size-14 font-semibold text-ink">
            {catalog.label}
          </span>
          {tip && <InfoTip label={`Más información sobre ${catalog.label.toLowerCase()}`}>{tip}</InfoTip>}
        </span>
        <span className="text-size-13 text-ink-soft">{catalog.description}</span>
      </div>
      {readOnly ? (
        <StatusPill tone={on ? 'success' : 'neutral'} dot>
          {stateText}
        </StatusPill>
      ) : (
        <>
          <span className="text-size-13 text-ink-soft">{stateText}</span>
          <Switch
            checked={on}
            disabled={!available}
            aria-labelledby={`setting-${entry.key}-name`}
            onCheckedChange={() => onToggle(entry.key)}
          />
        </>
      )}
    </li>
  );
}

function Section({ id, title, children }) {
  return (
    <section aria-labelledby={id}>
      <h2 id={id} className="px-5 pb-1 pt-4 font-heading text-size-12 font-semibold uppercase tracking-wide text-ink-faint">
        {title}
      </h2>
      <ul className="divide-y divide-border">{children}</ul>
    </section>
  );
}

function GatewayRequirements({ billingMode, isLoading }) {
  const fullBilling = billingMode === 'FULL';
  const StateIcon = fullBilling ? CircleCheck : Circle;
  return (
    <Card className="flex flex-col gap-3 p-5">
      <div className="flex items-center gap-1">
        <h2 className="font-heading text-size-15 font-semibold text-ink">Qué hace falta para cobrar con tarjeta</h2>
        <InfoTip label="Qué hace falta para cobrar con tarjeta">{GATEWAY_REQUIREMENTS_TIP}</InfoTip>
      </div>
      <ul>
        <li className="flex items-start gap-2 text-size-13">
          <StateIcon className={`mt-0.5 size-4 shrink-0 ${fullBilling ? 'text-success' : 'text-ink-faint'}`} aria-hidden="true" />
          <span className="text-ink">
            <b className="font-semibold">Facturación en modo completo</b>
            {' · '}
            <span className="text-ink-soft">La pasarela solo cobra con facturación completa</span>
            <span className="sr-only">{isLoading ? '. Verificando.' : fullBilling ? '. Cumplido.' : '. Falta.'}</span>
          </span>
        </li>
      </ul>
    </Card>
  );
}

export function PaymentMethodsTab({ entries, drafts, readOnly, onToggle }) {
  const modules = useMyModules();
  return (
    <>
      {readOnly && <ReadOnlyNotice role="status">Los cambios los hace el director.</ReadOnlyNotice>}
      <Card className="flex flex-col pb-2">
        <Section id="payment-methods-heading" title="Medios de pago">
          {entries.methods.map((entry) => (
            <SettingRow key={entry.key} entry={entry} checked={drafts[entry.key] ?? entry.enabled} readOnly={readOnly} tip={entry.platformEnabled ? null : NOT_ENABLED_TIP} onToggle={onToggle} />
          ))}
        </Section>
        <Section id="payment-notifications-heading" title="Avisos">
          <SettingRow
            entry={entries.notifications}
            checked={drafts[entries.notifications.key] ?? entries.notifications.enabled}
            readOnly={readOnly}
            tip={entries.notifications.platformEnabled ? NOTIFICATIONS_TIP : NOT_ENABLED_TIP}
            onToggle={onToggle}
          />
        </Section>
      </Card>
      {entries.methods.some((entry) => entry.key === 'GATEWAY') && (
        <GatewayRequirements billingMode={modules.billingMode} isLoading={modules.isLoading} />
      )}
    </>
  );
}
