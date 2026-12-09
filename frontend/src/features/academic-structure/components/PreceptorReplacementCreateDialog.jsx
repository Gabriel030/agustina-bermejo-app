import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import { ReplacementAssignmentsPicker } from '@/features/academic-structure/components/ReplacementAssignmentsPicker';
import { PlanVersionDialogShell } from '@/features/academic-structure/components/plan-versions/PlanVersionDialogShell';
import {
  useCreatePreceptorReplacement,
  usePreceptorHolderAssignments,
} from '@/features/academic-structure/hooks/usePreceptorReplacements';
import { usePreceptorReplacementDraft } from '@/features/academic-structure/hooks/usePreceptorReplacementDraft';
import { preceptorFullName } from '@/features/academic-structure/lib/preceptorCoverage';
import {
  REPLACEMENT_FORM_STEPS,
  assignmentGroups,
  draftIssues,
  firstDraftIssue,
  replacementChangeRows,
  replacementCreatedMessage,
  replacementRequestFrom,
  serverFailureField,
  visibleDraftIssues,
} from '@/features/academic-structure/lib/preceptorReplacementForm';
import { CLOSE_TOAST_OPTIONS, todayIso } from '@/features/academic-structure/lib/preceptorReplacement';
import { usePreceptors } from '@/hooks/usePreceptors';

const ACTION_BUTTON = 'min-h-11 md:min-h-8';
const REASON_ID = 'replacement-create-reason';
const CHANGES_DESCRIPTION = 'Para un titular activo que se ausenta.';
const CONFIRM_DESCRIPTION = 'Revisá la comparación antes de confirmar';
const CONFLICT_ID = 'replacement-create-conflict';
const CONFLICT_CODE = 'PRECEPTOR_COVERAGE_REPLACEMENT_ALREADY_ASSIGNED';

function preceptorOptions(preceptors, loading) {
  return [
    { value: '', label: loading ? 'Cargando preceptores…' : 'Elegí un preceptor' },
    ...preceptors.map((preceptor) => ({ value: String(preceptor.id), label: `${preceptorFullName(preceptor)} · activo/a` })),
  ];
}

function ReplacementConflictNotice({ replacementName }) {
  return (
    <div id={CONFLICT_ID}>
      <Notice tone="danger" role="alert" title={`${replacementName} ya tiene asignada una de las comisiones elegidas.`}>
        No se creó el reemplazo. Quitala de la lista o elegí otro reemplazante.
      </Notice>
    </div>
  );
}

function PeriodFields({ draft, today, errors, onChange }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      <FormField id="replacement-starts-on" label="Fecha de inicio" required error={errors.startsOn}>
        <Input
          id="replacement-starts-on"
          type="date"
          min={today}
          value={draft.startsOn}
          onChange={(event) => onChange('startsOn', event.target.value)}
          aria-invalid={errors.startsOn ? 'true' : undefined}
          aria-describedby={errors.startsOn ? 'replacement-starts-on-error' : undefined}
        />
      </FormField>
      <FormField
        id="replacement-ends-on"
        label="Fecha de fin"
        required
        error={errors.endsOn}
        helpLabel="Ayuda de la fecha de fin"
        help="Obligatoria. El reemplazo temporal no tiene tope de duración."
      >
        <Input
          id="replacement-ends-on"
          type="date"
          min={draft.startsOn || today}
          value={draft.endsOn}
          onChange={(event) => onChange('endsOn', event.target.value)}
          aria-invalid={errors.endsOn ? 'true' : undefined}
          aria-describedby={errors.endsOn ? 'replacement-ends-on-error' : undefined}
        />
      </FormField>
    </div>
  );
}

function AssignmentsSection({ draft, assignments, errors, onToggle }) {
  if (!draft.holderPersonId) return null;
  if (assignments.isLoading) return <p className="text-size-13 text-ink-soft">Cargando las comisiones del titular…</p>;
  if (assignments.isError) {
    return (
      <Notice tone="danger" role="alert">
        {assignments.errorMessage}
      </Notice>
    );
  }
  return (
    <ReplacementAssignmentsPicker
      groups={assignmentGroups(assignments.data)}
      selectedKeys={draft.assignmentKeys}
      error={errors.assignmentKeys}
      onToggle={onToggle}
    />
  );
}

