import { useReducer } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, ArrowRight, CheckCircle2, XCircle, Clock, Send, PowerOff } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { Stepper } from '@/components/Stepper';
import { GradePublicationCircuitField } from '../components/GradePublicationCircuitField';
import { useCanChangeGradeCircuit } from '../hooks/useCanChangeGradeCircuit';
import { FormField } from '@/features/academic-structure/components/FormField';
import { SubjectOptionsFields } from '@/features/academic-structure/components/SubjectOptionsFields';
import { SubjectGraduationImpactPreview } from '@/features/academic-structure/components/SubjectGraduationImpactPreview';
import { RejectionReasonNotice } from '@/features/academic-structure/components/RejectionReasonNotice';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { useAuth } from '@/context/AuthContext';
import { SubjectDebtBlockFields } from '@/features/academic-structure/components/SubjectDebtBlockFields';
import { useMyModules } from '@/hooks/useMyModules';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import SubjectLifecycleAction from '@/features/academic-structure/components/SubjectLifecycleAction';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { ChoiceChip } from '@/components/ChoiceChip';
import {
  EvaluationFields,
  GradeRoundingSettings,
  PERIOD_TYPE_OPTIONS,
  defaultEvaluation,
  evaluationFromScheme,
  evaluationSchemePayload,
  findMatchingScheme,
  isEvaluationValid,
  useCanConfigureGradeRounding,
  useCrearEsquema,
  useEvaluationSchemes,
} from '@/features/evaluation';
import {
  useSubject,
  useCreateSubject,
  useUpdateSubject,
  useSubmitForApproval,
  useSubjectGraduationImpact,
} from '@/features/academic-structure/hooks/useSubjects';

const STEPS = [
  { key: 'identification', label: 'Identificación' },
  { key: 'programmaticDetail', label: 'Detalle programático' },
  { key: 'teachingEvaluation', label: 'Dictado y evaluación' },
  { key: 'approval', label: 'Aprobación' },
];


const CODE_EDITABLE_STATUSES = ['DRAFT', 'REJECTED'];

const SAVE_ERROR_MESSAGES = {
  SUBJECT_ALREADY_EXISTS: 'Ya existe una materia con ese código o ese nombre.',
  SUBJECT_INVALID_TRANSITION: 'La materia está pendiente de aprobación y no se puede editar hasta que dirección la revise.',
  SUBJECT_EVALUATION_SCHEME_LOCKED: 'No se puede cambiar la evaluación: ya hay comisiones con notas cargadas.',
};

const SUBMIT_ERROR_MESSAGES = {
  INCOMPLETE_SUBJECT: 'Faltan datos obligatorios: cargá al menos un tipo de horas semanales y la modalidad de calificación.',
  SUBJECT_INVALID_TRANSITION: 'La materia ya no está en borrador: recargá la página para ver su estado actual.',
};

function mapApprovalStatus(subject) {
  if (!subject) return 'locked';
  const map = {
    DRAFT: 'draft',
    PENDING_APPROVAL: 'pending',
    ACTIVE: 'approved',
    INACTIVE: 'inactive',
    REJECTED: 'rejected',
  };
  return map[subject.status] ?? 'locked';
}

const FORM_FIELDS = ['code', 'name', 'weeklyHours', 'weeklyHoursLab', 'description', 'gradeMode', 'maxFinalExamAttempts', 'periodType', 'evaluation', 'enrollmentDebtMode', 'enrollmentDebtCap', 'finalDebtMode', 'finalDebtCap', 'excludedFromGraduation', 'excludedFromAverage', 'freeExamAllowed'];

function pickFormFields(state) {
  return Object.fromEntries(FORM_FIELDS.map((key) => [key, state[key]]));
}

function withBaseline(state) {
  return { ...state, baseline: pickFormFields(state) };
}

function isDirty(state) {
  return FORM_FIELDS.some((key) => state[key] !== state.baseline[key]);
}

