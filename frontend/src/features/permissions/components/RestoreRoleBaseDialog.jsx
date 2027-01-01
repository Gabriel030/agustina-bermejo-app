import { useState } from 'react';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { toast } from '@/components/ui/toast-store';
import { ReasonField } from '@/features/permissions/components/ReasonField';
import { useRestoreRoleBase } from '@/features/permissions/hooks/useRoles';
import { MIN_REASON_LENGTH } from '@/features/permissions/lib/permissionGrid';

export function RestoreRoleBaseDialog({ role, differences, catalogIndex, onClose }) {
  const [reason, setReason] = useState('');
  const [acknowledged, setAcknowledged] = useState(false);
  const restore = useRestoreRoleBase();
  const entries = [...(differences ?? [])];
  const restoresSensitive = entries.some(([code, difference]) => difference === 'REMOVED' && catalogIndex.get(code)?.sensitive);
  const rows = entries.map(([code, difference]) => ({
    key: code,
    label: catalogIndex.get(code)?.description ?? code,
    today: difference === 'ADDED' ? 'Con permiso' : 'Sin permiso',
    next: difference === 'ADDED' ? 'Sin permiso' : 'Con permiso',
    difference: difference === 'ADDED' ? 'Se quita' : 'Se vuelve a dar',
  }));

  const confirm = async () => {
    try {
      await restore.mutateAsync({ code: role.code, reason: reason.trim(), sensitiveConfirmed: restoresSensitive && acknowledged });
    } catch {
      return;
    }
    toast.success(`${role.label} volvió a sus permisos base.`);
    onClose();
  };

  return (
    <Dialog open onOpenChange={(open) => !open && !restore.isPending && onClose()}>
      <DialogContent className="flex max-h-[calc(100dvh-2rem)] flex-col sm:max-w-170">
        <DialogHeader>
          <DialogTitle>Restaurar base de {role.label}</DialogTitle>
          <DialogDescription>El rol vuelve a los permisos con los que se creó. Quienes lo tienen vuelven a iniciar sesión.</DialogDescription>
        </DialogHeader>
        <div className="flex min-h-0 flex-col gap-3.5 overflow-auto">
          <ChangesTable rows={rows} />
          {restoresSensitive && (
            <label className="flex min-h-11 cursor-pointer items-center gap-2.5 text-size-13 text-ink">
              <Checkbox checked={acknowledged} onCheckedChange={(next) => setAcknowledged(next === true)} />
              Entiendo que delego un permiso sensible
            </label>
          )}
          <ReasonField value={reason} onChange={setReason} />
          {restore.error && <Notice tone="danger" role="alert">{describeMutationFailure(restore.error)}</Notice>}
        </div>
        <DialogFooter>
          <Button type="button" variant="outline" className="min-h-11 md:min-h-8" disabled={restore.isPending} onClick={onClose}>Cancelar</Button>
          <Button
            type="button"
            variant="primary"
            className="min-h-11 md:min-h-8"
            loading={restore.isPending}
            disabled={reason.trim().length < MIN_REASON_LENGTH || (restoresSensitive && !acknowledged)}
            onClick={confirm}
          >
            Restaurar base
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
