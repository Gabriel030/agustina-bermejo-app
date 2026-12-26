import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/charts/InfoTip';

export function BillingSettingsSection({ title, tipLabel, tip, children }) {
  return (
    <Card className="flex flex-col gap-2 p-5">
      <div className="flex items-center gap-1">
        <h3 className="font-heading text-size-17 font-semibold text-ink">{title}</h3>
        {tip && <InfoTip label={tipLabel}>{tip}</InfoTip>}
      </div>
      <div className="flex flex-col divide-y divide-border">{children}</div>
    </Card>
  );
}

export function BillingSettingRow({ icon: Icon, title, description, htmlFor, tipLabel, tip, children }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 py-4">
      <div className="flex min-w-0 items-center gap-3">
        <span className="flex size-10 shrink-0 items-center justify-center rounded-control bg-accent-soft text-primary" aria-hidden="true">
          <Icon className="size-5" />
        </span>
        <div className="flex min-w-0 flex-col gap-0.5">
          <div className="flex items-center gap-1">
            <Label htmlFor={htmlFor} className="font-semibold">{title}</Label>
            {tip && <InfoTip label={tipLabel}>{tip}</InfoTip>}
          </div>
          <p className="text-size-13 text-ink-faint">{description}</p>
        </div>
      </div>
      <div className="flex w-full flex-col items-stretch gap-2 sm:w-auto sm:items-end">{children}</div>
    </div>
  );
}

export function BillingSettingSwitch({ id, checked, onCheckedChange }) {
  return (
    <div className="flex min-h-11 items-center gap-3">
      <Switch id={id} checked={checked} onCheckedChange={onCheckedChange} />
      <span className="min-w-24 text-size-14 font-semibold text-ink">{checked ? 'Activado' : 'Desactivado'}</span>
    </div>
  );
}
