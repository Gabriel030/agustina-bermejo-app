import { useState } from 'react';
import { AlertTriangle, Info } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Notice } from '@/components/Notice';
import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { usePlanCorrectionPreview, useConfirmPlanCorrection } from '@/features/academic-structure/hooks/usePlanCorrections';
import {
  REASON_MAX_LENGTH,
  REASON_MIN_LENGTH,
  affectedCohortCount,
  affectedStudentCount,
  impactRows,
  isReasonValid,
  warnsAboutFailures,
} from '@/features/academic-structure/lib/planCorrection';
import { pluralize } from '@/features/academic-structure/lib/prerequisiteLabels';

const STALE_FINGERPRINT_CODE = 'PLAN_CORRECTION_STALE_PREVIEW';
const GENERIC_FAILURE = 'No se pudo completar la corrección. Intentá de nuevo.';

function failureMessage(error) {
  return DOMAIN_ERROR_MESSAGES[error?.code] ?? GENERIC_FAILURE;
}

function StepIndicator({ step }) {
  const current = 'rounded-full border border-primary bg-accent-soft px-2.5 py-1 text-ink';
  const idle = 'rounded-full border border-border px-2.5 py-1';
  return (
    <ol className="flex gap-2 text-size-13 text-ink-faint" aria-label="Pasos">
      <li className={step === 1 ? current : idle} aria-current={step === 1 ? 'step' : undefined}>
        1 Cambios
      </li>
      <li className={step === 2 ? current : idle} aria-current={step === 2 ? 'step' : undefined}>
        2 Confirmar
      </li>
    </ol>
  );
}

function ImpactList({ preview }) {
  return (
    <dl className="flex flex-col divide-y divide-border text-size-13">
      {impactRows(preview).map((row) => (
        <div key={row.key} className="flex items-center justify-between gap-3 py-2">
          <dt className="text-ink">{row.label}</dt>
          <dd className="font-semibold tabular-nums text-ink">{row.count}</dd>
        </div>
      ))}
    </dl>
  );
}

function ConsequencesNotice({ preview }) {
  const students = affectedStudentCount(preview);
  const cohorts = affectedCohortCount(preview);
  return (
    <Notice tone="accent" icon={Info} title="Al confirmar:">
      <ul className="ml-4 list-disc">
        <li>
          Se avisará a {students} {pluralize(students, 'alumno', 'alumnos')} y a los Preceptores de {cohorts}{' '}
          {pluralize(cohorts, 'cohorte afectada', 'cohortes afectadas')}. Los avisos no se pueden retirar.
        </li>
        <li>Si el plan tiene un mapeo publicado con otro plan, queda desactualizado: habrá que armar una versión nueva.</li>
        <li>La corrección queda en el historial del plan.</li>
      </ul>
    </Notice>
  );
}

function ReasonStep({ reason, onReason, onCancel, onNext, pending, failure }) {
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="plan-correction-reason">Motivo (obligatorio)</Label>
        <Textarea
          id="plan-correction-reason"
          rows={3}
          maxLength={REASON_MAX_LENGTH}
          value={reason}
          onChange={(event) => onReason(event.target.value)}
        />
        <div className="flex justify-between text-size-12 text-ink-faint">
          <span>Mínimo {REASON_MIN_LENGTH} caracteres. Queda en el historial del plan.</span>
          <span>
            {reason.length}/{REASON_MAX_LENGTH}
          </span>
        </div>
      </div>
      {failure && (
        <p role="alert" className="text-size-13 text-danger">
          {failure}
        </p>
      )}
      <div className="flex justify-end gap-2">
        <Button variant="outline" className="min-h-11" onClick={onCancel}>
          Cancelar
        </Button>
        <Button variant="primary" className="min-h-11" loading={pending} disabled={!isReasonValid(reason)} onClick={onNext}>
          Revisar impacto
        </Button>
      </div>
    </div>
  );
}

function ConfirmStep({ preview, stale, failure, pending, onBack, onConfirm }) {
  const failing = preview.nowFailing.count;
  const broken = preview.graduationBroken.count;
  return (
    <div className="flex flex-col gap-4">
      {stale && (
        <Notice tone="danger" icon={AlertTriangle} role="alert" title="El plan cambió mientras lo revisabas.">
          <span>Volvé al paso 1 para revisar el impacto de nuevo.</span>
        </Notice>
      )}
      {warnsAboutFailures(preview) && (
        <Notice tone="danger" icon={AlertTriangle} title={`${failing} ${pluralize(failing, 'alumno pasa', 'alumnos pasan')} a incumplir (${broken} con egreso pendiente roto).`}>
          <span>Si el cambio es grande, considerá un pase con resolución.</span>
        </Notice>
      )}
      <ImpactList preview={preview} />
      <ConsequencesNotice preview={preview} />
      {failure && !stale && (
        <p role="alert" className="text-size-13 text-danger">
          {failure}
        </p>
      )}
      <div className="flex justify-end gap-2">
        <Button variant="outline" className="min-h-11" disabled={pending} onClick={onBack}>
          Volver
        </Button>
        <Button variant="primary" className="min-h-11" loading={pending} disabled={stale} onClick={onConfirm}>
          Confirmar y avisar
        </Button>
      </div>
    </div>
  );
}

export function PlanCorrectionDialog({ open, onClose, planId, correction, title, context }) {
  const previewMutation = usePlanCorrectionPreview(planId);
  const confirmMutation = useConfirmPlanCorrection(planId);
  const [step, setStep] = useState(1);
  const [reason, setReason] = useState('');
  const [preview, setPreview] = useState(null);
  const [stale, setStale] = useState(false);
  const [failure, setFailure] = useState(null);

  function requestBody() {
    return { ...correction, reason: reason.trim() };
  }

  async function reviewImpact() {
    setFailure(null);
    try {
      const result = await previewMutation.mutateAsync(requestBody());
      setPreview(result);
      setStale(false);
      setStep(2);
    } catch (error) {
      setFailure(failureMessage(error));
    }
  }

  async function confirm() {
    setFailure(null);
    try {
      await confirmMutation.mutateAsync({ ...requestBody(), fingerprint: preview.fingerprint });
      toast.success('La corrección quedó aplicada y registrada en el historial');
      onClose();
    } catch (error) {
      setStale(error?.code === STALE_FINGERPRINT_CODE);
      setFailure(failureMessage(error));
    }
  }

  function backToChanges() {
    setStale(false);
    setFailure(null);
    setStep(1);
  }

  const hardens = preview?.hardens;

  return (
    <Dialog open={open} onOpenChange={(value) => !value && !confirmMutation.isPending && onClose()}>
      <DialogContent className="max-h-[92vh] overflow-y-auto sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>
            {context}
            {hardens === undefined ? '' : hardens ? ' Esta corrección endurece el plan.' : ' Esta corrección afloja el plan.'} Rige desde ahora, solo
            para inscripciones nuevas. No cambia notas, cursadas ni mesas ya rendidas.
          </DialogDescription>
        </DialogHeader>
        <StepIndicator step={step} />
        {step === 1 && (
          <ReasonStep
            reason={reason}
            onReason={setReason}
            onCancel={onClose}
            onNext={reviewImpact}
            pending={previewMutation.isPending}
            failure={failure}
          />
        )}
        {step === 2 && preview && (
          <ConfirmStep
            preview={preview}
            stale={stale}
            failure={failure}
            pending={confirmMutation.isPending}
            onBack={backToChanges}
            onConfirm={confirm}
          />
        )}
      </DialogContent>
    </Dialog>
  );
}
