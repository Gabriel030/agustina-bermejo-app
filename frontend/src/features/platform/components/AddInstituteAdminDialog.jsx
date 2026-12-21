import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { toast } from '@/components/ui/toast-store';
import { InstituteAdminFields } from '@/features/platform/components/InstituteAdminFields';
import { useCreateInstituteAdmin } from '@/features/platform/hooks/useInstituteAdmins';
import { EMPTY_ADMIN, adminRequestOf, validateAdmin } from '@/features/platform/lib/instituteAdmins';
import { instituteErrorMessage } from '@/features/platform/lib/instituteView';

export function AddInstituteAdminDialog({ instituteId, open, onClose }) {
  const [admin, setAdmin] = useState(EMPTY_ADMIN);
  const [errors, setErrors] = useState({});
  const mutation = useCreateInstituteAdmin(instituteId);

  function close() {
    setAdmin(EMPTY_ADMIN);
    setErrors({});
    mutation.reset();
    onClose();
  }

  async function submit(event) {
    event.preventDefault();
    const next = validateAdmin(admin);
    setErrors(next);
    if (Object.keys(next).length > 0) return;
    try {
      await mutation.mutateAsync(adminRequestOf(admin));
      toast.success('Pedido enviado. El instituto lo aplica en unos minutos.');
      close();
    } catch {
      return;
    }
  }

  return (
    <Dialog open={open} onOpenChange={(next) => !next && close()}>
      <DialogContent>
        <form onSubmit={submit} noValidate className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Agregar ADMIN</DialogTitle>
            <DialogDescription>
              Le llega un mail con una contraseña temporal. La cambia en el primer ingreso. El alta se aplica cuando el instituto consulta al panel, hasta unos 5 minutos.
            </DialogDescription>
          </DialogHeader>
          <InstituteAdminFields idPrefix="add-admin" admin={admin} errors={errors} onChange={setAdmin} />
          {mutation.isError && <Notice tone="danger" role="alert">{instituteErrorMessage(mutation.error)}</Notice>}
          <DialogFooter>
            <Button type="button" variant="outline" className="min-h-11" onClick={close}>Cancelar</Button>
            <Button type="submit" className="min-h-11" loading={mutation.isPending}>Agregar</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
