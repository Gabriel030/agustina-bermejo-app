import { useState } from 'react';
import { Info } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { FormField } from '@/features/academic-structure/components/FormField';
import { PlanFailureNotice } from '@/features/academic-structure/components/plan-versions/PlanFailureNotice';
import { PlanVersionDialogShell } from '@/features/academic-structure/components/plan-versions/PlanVersionDialogShell';
import { useActivateCurriculumPlan } from '@/features/academic-structure/hooks/useCurriculumPlans';
import {
  PLAN_VERSION_STEPS,
  buildActivationRows,
  classifyPlanFailure,
  planLabel,
  previousPlanForActivation,
  suggestedPreviousExpiry,
  validateActivationDates,
  validateGraduationDeadline,
} from '@/features/academic-structure/lib/curriculumPlans';
import { formatDate } from '@/lib/billing';

const ACTION_BUTTON = 'min-h-11 md:min-h-8';

export function ActivatePlanVersionDialog({ programId, plan, plans, today, onClose, onRefresh }) {
  const activatePlan = useActivateCurriculumPlan(programId);
  const previous = previousPlanForActivation(plans, plan);
  const [step, setStep] = useState('changes');
  const [previousExpiresOn, setPreviousExpiresOn] = useState(suggestedPreviousExpiry(plan));
  const [previousGraduationDeadline, setPreviousGraduationDeadline] = useState('');
  const [touched, setTouched] = useState(false);
  const [failure, setFailure] = useState(null);
  const expiryError = validateActivationDates({ plan, previous, previousExpiresOn });
  const deadlineError = validateGraduationDeadline({ deadline: previousGraduationDeadline, expiresOn: previousExpiresOn });

  function goToConfirm() {
    setTouched(true);
    if (expiryError || deadlineError) return;
    setFailure(null);
    setStep('confirm');
  }

  async function confirm() {
    setFailure(null);
    try {
      await activatePlan.mutateAsync({
        planId: plan.id,
        previousExpiresOn: previous ? previousExpiresOn : null,
        previousGraduationDeadline: previous ? previousGraduationDeadline : null,
      });
      toast.success(`Se activó ${planLabel(plan)}.`);
      onClose();
    } catch (error) {
      setFailure(classifyPlanFailure(error, describeMutationFailure(error)));
    }
  }

  const changesStep = (
    <>
      <Notice tone="accent" className="flex items-start gap-2">
        <Info className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
        <span>
          Empieza el <b className="tabular-nums">{formatDate(plan.validFrom)}</b>. Lo define la versión; para cambiarlo, editala antes de activar.
        </span>
      </Notice>
      {previous ? (
        <>
          <FormField
            id="activate-previous-expires"
            label={`La versión vigente (${planLabel(previous)}) vence el`}
            error={touched ? expiryError : null}
            hint="Propuesto: el día previo al inicio. Así no queda un hueco de ingreso."
          >
            <Input
              id="activate-previous-expires"
              type="date"
              value={previousExpiresOn}
              min={previous.validFrom}
              max={suggestedPreviousExpiry(plan)}
              onChange={(event) => setPreviousExpiresOn(event.target.value)}
              aria-invalid={touched && expiryError ? 'true' : undefined}
              aria-describedby={touched && expiryError ? 'activate-previous-expires-error' : undefined}
            />
          </FormField>
          <FormField
            id="activate-previous-deadline"
            label={`Fecha límite de egreso de v${previous.versionNumber}`}
            optional
            error={touched ? deadlineError : null}
            hint="Sin fecha, sus alumnos siguen hasta egresar."
          >
            <Input
              id="activate-previous-deadline"
              type="date"
              value={previousGraduationDeadline}
              min={previousExpiresOn || previous.validFrom}
              onChange={(event) => setPreviousGraduationDeadline(event.target.value)}
              aria-invalid={touched && deadlineError ? 'true' : undefined}
              aria-describedby={touched && deadlineError ? 'activate-previous-deadline-error' : undefined}
            />
          </FormField>
        </>
      ) : (
        <Notice tone="neutral">No hay una versión vigente para vencer.</Notice>
      )}
    </>
  );

  const confirmStep = (
    <>
      <ChangesTable rows={buildActivationRows({ plan, previous, previousExpiresOn, previousGraduationDeadline, today })} />
      <PlanFailureNotice failure={failure} onRefresh={onRefresh} />
    </>
  );

  const footer =
    step === 'changes' ? (
      <>
        <Button type="button" variant="outline" className={ACTION_BUTTON} onClick={onClose}>
          Cancelar
        </Button>
        <Button type="button" variant="primary" className={ACTION_BUTTON} onClick={goToConfirm}>
          Continuar
        </Button>
      </>
    ) : (
      <>
        <Button type="button" variant="outline" className={ACTION_BUTTON} disabled={activatePlan.isPending} onClick={() => setStep('changes')}>
          Volver
        </Button>
        <Button type="button" variant="primary" className={ACTION_BUTTON} loading={activatePlan.isPending} onClick={confirm}>
          Activar versión
        </Button>
      </>
    );

  return (
    <PlanVersionDialogShell
      title={step === 'changes' ? `Activar ${planLabel(plan)}` : 'Confirmar activación'}
      description={`Paso ${step === 'changes' ? 1 : 2} de 2`}
      busy={activatePlan.isPending}
      onClose={onClose}
      footer={footer}
    >
      <Stepper pasos={PLAN_VERSION_STEPS} pasoActual={step} />
      {step === 'changes' ? changesStep : confirmStep}
    </PlanVersionDialogShell>
  );
}
