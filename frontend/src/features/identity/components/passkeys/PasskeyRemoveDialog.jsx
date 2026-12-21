import { PasskeyErrorNotice } from '@/features/identity/components/passkeys/PasskeyErrorNotice';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { useRemovePasskey } from '@/features/identity/hooks/usePasskeys';

export function PasskeyRemoveDialog({ passkey, onClose, onRemoved }) {
  const remove = useRemovePasskey();

  async function handleConfirm() {
    try {
      await remove.mutateAsync(passkey.id);
      onRemoved(passkey);
    } catch {
      return;
    }
  }

  return (
    <ConfirmActionDialog
      open={Boolean(passkey)}
      onOpenChange={(next) => (next ? undefined : onClose())}
      title={`¿Quitar «${passkey?.deviceName ?? ''}»?`}
      description="Ese dispositivo ya no podrá entrar con huella. Seguirás ingresando con tu contraseña."
      confirmLabel="Quitar dispositivo"
      pending={remove.isPending}
      onConfirm={handleConfirm}
    >
      <PasskeyErrorNotice error={remove.error} />
    </ConfirmActionDialog>
  );
}