function initialState(subject) {
  return withBaseline({
    step: 'identification',
    visitedSteps: subject ? STEPS.map((step) => step.key) : ['identification'],
    savedSubjectId: subject?.id ?? null,
    savedStatus: subject?.status ?? null,
    gradePublicationCircuit: subject?.gradePublicationCircuit ?? 'DIRECT',
    approvalStatus: mapApprovalStatus(subject),
    rejectionReason: subject?.rejectionReason ?? null,
    code: subject?.code ?? '',
    name: subject?.name ?? '',
    weeklyHours: subject?.weeklyHours != null ? String(subject.weeklyHours) : '',
    weeklyHoursLab: subject?.weeklyHoursLab != null ? String(subject.weeklyHoursLab) : '',
    description: subject?.description ?? '',
    gradeMode: subject?.gradeMode ?? '',
    maxFinalExamAttempts: subject?.maxFinalExamAttempts != null ? String(subject.maxFinalExamAttempts) : '1',
    periodType: subject?.periodType ?? '',
    evaluationSchemeId: subject?.evaluationSchemeId ?? null,
    evaluation: subject?.evaluationSchemeId ? null : defaultEvaluation(),
    enrollmentDebtMode: subject?.enrollmentDebtBlock?.mode ?? 'GENERAL',
    enrollmentDebtCap: subject?.enrollmentDebtBlock?.cap != null ? String(subject.enrollmentDebtBlock.cap) : '0',
    finalDebtMode: subject?.finalDebtBlock?.mode ?? 'GENERAL',
    finalDebtCap: subject?.finalDebtBlock?.cap != null ? String(subject.finalDebtBlock.cap) : '0',
    excludedFromGraduation: subject?.excludedFromGraduation ?? false,
    excludedFromAverage: subject?.excludedFromAverage ?? false,
    freeExamAllowed: subject?.freeExamAllowed ?? false,
  });
}

function visited(state, step) {
  return { ...state, visitedSteps: [...new Set([...state.visitedSteps, step])] };
}

function reducer(state, action) {
  switch (action.type) {
    case 'GO_TO_STEP':
      return visited({ ...state, step: action.step }, action.step);
    case 'UPDATE_FIELD':
      return { ...state, [action.field]: action.value };
    case 'SAVE_SUCCESS':
      return visited(
        {
          ...withBaseline(state),
          savedSubjectId: action.subject.id,
          savedStatus: action.subject.status,
          evaluationSchemeId: action.subject.evaluationSchemeId ?? state.evaluationSchemeId,
          approvalStatus: mapApprovalStatus(action.subject),
          step: 'approval',
        },
        'approval',
      );
    case 'STATUS_CHANGED':
      return {
        ...state,
        savedStatus: action.status,
        approvalStatus: mapApprovalStatus({ status: action.status }),
      };
    case 'SUBMIT_SUCCESS':
      return { ...state, savedStatus: 'PENDING_APPROVAL', approvalStatus: 'pending', rejectionReason: null };
    default:
      return state;
  }
}

function useCanChangeDebtBlock() {
  const { usuario } = useAuth();
  return (usuario?.roles ?? []).includes('DIRECTOR');
}

function debtBlockOf(mode, cap) {
  return { mode, cap: mode === 'OWN_CAP' ? Number(cap || 0) : undefined };
}

function updatePayloadFor(payload, savedStatus) {
  if (CODE_EDITABLE_STATUSES.includes(savedStatus)) return payload;
  const { code: _code, ...rest } = payload;
  return rest;
}

function effectiveEvaluation(state, schemes) {
  if (state.evaluation) return state.evaluation;
  const scheme = (schemes ?? []).find((item) => item.id === state.evaluationSchemeId);
  return scheme ? evaluationFromScheme(scheme) : null;
}

function computeValidity(state, evaluation) {
  const hasHours = Number(state.weeklyHours) > 0 || Number(state.weeklyHoursLab) > 0;
  return {
    identification: !!(state.code.trim() && state.name.trim() && hasHours),
    programmaticDetail: null,
    teachingEvaluation: !!state.gradeMode && !!state.periodType && !!evaluation && isEvaluationValid(evaluation),
    approval: null,
  };
}

function missingFieldLabels(state, evaluation) {
  const missing = [];
  if (!state.code.trim()) missing.push('el código');
  if (!state.name.trim()) missing.push('el nombre');
  if (!(Number(state.weeklyHours) > 0 || Number(state.weeklyHoursLab) > 0)) missing.push('las horas semanales (teóricas o prácticas)');
  if (!state.gradeMode) missing.push('la modalidad de calificación');
  if (!state.periodType) missing.push('el tipo de materia');
  if (!evaluation || !isEvaluationValid(evaluation)) missing.push('la evaluación');
  return missing;
}

