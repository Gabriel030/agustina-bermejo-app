import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { MAX_VALIDITY_DAYS, MIN_VALIDITY_DAYS, parseValidityDays } from '../lib/temporaryPasswordValidity';
import { notifyInvitationError } from '../hooks/useWaveActionController';
import { useInvitationWaveSettings, useUpdateInvitationWaveSettings } from '../hooks/useInvitationWaves';

const FIELD_ID = 'temporary-password-days';
const HINT = 'Es lo que dura la contraseña temporal que llega por mail. Pasado ese plazo hay que pedir un reenvío.';

function SettingsForm({ savedDays, canEdit, access }) {
  const [value, setValue] = useState(String(savedDays));
  const [error, setError] = useState(null);
  const update = useUpdateInvitationWaveSettings();

  function submit(event) {
    event.preventDefault();
    const parsed = parseValidityDays(value);
    setError(parsed.error ?? null);
    if (parsed.error) return;
    update.mutate(
      { temporaryPasswordValidityDays: parsed.days },
      {
        onSuccess: () => toast.success('Duración guardada', { description: 'Rige para las contraseñas que se emitan desde ahora.' }),
        onError: (err) => notifyInvitationError(err, access, 'manage'),
      },
    );
  }

  return (
    <form onSubmit={submit} noValidate className="flex flex-col gap-3 md:flex-row md:items-end">
      <div className="flex min-w-0 flex-col gap-1.5 md:w-72">
        <Label htmlFor={FIELD_ID} className="text-size-13-5 font-semibold">
          Duración de la contraseña temporal (días)
        </Label>
        <Input
          id={FIELD_ID}
          type="number"
          inputMode="numeric"
          min={MIN_VALIDITY_DAYS}
          max={MAX_VALIDITY_DAYS}
          className="h-11 md:h-8"
          value={value}
          disabled={!canEdit || update.isPending}
          aria-invalid={error ? true : undefined}
          aria-describedby={`${FIELD_ID}-hint${error ? ` ${FIELD_ID}-error` : ''}`}
          onChange={(event) => setValue(event.target.value)}
        />
        <span id={`${FIELD_ID}-hint`} className="text-size-12-5 text-ink-faint">
          {HINT}
        </span>
        {error && (
          <FieldError id={`${FIELD_ID}-error`} className="font-semibold">
            {error}
          </FieldError>
        )}
      </div>
      {canEdit && (
        <Button type="submit" className="h-11 md:h-8" loading={update.isPending}>
          Guardar
        </Button>
      )}
    </form>
  );
}

export function TemporaryPasswordSettingsCard({ access }) {
  const settings = useInvitationWaveSettings({ enabled: access.read });
  const days = settings.data?.temporaryPasswordValidityDays;
  if (days === undefined) return null;
  return (
    <Card className="p-4">
      <SettingsForm key={days} savedDays={days} canEdit={access.manage} access={access} />
    </Card>
  );
}
