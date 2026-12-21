import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { Sheet, SheetContent, SheetDescription, SheetTitle } from '@/components/ui/sheet';
import { toast } from '@/components/ui/toast-store';
import { useDeactivateInstituteAdmin, useResendInstituteAdminAccess } from '@/features/platform/hooks/useInstituteAdmins';
import { instituteErrorMessage } from '@/features/platform/lib/instituteView';

export function InstituteAdminSheet({ instituteId, admin, hasPending, onClose }) {
  const resend = useResendInstituteAdminAccess(instituteId);
  const deactivate = useDeactivateInstituteAdmin(instituteId);
  const error = resend.error ?? deactivate.error;

  async function run(mutation, message) {
    try {
      await mutation.mutateAsync(admin.email);
      toast.success(message);
      onClose();
    } catch {
      return;
    }
  }

  return (
    <Sheet open={Boolean(admin)} onOpenChange={(next) => !next && onClose()}>
      <SheetContent>
        {admin && (
          <div className="flex flex-col gap-4 p-5">
            <div className="flex flex-col gap-1">
              <SheetTitle>{admin.fullName}</SheetTitle>
              <SheetDescription>{admin.email}</SheetDescription>
              <div><StatusPill tone={admin.active ? 'success' : 'neutral'} dot>{admin.active ? 'Activo' : 'De baja'}</StatusPill></div>
            </div>
            {hasPending && <Notice tone="warning" role="status">Hay un cambio pendiente para este ADMIN. Esperá a que el instituto lo aplique.</Notice>}
            {error && <Notice tone="danger" role="alert">{instituteErrorMessage(error)}</Notice>}
            {admin.active && (
              <div className="flex flex-col gap-2">
                <Button type="button" variant="outline" className="min-h-11" disabled={hasPending} loading={resend.isPending} onClick={() => run(resend, 'Pedido enviado. El mail sale cuando el instituto lo aplique.')}>
                  Reenviar mail con contraseña temporal
                </Button>
                <Button type="button" variant="destructive" className="min-h-11" disabled={hasPending} loading={deactivate.isPending} onClick={() => run(deactivate, 'Pedido de baja enviado.')}>
                  Dar de baja
                </Button>
              </div>
            )}
          </div>
        )}
      </SheetContent>
    </Sheet>
  );
}
