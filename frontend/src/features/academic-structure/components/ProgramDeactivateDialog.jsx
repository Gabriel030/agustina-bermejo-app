import { useState } from 'react';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Notice } from '@/components/Notice';
import { toast } from '@/components/ui/toast-store';
import { useDeactivateProgram } from '@/features/academic-structure/hooks/usePrograms';
import { REASON_MAX_LENGTH, REASON_MIN_LENGTH, isReasonValid } from '@/features/academic-structure/lib/planCorrection';

const STUDENTS_ENROLLED_CODE = 'PROGRAM_HAS_ENROLLED_STUDENTS';
const GENERIC_FAILURE = 'No se pudo cambiar el estado de la carrera.';

export function ProgramDeactivateDialog({ open, programId, onOpenChange, onDeactivated }) {
  const deactivateProgram = useDeactivateProgram();
  const [reason, setReason] = useState('');
  const [needsReason, setNeedsReason] = useState(false);

  function handleOpenChange(next) {
    if (!next) {
      setReason('');
      setNeedsReason(false);
    }
    onOpenChange(next);
  }

  async function handleConfirm() {
    try {
      await deactivateProgram.mutateAsync({ id: programId, reason: needsReason ? reason.trim() : undefined });
      handleOpenChange(false);
      onDeactivated();
    } catch (error) {
      if (error?.code === STUDENTS_ENROLLED_CODE) {
        setNeedsReason(true);
        return;
      }
      toast.error(GENERIC_FAILURE);
    }
  }

  return (
    <ConfirmActionDialog
      open={open}
      onOpenChange={handleOpenChange}
      title="Desactivar carrera"
      description="La carrera va a quedar inactiva. Podés volver a activarla más adelante."
      confirmLabel="Desactivar"
      pending={deactivateProgram.isPending}
      confirmDisabled={needsReason && !isReasonValid(reason)}
      onConfirm={handleConfirm}
    >
      {needsReason && (
        <div className="flex flex-col gap-1.5">
          <Notice tone="warning">La carrera tiene alumnos cursando. Para desactivarla tenés que dejar el motivo.</Notice>
          <Label htmlFor="program-deactivate-reason">Motivo (obligatorio)</Label>
          <Textarea
            id="program-deactivate-reason"
            rows={3}
            maxLength={REASON_MAX_LENGTH}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
          />
          <div className="flex justify-between text-size-12 text-ink-faint">
            <span>Mínimo {REASON_MIN_LENGTH} caracteres. Queda registrado en la auditoría.</span>
            <span>
              {reason.length}/{REASON_MAX_LENGTH}
            </span>
          </div>
        </div>
      )}
    </ConfirmActionDialog>
  );
}
