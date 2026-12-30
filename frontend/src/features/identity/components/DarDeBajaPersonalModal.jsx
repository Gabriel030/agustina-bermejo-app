import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useWithdrawImpact } from '@/features/identity/hooks/useWithdrawImpact';
import { TEACHING_KIND_LABELS } from '@/features/permissions';

function plural(count, singular, pluralForm) {
  return `${count} ${count === 1 ? singular : pluralForm}`;
}

function WithdrawImpact({ impact, isError }) {
  if (isError) {
    return <Notice tone="warning">No pudimos revisar lo que tiene asignado. Podés dar la baja igual.</Notice>;
  }
  if (!impact) {
    return <p className="text-size-13 text-ink-faint">Revisando lo que tiene asignado…</p>;
  }
  const { teachingAssignmentCount, teachingAssignments, preceptorAssignmentCount } = impact;
  const hidden = teachingAssignmentCount - teachingAssignments.length;
  return (
    <>
      {teachingAssignmentCount > 0 && (
        <Notice tone="warning" title={`Tiene ${plural(teachingAssignmentCount, 'asignación docente vigente', 'asignaciones docentes vigentes')}.`}>
          La baja no las reasigna.
          <ul className="mt-1.5 flex flex-col gap-0.5">
            {teachingAssignments.map((assignment) => (
              <li key={`${assignment.kind}-${assignment.referenceId}`}>
                {TEACHING_KIND_LABELS[assignment.kind] ?? assignment.kind}: {assignment.label}
              </li>
            ))}
            {hidden > 0 && <li>y {hidden} más</li>}
          </ul>
        </Notice>
      )}
      {preceptorAssignmentCount > 0 && (
        <Notice tone="warning" title={`Tiene ${plural(preceptorAssignmentCount, 'preceptoría asignada', 'preceptorías asignadas')}.`}>
          Revisá que no queden sin preceptor.
        </Notice>
      )}
    </>
  );
}

export function DarDeBajaPersonalModal({ open, onClose, personId, nombre, onConfirmar, isPending }) {
  const { data: impact, isError, isFetching } = useWithdrawImpact({ personId, enabled: open });

  return (
    <Dialog open={open} onOpenChange={(o) => !o && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Dar de baja a {nombre}</DialogTitle>
          <DialogDescription>
            El miembro del personal pasará a estado inactivo. Podés reactivarlo más adelante.
          </DialogDescription>
        </DialogHeader>

        <WithdrawImpact impact={isFetching ? undefined : impact} isError={isError && !isFetching} />

        <DialogFooter>
          <Button variant="outline" onClick={onClose} disabled={isPending}>
            Cancelar
          </Button>
          <Button variant="destructive" onClick={onConfirmar} disabled={isPending || isFetching}>
            {isPending ? 'Dando de baja...' : 'Confirmar baja'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
