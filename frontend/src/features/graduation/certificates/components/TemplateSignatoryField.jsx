import { Checkbox } from '@/components/ui/checkbox';
import { Label } from '@/components/ui/label';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';

export const MAX_TEMPLATE_SIGNATORIES = 2;

function toggled(selectedIds, id, checked) {
  if (checked) return [...selectedIds.filter((current) => current !== id), id].slice(0, MAX_TEMPLATE_SIGNATORIES);
  return selectedIds.filter((current) => current !== id);
}

export function TemplateSignatoryField({ selectedIds, signatories, readOnly, error, onChange }) {
  const unavailable = selectedIds.filter((id) => !signatories.some((signatory) => signatory.id === id));
  const full = selectedIds.length >= MAX_TEMPLATE_SIGNATORIES;
  return (
    <fieldset className="flex flex-col gap-2" aria-describedby={error ? 'template-signatories-error' : undefined}>
      <legend className="text-size-14 font-medium text-ink">Firmas que aparecen</legend>
      <ul className="flex flex-col gap-1">
        {signatories.map((signatory) => {
          const checked = selectedIds.includes(signatory.id);
          const inputId = `template-signatory-${signatory.id}`;
          return (
            <li key={signatory.id} className="flex min-h-11 items-center gap-3 md:min-h-9">
              <Checkbox
                id={inputId}
                checked={checked}
                disabled={readOnly || (!checked && full)}
                onCheckedChange={(next) => onChange(toggled(selectedIds, signatory.id, next === true))}
              />
              <Label htmlFor={inputId} className="flex flex-wrap items-center gap-x-2 gap-y-1 font-normal">
                <span>
                  {signatory.name} · {signatory.role}
                </span>
                {checked && (
                  <StatusPill tone={signatory.hasSignature ? 'success' : 'warning'}>
                    {signatory.hasSignature ? 'Firma cargada' : 'Sin firma cargada'}
                  </StatusPill>
                )}
              </Label>
            </li>
          );
        })}
      </ul>
      {unavailable.length > 0 && <Notice tone="warning">El firmante elegido ya no está disponible. Elegí otro.</Notice>}
      {error && (
        <span id="template-signatories-error" role="alert" className="text-size-12 font-medium text-danger">
          {error}
        </span>
      )}
    </fieldset>
  );
}
