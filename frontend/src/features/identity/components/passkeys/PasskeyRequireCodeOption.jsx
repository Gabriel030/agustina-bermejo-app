import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { PasswordInput } from '@/components/ui/password-input';
import { Switch } from '@/components/ui/switch';
import { PasskeyErrorNotice } from '@/features/identity/components/passkeys/PasskeyErrorNotice';
import { useUpdatePasskeySettings } from '@/features/identity/hooks/usePasskeys';

function TurnOffDialog({ onClose }) {
  const update = useUpdatePasskeySettings();
  const [password, setPassword] = useState('');

  async function handleSubmit(event) {
    event.preventDefault();
    try {
      await update.mutateAsync({ requireMfaCode: false, currentPassword: password });
      onClose();
    } catch {
      setPassword('');
    }
  }

  return (
    <Dialog open onOpenChange={(next) => (!next && !update.isPending ? onClose() : undefined)}>
      <DialogContent showCloseButton={false}>
        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Dejar de pedir el código con huella</DialogTitle>
            <DialogDescription>Baja un poco la seguridad, así que confirmá con tu contraseña.</DialogDescription>
          </DialogHeader>
          <div>
            <label htmlFor="passkey-settings-password" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
              Contraseña actual
            </label>
            <PasswordInput id="passkey-settings-password" value={password} onChange={(event) => setPassword(event.target.value)} disabled={update.isPending} autoComplete="current-password" autoFocus />
          </div>
          <PasskeyErrorNotice error={update.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose} disabled={update.isPending}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" loading={update.isPending} disabled={update.isPending}>
              Confirmar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export function PasskeyRequireCodeOption({ enabled, lockedByRole }) {
  const update = useUpdatePasskeySettings();
  const [confirmingOff, setConfirmingOff] = useState(false);

  function handleChange(next) {
    if (next) update.mutate({ requireMfaCode: true });
    else setConfirmingOff(true);
  }

  return (
    <div className="flex flex-col gap-2 rounded-card border border-border bg-surface px-3 py-3">
      <div className="flex items-center gap-3">
        <div className="min-w-0 flex-1">
          <label id="passkey-require-code-label" htmlFor="passkey-require-code" className="block text-size-13 font-semibold text-ink">
            Pedir también el código de dos pasos al entrar con huella
          </label>
          <p id="passkey-require-code-hint" className="text-size-12 text-ink-faint">
            {lockedByRole ? 'Tu rol exige el código: se pide siempre y no se puede apagar.' : 'Más seguridad, un paso más. Tu verificación en dos pasos está activa.'}
          </p>
        </div>
        <Switch
          id="passkey-require-code"
          checked={lockedByRole || enabled}
          disabled={lockedByRole || update.isPending}
          onCheckedChange={handleChange}
          aria-describedby="passkey-require-code-hint"
        />
      </div>
      <PasskeyErrorNotice error={update.error} />
      {confirmingOff && <TurnOffDialog onClose={() => setConfirmingOff(false)} />}
    </div>
  );
}
