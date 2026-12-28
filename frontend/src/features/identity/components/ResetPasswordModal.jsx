import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { describeError } from '@/api/describeError';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Notice } from '@/components/Notice';

export function ResetPasswordModal({ open, onClose, email, onConfirmar, isPending, invitation = false }) {
  const [enviado, setEnviado] = useState(false);
  const [errorMessage, setErrorMessage] = useState(null);

  function handleClose() {
    setEnviado(false);
    setErrorMessage(null);
    onClose();
  }

  async function handleConfirmar() {
    setErrorMessage(null);
    try {
      await onConfirmar();
    } catch (error) {
      setErrorMessage(describeError(error).message);
      return;
    }
    setEnviado(true);
    setTimeout(handleClose, 2000);
  }

  return (
    <Dialog open={open} onOpenChange={(o) => !o && handleClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{invitation ? 'Reenviar invitación' : 'Resetear contraseña'}</DialogTitle>
          <DialogDescription>
            {enviado
              ? `Email enviado a ${email}.`
              : invitation
                ? `¿Enviar una nueva contraseña temporal a ${email}? Las anteriores dejan de servir y la nueva vence en 24 horas.`
                : `¿Enviar una contraseña temporal a ${email}? La actual deja de servir y la nueva vence en 24 horas.`}
          </DialogDescription>
        </DialogHeader>

        {errorMessage && (
          <Notice tone="danger" role="alert" className="font-semibold">
            {errorMessage}
          </Notice>
        )}

        {!enviado && (
          <DialogFooter>
            <Button variant="outline" onClick={handleClose} disabled={isPending}>
              Cancelar
            </Button>
            <Button onClick={handleConfirmar} disabled={isPending}>
              {isPending ? 'Enviando...' : invitation ? 'Enviar invitación' : 'Enviar contraseña temporal'}
            </Button>
          </DialogFooter>
        )}
      </DialogContent>
    </Dialog>
  );
}
