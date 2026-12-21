import { useState } from 'react';
import { Fingerprint } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { PasswordInput } from '@/components/ui/password-input';
import { PasskeyErrorNotice } from '@/features/identity/components/passkeys/PasskeyErrorNotice';
import { usePasskeyActivationFlow } from '@/features/identity/hooks/usePasskeyActivationFlow';
import { isPasskeyRetryable } from '@/features/identity/lib/passkeyErrors';

const SHEET_CLASS = 'max-md:top-auto max-md:bottom-0 max-md:max-w-full max-md:translate-y-0 max-md:rounded-b-none';

function PasswordStep({ flow, onCancel }) {
  const [password, setPassword] = useState('');

  async function handleSubmit(event) {
    event.preventDefault();
    await flow.submitPassword(password);
    setPassword('');
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
      <DialogHeader>
        <DialogTitle>Activar ingreso con huella</DialogTitle>
        <DialogDescription>Confirmá que sos vos con tu contraseña.</DialogDescription>
      </DialogHeader>
      <div>
        <label htmlFor="passkey-activation-password" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
          Contraseña actual
        </label>
        <PasswordInput
          id="passkey-activation-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          disabled={flow.isStarting}
          autoComplete="current-password"
          autoFocus
        />
        <p className="mt-1.5 text-size-12 text-ink-faint">Si ingresás solo con Google, dejalo vacío.</p>
      </div>
      <PasskeyErrorNotice error={flow.error} />
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel} disabled={flow.isStarting}>
          Cancelar
        </Button>
        <Button type="submit" variant="primary" loading={flow.isStarting} disabled={flow.isStarting}>
          Continuar
        </Button>
      </DialogFooter>
    </form>
  );
}

function WaitingStep({ flow, onCancel }) {
  const failed = Boolean(flow.error);
  return (
    <div className="flex flex-col gap-4">
      <DialogHeader>
        <DialogTitle>Confirmá en tu dispositivo</DialogTitle>
        <DialogDescription className="sr-only">Seguí las indicaciones de tu dispositivo para confirmar.</DialogDescription>
      </DialogHeader>
      <div role="status" aria-live="polite" className="flex flex-col items-center gap-2 rounded-card bg-accent-soft px-4 py-6 text-center text-ink">
        <Fingerprint className="size-9 text-accent-ink" aria-hidden="true" />
        <b className="font-heading text-size-16">{failed ? 'No pudimos confirmar' : 'Usá tu huella, rostro o PIN'}</b>
        <span className="text-size-12 text-ink-soft">{failed ? 'Revisá el aviso de abajo.' : 'Esperando la confirmación de tu dispositivo…'}</span>
      </div>
      <PasskeyErrorNotice error={flow.error} />
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancelar
        </Button>
        {failed && flow.mustRestart && (
          <Button type="button" variant="primary" onClick={flow.restart}>
            Empezar de nuevo
          </Button>
        )}
        {failed && !flow.mustRestart && isPasskeyRetryable(flow.error) && (
          <Button type="button" variant="primary" onClick={flow.retryCredential}>
            Reintentar
          </Button>
        )}
      </DialogFooter>
    </div>
  );
}

function NameStep({ flow, onCancel }) {
  const [name, setName] = useState(flow.deviceName);
  const trimmed = name.trim();

  async function handleSubmit(event) {
    event.preventDefault();
    await flow.submitName(trimmed);
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
      <DialogHeader>
        <DialogTitle>Poné un nombre a este dispositivo</DialogTitle>
        <DialogDescription className="sr-only">El nombre te ayuda a reconocer el dispositivo en la lista.</DialogDescription>
      </DialogHeader>
      <div>
        <label htmlFor="passkey-device-name" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
          Nombre
        </label>
        <Input
          id="passkey-device-name"
          value={name}
          onChange={(event) => setName(event.target.value)}
          maxLength={60}
          disabled={flow.isSaving}
          className="max-md:h-11"
          autoFocus
        />
        <p className="mt-1.5 text-size-12 text-ink-faint">Así lo reconocés en la lista. Lo podés cambiar después.</p>
      </div>
      <PasskeyErrorNotice error={flow.error} />
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel} disabled={flow.isSaving}>
          Cancelar
        </Button>
        {flow.mustRestart ? (
          <Button type="button" variant="primary" onClick={flow.restart}>
            Empezar de nuevo
          </Button>
        ) : (
          <Button type="submit" variant="primary" loading={flow.isSaving} disabled={flow.isSaving || !trimmed}>
            Guardar
          </Button>
        )}
      </DialogFooter>
    </form>
  );
}

export function PasskeyActivationDialog({ open, onOpenChange, onActivated, onPasswordChangeRequired }) {
  const flow = usePasskeyActivationFlow({ onActivated, onPasswordChangeRequired });
  const busy = flow.isStarting || flow.isSaving;
  const close = () => onOpenChange(false);

  return (
    <Dialog open={open} onOpenChange={(next) => (busy ? undefined : onOpenChange(next))}>
      <DialogContent className={SHEET_CLASS} showCloseButton={false}>
        {flow.step === 'password' && <PasswordStep flow={flow} onCancel={close} />}
        {flow.step === 'waiting' && <WaitingStep flow={flow} onCancel={close} />}
        {flow.step === 'name' && <NameStep flow={flow} onCancel={close} />}
      </DialogContent>
    </Dialog>
  );
}