function stepperApprovalStatus(approvalStatus) {
  if (approvalStatus === 'pending') return 'pending';
  if (approvalStatus === 'approved') return 'approved';
  if (approvalStatus === 'rejected') return 'rejected';
  return null;
}

function Step1Identificacion({ state, dispatch }) {
  const codeLocked = state.savedStatus !== null && !CODE_EDITABLE_STATUSES.includes(state.savedStatus);
  return (
    <div className="flex flex-col gap-5">
      {state.approvalStatus === 'rejected' && state.rejectionReason && <RejectionReasonNotice
          reason={state.rejectionReason}
          title="Dirección rechazó esta materia"
          hint="Corregí los datos, guardá los cambios y volvé a enviarla a aprobación."
        />}
      <div className="grid grid-cols-2 gap-4">
        <FormField
          label="Código" id="subject-code"
          hint={codeLocked ? 'El código no se puede cambiar una vez aprobada la materia' : 'Máximo 4 caracteres'}
        >
          <Input
            id="subject-code"
            disabled={codeLocked}
            value={state.code}
            onChange={(e) => dispatch({ type: 'UPDATE_FIELD', field: 'code', value: e.target.value.toUpperCase().slice(0, 4) })}
            placeholder="MAT1"
            maxLength={4}
          />
        </FormField>
        <div />
      </div>
      <FormField label="Nombre" id="subject-name">
        <Input
          id="subject-name"
          value={state.name}
          onChange={(e) => dispatch({ type: 'UPDATE_FIELD', field: 'name', value: e.target.value })}
          placeholder="Matemática I"
        />
      </FormField>
      <div className="grid grid-cols-2 gap-4">
        <FormField label="Horas semanales teóricas" id="subject-weekly-hours" hint="Al menos un tipo de horas es obligatorio">
          <Input
            id="subject-weekly-hours"
            type="number"
            min="0"
            value={state.weeklyHours}
            onChange={(e) => dispatch({ type: 'UPDATE_FIELD', field: 'weeklyHours', value: e.target.value })}
            placeholder="3"
          />
        </FormField>
        <FormField label="Horas semanales prácticas" id="subject-weekly-hours-lab">
          <Input
            id="subject-weekly-hours-lab"
            type="number"
            min="0"
            value={state.weeklyHoursLab}
            onChange={(e) => dispatch({ type: 'UPDATE_FIELD', field: 'weeklyHoursLab', value: e.target.value })}
            placeholder="2"
          />
        </FormField>
      </div>
    </div>
  );
}

function Step2DetalleProgramatico({ state, dispatch }) {
  return (
    <div className="flex flex-col gap-5">
      <FormField label="Descripción" optional id="subject-description" hint="Breve descripción del contenido y objetivos de la materia">
        <Textarea
          id="subject-description"
          value={state.description}
          onChange={(e) => dispatch({ type: 'UPDATE_FIELD', field: 'description', value: e.target.value })}
          placeholder="Esta materia introduce los conceptos fundamentales de…"
          rows={5}
        />
      </FormField>
    </div>
  );
}

function GradeRoundingSection({ subjectId }) {
  const { resolved, allowed } = useCanConfigureGradeRounding();
  if (!resolved || !allowed) return null;
  return (
    <section aria-labelledby="subject-grade-rounding-title" className="flex flex-col gap-4 border-t border-neutral-bg pt-5">
      <h3 id="subject-grade-rounding-title" className="text-size-14 font-semibold text-ink">
        Redondeo de notas
      </h3>
      <GradeRoundingSettings subjectId={subjectId} hideWithoutPermission idPrefix="subject-grade-rounding" />
    </section>
  );
}

