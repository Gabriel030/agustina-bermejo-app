import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { ModalMotivo } from '@/components/ModalMotivo';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { toast } from '@/components/ui/toast-store';
import { useRemoveRole } from '@/features/permissions/hooks/useRoles';
import { MIN_REASON_LENGTH, pluralize } from '@/features/permissions/lib/permissionGrid';

export function RemoveRoleDialog({ role, onClose, onViewPeople }) {
  const remove = useRemoveRole();

  if (role.personCount > 0) {
    return (
      <Dialog open onOpenChange={(open) => !open && onClose()}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>No se puede quitar {role.label}</DialogTitle>
            <DialogDescription>
              El rol tiene {pluralize(role.personCount, 'persona asignada', 'personas asignadas')}. Cambiales el rol y después quitalo.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button type="button" variant="outline" className="min-h-11" onClick={onClose}>Cerrar</Button>
            <Button type="button" variant="primary" className="min-h-11" onClick={onViewPeople}>Ver personas</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    );
  }

  const confirm = async (reason) => {
    try {
      await remove.mutateAsync({ code: role.code, reason });
    } catch {
      return false;
    }
    toast.success(`Quitamos el rol ${role.label}.`);
    onClose();
    return true;
  };

  return (
    <ModalMotivo
      open
      onClose={onClose}
      onConfirmar={confirm}
      confirmando={remove.isPending}
      requerido
      titulo={`Quitar rol ${role.label}`}
      descripcion="La columna desaparece de la grilla. Queda registrado en la auditoría con tu motivo."
      label="Motivo"
      placeholder="Por qué se quita el rol"
      confirmarLabel="Quitar rol"
      confirmarVariant="destructive"
      minLength={MIN_REASON_LENGTH}
      showCounter
      disableUntilMinLength
      mensajeRequerido="El motivo es obligatorio."
      errorMessage={remove.error ? describeMutationFailure(remove.error) : undefined}
    />
  );
}
