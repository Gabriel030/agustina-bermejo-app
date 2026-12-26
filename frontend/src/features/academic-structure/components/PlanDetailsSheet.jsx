import { useState } from 'react';
import { Lock } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Notice } from '@/components/Notice';
import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { FormField } from '@/features/academic-structure/components/FormField';
import { useUpdateCurriculumPlan } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { useCanCorrectLockedPlan } from '@/features/academic-structure/hooks/useCanCorrectLockedPlan';
import { describeEnrolledStudentsNotice } from '@/features/academic-structure/lib/programSubjectEdit';
import { hasPlanChanges, planFormOf, planUpdateBody, validatePlanForm } from '@/features/academic-structure/lib/planDetailsEdit';

const NON_DIRECTOR_REASON = 'Solo un Director puede corregir un plan con alumnos matriculados.';
const SAVE_FAILED = 'No se pudo guardar el plan. Revisá los datos e intentá de nuevo.';

export function PlanDetailsSheet({ open, onClose, plan, programId }) {
  const updatePlan = useUpdateCurriculumPlan(programId);
  const canCorrect = useCanCorrectLockedPlan();
  const [form, setForm] = useState(() => planFormOf(plan));
  const [failure, setFailure] = useState(null);
  const locked = Boolean(plan.locked);
  const usesCredits = plan.usesCredits !== false;
  const errors = validatePlanForm({ form, usesCredits });
  const canSave = !locked && hasPlanChanges(plan, form) && Object.keys(errors).length === 0;

  function setField(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function handleSave() {
    setFailure(null);
    try {
      await updatePlan.mutateAsync({ planId: plan.id, ...planUpdateBody(form, usesCredits) });
      toast.success('Los datos del plan se actualizaron');
      onClose();
    } catch (error) {
      setFailure(DOMAIN_ERROR_MESSAGES[error?.code] ?? SAVE_FAILED);
    }
  }

  return (
    <Sheet open={open} onOpenChange={(value) => !value && onClose()}>
      <SheetContent className="flex flex-col gap-4 overflow-y-auto">
        <SheetHeader>
          <SheetTitle>Datos del plan</SheetTitle>
        </SheetHeader>

        {locked && (
          <div className="flex flex-col gap-2">
            <Notice tone="warning" icon={Lock} title={describeEnrolledStudentsNotice(plan.enrolledStudentCount)}>
              Los datos están en solo lectura.
            </Notice>
            {!canCorrect && <p className="text-size-12 text-ink-faint">{NON_DIRECTOR_REASON}</p>}
          </div>
        )}

        <FormField id="plan-name" label="Nombre" error={errors.name}>
          <Input id="plan-name" value={form.name} readOnly={locked} onChange={(event) => setField('name', event.target.value)} />
        </FormField>

        <div className="flex gap-3">
          <div className="flex-1">
            <FormField id="plan-valid-from" label="Rige desde" error={errors.validFrom}>
              <Input
                id="plan-valid-from"
                type="date"
                value={form.validFrom}
                readOnly={locked}
                onChange={(event) => setField('validFrom', event.target.value)}
              />
            </FormField>
          </div>
          <div className="flex-1">
            <FormField id="plan-graduation-deadline" label="Tope de egreso" optional error={errors.graduationDeadline}>
              <Input
                id="plan-graduation-deadline"
                type="date"
                value={form.graduationDeadline}
                readOnly={locked}
                onChange={(event) => setField('graduationDeadline', event.target.value)}
              />
            </FormField>
          </div>
        </div>

        <div className="flex gap-3">
          <div className="flex-1">
            <FormField id="plan-total-years" label="Duración (años)" error={errors.totalYears}>
              <Input
                id="plan-total-years"
                type="number"
                min={1}
                value={form.totalYears}
                readOnly={locked}
                onChange={(event) => setField('totalYears', event.target.value)}
              />
            </FormField>
          </div>
          <div className="flex-1">
            <FormField id="plan-total-hours" label="Horas totales" error={errors.totalHoursRequired}>
              <Input
                id="plan-total-hours"
                type="number"
                min={0}
                value={form.totalHoursRequired}
                readOnly={locked}
                onChange={(event) => setField('totalHoursRequired', event.target.value)}
              />
            </FormField>
          </div>
        </div>

        {usesCredits && (
          <FormField id="plan-total-credits" label="Créditos totales" error={errors.totalCreditsRequired}>
            <Input
              id="plan-total-credits"
              type="number"
              min={0}
              value={form.totalCreditsRequired}
              readOnly={locked}
              onChange={(event) => setField('totalCreditsRequired', event.target.value)}
            />
          </FormField>
        )}

        {failure && (
          <p role="alert" className="text-size-13 text-danger">
            {failure}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button variant="outline" onClick={onClose}>
            {locked ? 'Cerrar' : 'Cancelar'}
          </Button>
          {!locked && (
            <Button variant="primary" loading={updatePlan.isPending} disabled={!canSave} onClick={handleSave}>
              Guardar
            </Button>
          )}
        </div>
      </SheetContent>
    </Sheet>
  );
}