function Step3DictadoEvaluacion({ state, dispatch, evaluation, schemes }) {
  const { billingMode } = useMyModules();
  const canChangeDebtBlock = useCanChangeDebtBlock();
  const canChangeGradeCircuit = useCanChangeGradeCircuit();
  const pending = state.approvalStatus === 'pending';
  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-col gap-1.5">
        <span id="subject-period-type-label" className="text-size-13 font-semibold text-ink">
          Tipo de materia
        </span>
        <div role="group" aria-labelledby="subject-period-type-label" className="flex flex-wrap gap-2">
          {PERIOD_TYPE_OPTIONS.map((option) => (
            <ChoiceChip
              key={option.value}
              shape="pill"
              selected={state.periodType === option.value}
              aria-pressed={state.periodType === option.value}
              onClick={() => dispatch({ type: 'UPDATE_FIELD', field: 'periodType', value: option.value })}
            >
              {option.label}
            </ChoiceChip>
          ))}
        </div>
      </div>
      <FormField label="Modalidad de calificación" id="subject-grade-mode">
        <Select
          value={state.gradeMode}
          onValueChange={(v) => dispatch({ type: 'UPDATE_FIELD', field: 'gradeMode', value: v })}
        >
          <SelectTrigger id="subject-grade-mode">
            <SelectValue placeholder="Seleccioná una modalidad" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="NUMERIC">Numérica (1–10)</SelectItem>
            <SelectItem value="PASS_FAIL">Aprobado / Desaprobado</SelectItem>
          </SelectContent>
        </Select>
      </FormField>
      <FormField label="Intentos máximos de examen final" optional id="subject-max-attempts" hint="Si lo dejás vacío, el final regular tiene un solo intento.">
        <Input
          id="subject-max-attempts"
          type="number"
          min="1"
          value={state.maxFinalExamAttempts}
          onChange={(e) => dispatch({ type: 'UPDATE_FIELD', field: 'maxFinalExamAttempts', value: e.target.value })}
          placeholder="1"
        />
      </FormField>
      <div className="flex flex-col gap-4 border-t border-neutral-bg pt-5">
        <h3 className="text-size-14 font-semibold text-ink">Evaluación</h3>
        {evaluation ? (
          <EvaluationFields
            value={evaluation}
            schemes={schemes}
            periodType={state.periodType}
            idPrefix="subject-evaluation"
            onChange={(value) => dispatch({ type: 'UPDATE_FIELD', field: 'evaluation', value })}
          />
        ) : (
          <p className="text-size-13 text-ink-faint">Cargando la evaluación…</p>
        )}
      </div>
      <div className="border-t border-neutral-bg pt-5">
        <SubjectOptionsSection state={state} dispatch={dispatch} />
      </div>
      {canChangeGradeCircuit && state.savedSubjectId && (
        <GradePublicationCircuitField subjectId={state.savedSubjectId} initial={state.gradePublicationCircuit} />
      )}
      {state.savedSubjectId && (
        <GradeRoundingSection subjectId={state.savedSubjectId} />
      )}
      {billingMode === 'FULL' && (
        <SubjectDebtBlockFields
          state={state}
          disabled={pending || !canChangeDebtBlock}
          onlyDirectionCanChange={!canChangeDebtBlock}
          onChange={(field, value) => dispatch({ type: 'UPDATE_FIELD', field, value })}
        />
      )}
    </div>
  );
}

