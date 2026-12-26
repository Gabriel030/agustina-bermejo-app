import { useState } from 'react';
import { Lock } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Notice } from '@/components/Notice';
import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import { useElectiveGroups, useProgramElectiveGroups, useUpdateProgramSubject } from '@/features/academic-structure/hooks/usePrograms';
import { PlanCorrectionDialog } from '@/features/academic-structure/components/PlanCorrectionDialog';
import { useCanCorrectLockedPlan } from '@/features/academic-structure/hooks/useCanCorrectLockedPlan';
import {
  TERM_OPTIONS,
  changedSubjectBody,
  describeEnrolledStudentsNotice,
  hasSubjectChanges,
  subjectFormOf,
  validateSubjectForm,
} from '@/features/academic-structure/lib/programSubjectEdit';

const NON_DIRECTOR_REASON = 'Solo un Director puede corregir un plan con alumnos matriculados.';
const SAVE_FAILED = 'No se pudo guardar la materia. Revisá los datos e intentá de nuevo.';

function saveErrorMessage(error) {
  return DOMAIN_ERROR_MESSAGES[error?.code] ?? SAVE_FAILED;
}

function useGroupOptions(programId) {
  const { data: groups } = useElectiveGroups();
  const { data: assigned } = useProgramElectiveGroups(programId);
  const names = new Map((groups ?? []).map((group) => [group.id, group.name]));
  const options = (assigned ?? []).map((group) => ({
    value: String(group.electiveGroupId),
    label: names.get(group.electiveGroupId) ?? `Grupo ${group.electiveGroupId}`,
  }));
  return [{ value: '', label: 'Sin grupo' }, ...options];
}

function LockedNotice({ plan, canCorrect }) {
  return (
    <div className="flex flex-col gap-2">
      <Notice tone="warning" icon={Lock} title={describeEnrolledStudentsNotice(plan.enrolledStudentCount)}>
        {canCorrect ? 'Cada cambio pasa por una revisión de impacto antes de aplicarse.' : 'Los datos están en solo lectura.'}
      </Notice>
      {!canCorrect && <p className="text-size-12 text-ink-faint">{NON_DIRECTOR_REASON}</p>}
    </div>
  );
}

export function ProgramSubjectSheet({ open, onClose, programSubject, programId, plan, totalYears, usesCredits = true }) {
  const updateSubject = useUpdateProgramSubject();
  const canCorrect = useCanCorrectLockedPlan();
  const groupOptions = useGroupOptions(programId);
  const [form, setForm] = useState(() => subjectFormOf(programSubject));
  const [failure, setFailure] = useState(null);
  const [correcting, setCorrecting] = useState(false);
  const locked = Boolean(plan?.locked);
  const readOnly = locked && !canCorrect;
  const errors = validateSubjectForm({ programSubject, form, totalYears, usesCredits });
  const hasErrors = Object.keys(errors).length > 0;
  const canSave = hasSubjectChanges(programSubject, form) && !hasErrors;
  const hasYearAndTerm = programSubject.category !== 'ADDITIONAL_MANDATORY';
  const isElective = programSubject.category === 'ELECTIVE';

  function setField(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function handleSave() {
    setFailure(null);
    try {
      await updateSubject.mutateAsync({ id: programSubject.id, ...changedSubjectBody(programSubject, form) });
      toast.success(`${programSubject.subjectName} se actualizó`);
      onClose();
    } catch (error) {
      setFailure(saveErrorMessage(error));
    }
  }

  return (
    <Sheet open={open} onOpenChange={(value) => !value && onClose()}>
      <SheetContent className="flex flex-col gap-4 overflow-y-auto">
        <SheetHeader>
          <SheetTitle>{programSubject.subjectName}</SheetTitle>
        </SheetHeader>

        {locked && <LockedNotice plan={plan} canCorrect={canCorrect} />}

        {hasYearAndTerm && (
          <div className="flex gap-3">
            <div className="flex-1">
              <FormField id="subject-year" label="Año" error={errors.curricularYear}>
                <Input
                  id="subject-year"
                  type="number"
                  min={1}
                  max={totalYears ?? 10}
                  value={form.curricularYear}
                  readOnly={readOnly}
                  onChange={(event) => setField('curricularYear', event.target.value)}
                />
              </FormField>
            </div>
            <div className="flex-1">
              <SelectField
                id="subject-term"
                label="Cuatrimestre"
                value={form.curricularTerm}
                disabled={readOnly}
                onChange={(value) => setField('curricularTerm', value)}
                options={TERM_OPTIONS}
              />
            </div>
          </div>
        )}

        <div className="flex gap-3">
          {usesCredits && (
            <div className="flex-1">
              <FormField id="subject-credits" label="Créditos" error={errors.credits}>
                <Input
                  id="subject-credits"
                  type="number"
                  min={0}
                  value={form.credits}
                  readOnly={readOnly}
                  onChange={(event) => setField('credits', event.target.value)}
                />
              </FormField>
            </div>
          )}
          <div className="flex-1">
            <FormField id="subject-order" label="Orden" error={errors.sortOrder}>
              <Input
                id="subject-order"
                type="number"
                min={0}
                value={form.sortOrder}
                readOnly={readOnly}
                onChange={(event) => setField('sortOrder', event.target.value)}
              />
            </FormField>
          </div>
        </div>

        {isElective && (
          <SelectField
            id="subject-elective-group"
            label="Grupo electivo"
            value={form.electiveGroupId}
            disabled={readOnly}
            onChange={(value) => setField('electiveGroupId', value)}
            options={groupOptions}
          />
        )}

        {failure && (
          <p role="alert" className="text-size-13 text-danger">
            {failure}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button variant="outline" onClick={onClose}>
            {readOnly ? 'Cerrar' : 'Cancelar'}
          </Button>
          {!locked && (
            <Button variant="primary" loading={updateSubject.isPending} disabled={!canSave} onClick={handleSave}>
              Guardar
            </Button>
          )}
          {locked && canCorrect && (
            <Button variant="primary" disabled={!canSave} onClick={() => setCorrecting(true)}>
              Revisar impacto
            </Button>
          )}
        </div>
        {correcting && (
          <PlanCorrectionDialog
            open
            onClose={() => setCorrecting(false)}
            planId={plan.id}
            correction={{ type: 'UPDATE_SUBJECT', targetId: programSubject.id, subjectChange: changedSubjectBody(programSubject, form) }}
            title={`Modificar ${programSubject.subjectName}`}
            context={`${programSubject.subjectName} · ${plan.name}.`}
          />
        )}
      </SheetContent>
    </Sheet>
  );
}
