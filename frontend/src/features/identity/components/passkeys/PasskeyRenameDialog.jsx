import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { PasskeyErrorNotice } from '@/features/identity/components/passkeys/PasskeyErrorNotice';
import { useRenamePasskey } from '@/features/identity/hooks/usePasskeys';

export function PasskeyRenameDialog({ passkey, onClose }) {
  const rename = useRenamePasskey();
  const [name, setName] = useState(passkey?.deviceName ?? '');
  const trimmed = name.trim();

  async function handleSubmit(event) {
    event.preventDefault();
    try {
      await rename.mutateAsync({ id: passkey.id, deviceName: trimmed });
      onClose();
    } catch {
      return;
    }
  }

  return (
    <Dialog open={Boolean(passkey)} onOpenChange={(next) => (!next && !rename.isPending ? onClose() : undefined)}>
      <DialogContent showCloseButton={false}>
        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Cambiar nombre</DialogTitle>
            <DialogDescription className="sr-only">Elegí un nombre para reconocer este dispositivo.</DialogDescription>
          </DialogHeader>
          <div>
            <label htmlFor="passkey-rename" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
              Nombre
            </label>
            <Input id="passkey-rename" value={name} onChange={(event) => setName(event.target.value)} maxLength={60} disabled={rename.isPending} className="max-md:h-11" autoFocus />
          </div>
          <PasskeyErrorNotice error={rename.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose} disabled={rename.isPending}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" loading={rename.isPending} disabled={rename.isPending || !trimmed || trimmed === passkey?.deviceName}>
              Guardar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