function Step4Aprobacion({ state, onSubmit, isSubmitting, onStatusChanged }) {
  const lifecycleSubject = { id: state.savedSubjectId, code: state.code, name: state.name, status: state.savedStatus };
  if (state.approvalStatus === 'locked') {
    return (
      <div className="flex flex-col items-center gap-3 py-8 text-center">
        <p className="text-size-14 text-ink-faint">
          Completá los pasos anteriores y guardá la materia para enviarla a aprobación.
        </p>
      </div>
    );
  }

  if (state.approvalStatus === 'draft') {
    return (
      <div className="flex flex-col items-center gap-4 py-8 text-center">
        <div className="flex h-14 w-14 items-center justify-center rounded-full bg-neutral-bg">
          <Send className="h-7 w-7 text-ink-faint" />
        </div>
        <div>
          <p className="text-size-16 font-semibold text-ink">Borrador guardado</p>
          <p className="mt-1 text-size-13 text-ink-faint">
            <span className="font-bold">{state.code}</span> — {state.name} fue guardada como borrador.
            Cuando esté lista, enviala a aprobación del ADMIN.
          </p>
        </div>
        <Button variant="primary" onClick={onSubmit} disabled={isSubmitting} className="mt-2">
          {isSubmitting ? 'Enviando…' : 'Enviar a aprobación'}
        </Button>
      </div>
    );
  }

  if (state.approvalStatus === 'pending') {
    return (
      <div className="flex flex-col items-center gap-4 py-8 text-center">
        <div className="flex h-14 w-14 items-center justify-center rounded-full bg-warning/15">
          <Clock className="h-7 w-7 text-warning" />
        </div>
        <div>
          <p className="text-size-16 font-semibold text-ink">Pendiente de aprobación</p>
          <p className="mt-1 text-size-13 text-ink-faint">
            La materia fue enviada al ADMIN para su revisión. Vas a ser notificado cuando sea aprobada o rechazada.
          </p>
        </div>
      </div>
    );
  }

  if (state.approvalStatus === 'approved') {
    return (
      <div className="flex flex-col items-center gap-4 py-8 text-center">
        <CheckCircle2 className="h-14 w-14 text-success" />
        <div>
          <p className="text-size-16 font-semibold text-ink">Materia activa</p>
          <p className="mt-1 text-size-13 text-ink-faint">
            <span className="font-bold">{state.code}</span> — {state.name} fue aprobada y está activa en el banco de materias.
          </p>
        </div>
        <SubjectLifecycleAction subject={lifecycleSubject} size="default" onDone={() => onStatusChanged('INACTIVE')} />
      </div>
    );
  }

  if (state.approvalStatus === 'inactive') {
    return (
      <div className="flex flex-col items-center gap-4 py-8 text-center">
        <div className="flex h-14 w-14 items-center justify-center rounded-full bg-neutral-bg">
          <PowerOff className="h-7 w-7 text-ink-faint" />
        </div>
        <div>
          <p className="text-size-16 font-semibold text-ink">Materia inactiva</p>
          <p className="mt-1 text-size-13 text-ink-faint">
            <span className="font-bold">{state.code}</span> — {state.name} está dada de baja. Reactivala para volver a usarla desde el banco.
          </p>
        </div>
        <SubjectLifecycleAction subject={lifecycleSubject} size="default" onDone={() => onStatusChanged('ACTIVE')} />
      </div>
    );
  }

  if (state.approvalStatus === 'rejected') {
    return (
      <div className="flex flex-col items-center gap-4 py-8 text-center">
        <XCircle className="h-14 w-14 text-danger" />
        <div>
          <p className="text-size-16 font-semibold text-ink">Solicitud rechazada</p>
          {state.rejectionReason && <p className="mt-1 text-size-13 text-ink">Motivo: {state.rejectionReason}</p>}
          <p className="mt-1 text-size-13 text-ink-faint">
            Revisá los datos en los pasos anteriores y volvé a enviarla.
          </p>
        </div>
        <Button variant="primary" onClick={onSubmit} disabled={isSubmitting} className="mt-2">
          {isSubmitting ? 'Enviando…' : 'Volver a enviar a aprobación'}
        </Button>
      </div>
    );
  }

  return null;
}

function SubjectOptionsSection({ state, dispatch }) {
  const graduationChanged = state.excludedFromGraduation !== state.baseline.excludedFromGraduation;
  const impact = useSubjectGraduationImpact({
    subjectId: state.savedSubjectId,
    excludedFromGraduation: state.excludedFromGraduation,
    enabled: graduationChanged && !!state.savedSubjectId,
  });
  return (
    <div className="flex flex-col gap-5">
      <SubjectOptionsFields
        state={state}
        onChange={(field, value) => dispatch({ type: 'UPDATE_FIELD', field, value })}
      />
      {graduationChanged && state.savedSubjectId && (
        <SubjectGraduationImpactPreview impact={impact.data} isPending={impact.isPending} error={impact.error} />
      )}
    </div>
  );
}

function ReviewLockNotice() {
  return (
    <div role="status" className="mb-5 flex items-start gap-3 rounded-card border border-warning/30 bg-warning/10 px-4 py-3">
      <Clock className="mt-0.5 h-4 w-4 shrink-0 text-warning" />
      <p className="text-size-13 text-ink">
        Está en revisión de dirección: los datos no se pueden editar hasta que la apruebe o la rechace.
      </p>
    </div>
  );
}

function WizardContent({ state, dispatch, evaluation, schemes, onSubmit, isSubmitting, onStatusChanged }) {
  const underReview = state.savedStatus === 'PENDING_APPROVAL';
  const isFormStep = state.step !== 'approval';
  return (
    <>
      {underReview && isFormStep && <ReviewLockNotice />}
      <fieldset disabled={underReview && isFormStep} className="min-w-0 border-0 p-0">
        {state.step === 'identification' && <Step1Identificacion state={state} dispatch={dispatch} />}
        {state.step === 'programmaticDetail' && <Step2DetalleProgramatico state={state} dispatch={dispatch} />}
        {state.step === 'teachingEvaluation' && <Step3DictadoEvaluacion state={state} dispatch={dispatch} evaluation={evaluation} schemes={schemes} />}
      </fieldset>
      {state.step === 'approval' && (
        <Step4Aprobacion state={state} onSubmit={onSubmit} isSubmitting={isSubmitting} onStatusChanged={onStatusChanged} />
      )}
    </>
  );
}

