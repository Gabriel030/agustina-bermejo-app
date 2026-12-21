import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useReinstateEnrollment } from '@/features/attendance/hooks/useReinstatement';
import { REINSTATEMENT_REASON_MAX_LENGTH, validateReinstatementReason } from '@/features/attendance/lib/absenceTypes';

export function ReinstateDialog({ entry, sectionId, sectionLabel, onClose }) {
  const [reason, setReason] = useState('');
  const [touched, setTouched] = useState(false);
  const [submitError, setSubmitError] = useState(null);
  const [limitReached, setLimitReached] = useState(false);
  const reinstate = useReinstateEnrollment(sectionId);
  const reasonError = validateReinstatementReason(reason);

  async function submit() {
    setTouched(true);
    if (reasonError) return;
    setSubmitError(null);
    setLimitReached(false);
    try {
      await reinstate.mutateAsync({ enrollmentId: entry.enrollmentId, reason: reason.trim() });
      toast.success(`${entry.studentName} fue reincorporado`);
      onClose();
    } catch (error) {
      setLimitReached(error?.code === 'REINSTATEMENT_LIMIT_REACHED');
      setSubmitError(describeError(error, { fallback: 'No pudimos reincorporar al alumno. Probá de nuevo.' }).message);
    }
  }

  return (
    <Dialog open onOpenChange={(open) => !open && !reinstate.isPending && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Reincorporar a {entry.studentName}</DialogTitle>
          <DialogDescription>
            Deja de figurar como libre{sectionLabel ? ` en ${sectionLabel}` : ''}. Sus inasistencias y su historial no se modifican. Cuenta para el tope de reincorporaciones del ciclo.
          </DialogDescription>
        </DialogHeader>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="reinstate-reason">Motivo de la reincorporación</Label>
          <Textarea
            id="reinstate-reason"
            value={reason}
            placeholder="Contá por qué se reincorpora (obligatorio)"
            aria-invalid={touched && reasonError ? 'true' : undefined}
            aria-describedby={touched && reasonError ? 'reinstate-reason-error' : undefined}
            onChange={(event) => setReason(event.target.value)}
          />
          <div className="flex justify-between gap-2">
            <FieldError id="reinstate-reason-error">{touched ? reasonError : null}</FieldError>
            <span className={`ml-auto text-size-12 tabular-nums ${reason.length > REINSTATEMENT_REASON_MAX_LENGTH ? 'text-danger' : 'text-ink-faint'}`} aria-live="polite">
              {reason.length} / {REINSTATEMENT_REASON_MAX_LENGTH}
            </span>
          </div>
        </div>
        {submitError && (
          <Notice tone="danger" role="alert" title={limitReached ? 'Alcanzó el tope de reincorporaciones' : undefined} className="font-semibold">
            {submitError}
          </Notice>
        )}
        <DialogFooter>
          <Button variant="outline" disabled={reinstate.isPending} onClick={onClose}>
            Cancelar
          </Button>
          <Button variant="primary" loading={reinstate.isPending} disabled={limitReached} onClick={submit}>
            Reincorporar
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
