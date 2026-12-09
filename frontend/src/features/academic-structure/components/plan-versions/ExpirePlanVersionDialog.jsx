import { useState } from 'react';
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
import { useExpireCurriculumPlan } from '@/features/academic-structure/hooks/useCurriculumPlans';
import {
  PLAN_VERSION_STEPS,
  buildExpirationRows,
  classifyPlanFailure,
  hasOtherOpenPlan,
  planLabel,
  validateExpirationDates,
  validateGraduationDeadline,
} from '@/features/academic-structure/lib/curriculumPlans';

const ACTION_BUTTON = 'min-h-11 md:min-h-8';

export function ExpirePlanVersionDialog({ programId, plan, plans, today, onClose, onRefresh }) {
  const expirePlan = useExpireCurriculumPlan(programId);
  const [step, setStep] = useState('changes');
  const [expiresOn, setExpiresOn] = useState(today);
  const [graduationDeadline, setGraduationDeadline] = useState('');
  const [touched, setTouched] = useState(false);
  const [failure, setFailure] = useState(null);
  const expiryError = validateExpirationDates({ plan, expiresOn, today });
  const deadlineError = validateGraduationDeadline({ deadline: graduationDeadline, expiresOn });
  const hasOtherCurrent = hasOtherOpenPlan(plans, plan, expiresOn || today);

  function goToConfirm() {
    setTouched(true);
    if (expiryError || deadlineError) return;
    setFailure(null);
    setStep('confirm');
  }

  async function confirm() {
    setFailure(null);
    try {
      await expirePlan.mutateAsync({ planId: plan.id, expiresOn, graduationDeadline });
      toast.success(`Se venció ${planLabel(plan)}.`);
      onClose();
    } catch (error) {
      setFailure(classifyPlanFailure(error, describeMutationFailure(error)));
    }
  }

  const changesStep = (
    <>
      <FormField id="expire-expires-on" label="Vence el" required error={touched ? expiryError : null} hint="Hoy o una fecha futura. Desde ese día no entran alumnos nuevos.">
        <Input
          id="expire-expires-on"
          type="date"
          value={expiresOn}
          min={today}
          onChange={(event) => setExpiresOn(event.target.value)}
          aria-invalid={touched && expiryError ? 'true' : undefined}
          aria-describedby={touched && expiryError ? 'expire-expires-on-error' : undefined}
        />
      </FormField>
      <FormField id="expire-deadline" label="Fecha límite de egreso (opcional)" error={touched ? deadlineError : null} hint="Sin fecha, sus alumnos siguen hasta egresar.">
        <Input
          id="expire-deadline"
          type="date"
          value={graduationDeadline}
          min={expiresOn || today}
          onChange={(event) => setGraduationDeadline(event.target.value)}
          aria-invalid={touched && deadlineError ? 'true' : undefined}
          aria-describedby={touched && deadlineError ? 'expire-deadline-error' : undefined}
        />
      </FormField>
    </>
  );

  const confirmStep = (
    <>
      {!hasOtherCurrent && (
        <Notice tone="warning" role="alert" title="No hay otra versión vigente ni programada.">
          Hasta activar una, no vas a poder abrir cohortes nuevas.
        </Notice>
      )}
      <ChangesTable rows={buildExpirationRows({ plan, expiresOn, graduationDeadline, hasOtherCurrent, today })} />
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
        <Button type="button" variant="outline" className={ACTION_BUTTON} disabled={expirePlan.isPending} onClick={() => setStep('changes')}>
          Volver
        </Button>
        <Button type="button" variant="destructive" className={ACTION_BUTTON} loading={expirePlan.isPending} onClick={confirm}>
          Vencer versión
        </Button>
      </>
    );

  return (
    <PlanVersionDialogShell
      title={step === 'changes' ? `Vencer ${planLabel(plan)}` : 'Confirmar vencimiento'}
      description={`Paso ${step === 'changes' ? 1 : 2} de 2`}
      busy={expirePlan.isPending}
      onClose={onClose}
      footer={footer}
    >
      <Stepper pasos={PLAN_VERSION_STEPS} pasoActual={step} />
      {step === 'changes' ? changesStep : confirmStep}
    </PlanVersionDialogShell>
  );
}