function WizardForm({ isEdit, existingSubject }) {
  const createSubject = useCreateSubject();
  const updateSubject = useUpdateSubject();
  const canChangeDebtBlock = useCanChangeDebtBlock();
  const submitForApproval = useSubmitForApproval();

  const createScheme = useCrearEsquema();
  const { data: schemes } = useEvaluationSchemes();

  const [state, dispatch] = useReducer(reducer, existingSubject, initialState);

  const evaluation = effectiveEvaluation(state, schemes);
  const validity = computeValidity(state, evaluation);
  const { requestNavigation, guardDialog } = useUnsavedChangesGuard(isDirty(state));
  const subjectBank = `${useRoleBasePath()}/gestion-academica`;
  const bankPath = state.savedStatus && subjectBank.startsWith('/administrativo') ? `${subjectBank}?section=materias&tab=${state.savedStatus}` : subjectBank;
  const allValid = validity.identification && validity.teachingEvaluation;

  const currentIndex = STEPS.findIndex((s) => s.key === state.step);
  const isLastEditableStep = currentIndex === STEPS.length - 2;
  const isApprovalStep = state.step === 'approval';

  function goTo(step) {
    dispatch({ type: 'GO_TO_STEP', step });
  }

  function goNext() {
    const next = STEPS[currentIndex + 1];
    if (next) goTo(next.key);
  }

  function goPrev() {
    const prev = STEPS[currentIndex - 1];
    if (prev) goTo(prev.key);
  }

  async function resolveSchemeId() {
    if (!state.evaluation) return state.evaluationSchemeId;
    const existing = findMatchingScheme(schemes, state.evaluation);
    if (existing) return existing.id;
    const created = await createScheme.mutateAsync(evaluationSchemePayload(state.evaluation));
    return created.id;
  }

  async function handleSave() {
    let evaluationSchemeId;
    try {
      evaluationSchemeId = await resolveSchemeId();
    } catch {
      toast.error('No se pudo guardar la evaluación. Revisá los datos e intentá de nuevo.');
      return;
    }
    const payload = {
      code: state.code.trim(),
      name: state.name.trim(),
      description: state.description.trim() || undefined,
      weeklyHours: state.weeklyHours ? Number(state.weeklyHours) : undefined,
      weeklyHoursLab: state.weeklyHoursLab ? Number(state.weeklyHoursLab) : undefined,
      gradeMode: state.gradeMode || undefined,
      maxFinalExamAttempts: state.maxFinalExamAttempts ? Number(state.maxFinalExamAttempts) : undefined,
      periodType: state.periodType || undefined,
      evaluationSchemeId: evaluationSchemeId ?? undefined,
      excludedFromGraduation: state.excludedFromGraduation,
      excludedFromAverage: state.excludedFromAverage,
      freeExamAllowed: state.freeExamAllowed,
      ...(canChangeDebtBlock && {
        enrollmentDebtBlock: debtBlockOf(state.enrollmentDebtMode, state.enrollmentDebtCap),
        finalDebtBlock: debtBlockOf(state.finalDebtMode, state.finalDebtCap),
      }),
    };

    try {
      const alreadySaved = state.savedSubjectId !== null;
      const result = alreadySaved
        ? await updateSubject.mutateAsync({ id: state.savedSubjectId, ...updatePayloadFor(payload, state.savedStatus) })
        : await createSubject.mutateAsync(payload);
      dispatch({ type: 'SAVE_SUCCESS', subject: result });
      toast.success(alreadySaved ? 'Cambios guardados' : 'Borrador guardado');
    } catch (err) {
      toast.error(SAVE_ERROR_MESSAGES[err?.code] ?? 'No se pudo guardar la materia. Revisá los datos e intentá de nuevo.');
    }
  }

  async function handleSubmitForApproval() {
    const id = state.savedSubjectId;
    if (!id) return;
    try {
      await submitForApproval.mutateAsync(id);
      dispatch({ type: 'SUBMIT_SUCCESS' });
      toast.success('Solicitud enviada al ADMIN');
    } catch (err) {
      toast.error(SUBMIT_ERROR_MESSAGES[err?.code] ?? 'No se pudo enviar la solicitud. Intentá de nuevo.');
    }
  }

  const missing = missingFieldLabels(state, evaluation);
  const isSaving = createSubject.isPending || updateSubject.isPending || createScheme.isPending;
  const isSubmitting = submitForApproval.isPending;

  return (
    <PageContainer
      title={isEdit ? 'Editar materia' : 'Nueva materia'}
      back={{ to: bankPath, label: 'Volver al banco de materias' }}
      action={
        isEdit && existingSubject ? (
          <Button variant="outline" asChild>
            <Link to={`${subjectBank}/${existingSubject.id}/programa`}>Programa</Link>
          </Button>
        ) : undefined
      }
    >
      <Card className="p-6">
        <Stepper
          pasos={STEPS}
          pasoActual={state.step}
          pasosVisitados={state.visitedSteps}
          onStepClick={goTo}
          stepValidity={validity}
          approvalStepKey="approval"
          approvalStepStatus={stepperApprovalStatus(state.approvalStatus)}
        />

        <div className="mt-8 min-h-[240px]">
          <WizardContent
            state={state}
            dispatch={dispatch}
            evaluation={evaluation}
            schemes={schemes}
            onSubmit={handleSubmitForApproval}
            isSubmitting={isSubmitting}
            onStatusChanged={(status) => dispatch({ type: 'STATUS_CHANGED', status })}
          />
        </div>

        <div className="mt-8 flex items-center justify-between border-t border-neutral-bg pt-5">
          <Button
            variant="outline"
            onClick={goPrev}
            disabled={currentIndex === 0}
          >
            <ArrowLeft className="mr-2 h-4 w-4" />
            Anterior
          </Button>

          <div className="flex flex-col items-end gap-2">
           <div className="flex gap-3">
            {isLastEditableStep && (
              <Button
                variant="primary"
                onClick={handleSave}
                disabled={!allValid || isSaving || state.savedStatus === 'PENDING_APPROVAL'}
              >
                {isSaving ? 'Guardando…' : isEdit ? 'Guardar cambios' : 'Guardar borrador'}
              </Button>
            )}

            {!isLastEditableStep && !isApprovalStep && (
              <Button variant="outline" onClick={goNext}>
                Siguiente
                <ArrowRight className="ml-2 h-4 w-4" />
              </Button>
            )}

            {isApprovalStep && (state.approvalStatus === 'approved' || state.approvalStatus === 'pending') && (
              <Button variant="outline" onClick={() => requestNavigation(bankPath)}>
                Ver banco de materias
              </Button>
            )}
           </div>
            {isLastEditableStep && missing.length > 0 && (
              <p role="status" className="max-w-sm text-right text-size-12 text-ink-faint">
                Para continuar falta completar: {missing.join(', ')}.
              </p>
            )}
          </div>
        </div>
      </Card>
      {guardDialog}
    </PageContainer>
  );
}