export function PreceptorReplacementCreateDialog({ onClose }) {
  const [step, setStep] = useState('changes');
  const [serverFailure, setServerFailure] = useState(null);
  const [conflict, setConflict] = useState(false);
  const { draft, touched, changeField, toggleAssignment } = usePreceptorReplacementDraft();
  const preceptorsQuery = usePreceptors();
  const assignmentsQuery = usePreceptorHolderAssignments(draft.holderPersonId ? Number(draft.holderPersonId) : null);
  const createReplacement = useCreatePreceptorReplacement();
  const today = todayIso();
  const preceptors = preceptorsQuery.data ?? [];
  const replacementCandidates = preceptors.filter((preceptor) => String(preceptor.id) !== draft.holderPersonId);
  const holderPreceptor = preceptors.find((preceptor) => String(preceptor.id) === draft.holderPersonId);
  const replacementPreceptor = preceptors.find((preceptor) => String(preceptor.id) === draft.replacementPersonId);

  const issues = draftIssues(draft, { today, holderAssignments: assignmentsQuery.data });
  const reason = assignmentsQuery.isLoading
    ? 'Esperá a que carguen las comisiones del titular.'
    : assignmentsQuery.isError
      ? 'No pudimos cargar las comisiones del titular.'
      : firstDraftIssue(issues);
  const serverField = serverFailure?.field ?? null;
  const errors = {
    ...visibleDraftIssues(issues, touched),
    ...(serverField ? { [serverField]: serverFailure.message } : {}),
  };
  const serverNotice = serverFailure && !serverField ? serverFailure.message : null;
  const stepNumber = step === 'changes' ? 1 : 2;
  const stepLabel = REPLACEMENT_FORM_STEPS.find((item) => item.key === step).label;

  function changeDraft(field, value) {
    setServerFailure(null);
    changeField(field, value);
  }

  function goToStep(nextStep) {
    setConflict(false);
    setServerFailure(null);
    setStep(nextStep);
  }

  function toggleDraftAssignment(key) {
    setServerFailure(null);
    toggleAssignment(key);
  }

  async function confirm() {
    setServerFailure(null);
    try {
      const coverage = await createReplacement.mutateAsync(replacementRequestFrom(draft));
      toast.success(replacementCreatedMessage(coverage), CLOSE_TOAST_OPTIONS);
      onClose();
    } catch (failure) {
      if (failure?.code === CONFLICT_CODE) {
        setConflict(true);
        return;
      }
      setServerFailure({ message: describeMutationFailure(failure), field: serverFailureField(failure?.code) });
      setStep('changes');
    }
  }

  const assignments = {
    isLoading: assignmentsQuery.isLoading,
    isError: assignmentsQuery.isError,
    errorMessage: assignmentsQuery.isError ? describeMutationFailure(assignmentsQuery.error) : null,
    data: assignmentsQuery.data,
  };

  const changesStep = (
    <div className="flex flex-col gap-4">
      {serverNotice && (
        <Notice tone="danger" role="alert">
          {serverNotice}
        </Notice>
      )}
      {preceptorsQuery.isError && (
        <Notice tone="danger" role="alert">
          No pudimos cargar los preceptores.
        </Notice>
      )}
      <SelectField
        id="replacement-holder"
        label="Titular activo"
        required
        helpLabel="Ayuda del titular"
        help="El titular conserva su acceso durante el reemplazo."
        error={errors.holderPersonId}
        value={draft.holderPersonId}
        options={preceptorOptions(preceptors, preceptorsQuery.isLoading)}
        disabled={preceptorsQuery.isLoading || preceptorsQuery.isError || createReplacement.isPending}
        onChange={(value) => changeDraft('holderPersonId', value)}
      />
      <AssignmentsSection draft={draft} assignments={assignments} errors={errors} onToggle={toggleDraftAssignment} />
      <div className="flex flex-col gap-1.5">
        <SelectField
          id="replacement-replacement"
          label="Reemplazante"
          required
          error={errors.replacementPersonId}
          value={draft.replacementPersonId}
          options={preceptorOptions(replacementCandidates, preceptorsQuery.isLoading)}
          disabled={preceptorsQuery.isLoading || preceptorsQuery.isError || createReplacement.isPending}
          onChange={(value) => changeDraft('replacementPersonId', value)}
        />
        <p className="text-size-12 text-ink-faint">Ve lo mismo que el titular en esas comisiones.</p>
      </div>
      <PeriodFields draft={draft} today={today} errors={errors} onChange={changeDraft} />
    </div>
  );

  const confirmStep = (
    <div className="flex flex-col gap-4" aria-describedby={conflict ? CONFLICT_ID : undefined}>
      {conflict && <ReplacementConflictNotice replacementName={replacementPreceptor ? preceptorFullName(replacementPreceptor) : ''} />}
      <ChangesTable
        rows={replacementChangeRows({
          holderName: holderPreceptor ? preceptorFullName(holderPreceptor) : '',
          replacementName: replacementPreceptor ? preceptorFullName(replacementPreceptor) : '',
          holderAssignments: assignmentsQuery.data,
          draft,
          today,
        })}
      />
    </div>
  );

  const footer =
    step === 'changes' ? (
      <>
        {reason && (
          <p id={REASON_ID} className="w-full text-right text-size-12 font-semibold text-danger-ink">
            {reason}
          </p>
        )}
        <Button type="button" variant="outline" className={ACTION_BUTTON} onClick={onClose}>
          Cancelar
        </Button>
        <Button
          type="button"
          variant="primary"
          className={ACTION_BUTTON}
          disabled={Boolean(reason)}
          aria-describedby={reason ? REASON_ID : undefined}
          onClick={() => goToStep('confirm')}
        >
          Revisar cambios
        </Button>
      </>
    ) : (
      <>
        <Button type="button" variant="outline" className={ACTION_BUTTON} onClick={onClose}>
          Cancelar
        </Button>
        <Button type="button" variant="outline" className={ACTION_BUTTON} disabled={createReplacement.isPending} onClick={() => goToStep('changes')}>
          Volver
        </Button>
        {!conflict && (
          <Button type="button" variant="primary" className={ACTION_BUTTON} loading={createReplacement.isPending} onClick={confirm}>
            Crear reemplazo
          </Button>
        )}
      </>
    );

  return (
    <PlanVersionDialogShell
      title="Nuevo reemplazo"
      description={step === 'changes' ? CHANGES_DESCRIPTION : CONFIRM_DESCRIPTION}
      busy={createReplacement.isPending}
      onClose={onClose}
      footer={footer}
    >
      <div className="flex flex-col gap-1.5">
        <p className="text-size-12 font-semibold text-ink-soft">
          Paso {stepNumber} de 2 · {stepLabel}
        </p>
        <Stepper pasos={REPLACEMENT_FORM_STEPS} pasoActual={step} />
      </div>
      {step === 'changes' ? changesStep : confirmStep}
    </PlanVersionDialogShell>
  );
}