function SubjectLoadFailure({ notFound, onRetry }) {
  const subjectBank = `${useRoleBasePath()}/gestion-academica`;
  return (
    <PageContainer title="Editar materia">
      <Card className="flex flex-1 flex-col p-12">
        <EmptyState
          title={notFound ? 'Esta materia no existe o ya no está disponible' : 'No pudimos cargar la materia'}
          description={
            notFound
              ? 'Revisá el enlace o volvé al banco de materias.'
              : 'Revisá tu conexión e intentá de nuevo.'
          }
          action={
            <div className="flex gap-3">
              {!notFound && (
                <Button variant="primary" onClick={onRetry}>
                  Reintentar
                </Button>
              )}
              <Button asChild variant="outline">
                <Link to={subjectBank}>Volver al banco de materias</Link>
              </Button>
            </div>
          }
        />
      </Card>
    </PageContainer>
  );
}

export function AdministrativoSubjectWizard() {
  const { id } = useParams();
  const isEdit = !!id;
  const { data: existingSubject, isLoading, isError, error, refetch } = useSubject(id);

  if (isEdit && isLoading) {
    return (
      <PageContainer title="Editar materia">
        <Card className="p-6">
          <Skeleton rows={6} />
        </Card>
      </PageContainer>
    );
  }

  if (isEdit && (isError || !existingSubject)) {
    return <SubjectLoadFailure notFound={error?.status === 404} onRetry={() => refetch()} />;
  }

  return <WizardForm isEdit={isEdit} existingSubject={existingSubject} />;
}
