import { useReducer, useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { useNavigate } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PreceptorMultiSelect } from '@/components/PreceptorMultiSelect';
import { PriceApprovalNotice, PriceStartField } from '@/features/academic-structure/components/PriceStartField';
import { usePriceApproval } from '@/features/academic-structure/hooks/useOfferingPrices';
import { priceStartError, priceSummary } from '@/features/academic-structure/lib/priceStart';
import { Notice } from '@/components/Notice';
import { useCreateCourse } from '@/features/academic-structure/hooks/useCourses';
import { useTerminos } from '@/features/academic-structure/hooks/useTerminos';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import {
  countErrors,
  describeSaveError,
  fieldProps,
  invalidFieldsSummary,
  validateCourseBasics,
  validateCourseDetail,
} from '@/features/academic-structure/lib/offeringForm';
import { CATEGORY_OPTIONS, REQUIRED_CATEGORY_OPTIONS } from '@/features/academic-structure/lib/categoryOptions';
import { TEACHING_MODE_OPTIONS } from '@/lib/teachingMode';
import { useActiveRole } from '@/hooks/useActiveRole';

const PASOS = [
  { key: 'datos', label: 'Datos básicos' },
  { key: 'detalle', label: 'Detalle' },
];

function estadoInicial() {
  return {
    paso: 'datos',
    pasosVisitados: ['datos'],
    showErrors: false,
    name: '',
    termId: '',
    capacity: '',
    price: '',
    priceEffectiveFrom: '',
    teachingMode: '',
    area: '',
    responsiblePreceptorIds: [],
    schedule: '',
    durationMonths: '',
    durationHours: '',
    registrationStart: '',
    registrationEnd: '',
    awardedTitle: '',
    audienceAndOutcomes: '',
    admissionRequirements: '',
  };
}

function visitado(state, paso) {
  return state.pasosVisitados.includes(paso) ? state.pasosVisitados : [...state.pasosVisitados, paso];
}

function reducer(state, action) {
  switch (action.type) {
    case 'SET':
      return { ...state, [action.campo]: action.valor };
    case 'SHOW_ERRORS':
      return { ...state, showErrors: true };
    case 'IR_A_PASO':
      return { ...state, paso: action.paso, pasosVisitados: visitado(state, action.paso) };
    default:
      return state;
  }
}

function Paso1Datos({ state, dispatch }) {
  const { data: terminos, isLoading: loadingTerms, isError: termsFailed, error: termsError, refetch: refetchTerms } = useTerminos();
  const approvalRequired = !!usePriceApproval('courses').data?.required;
  const basicsErrors = () => {
    const startError = approvalRequired ? priceStartError(state.priceEffectiveFrom) : null;
    return { ...validateCourseBasics(state), ...(startError && { priceEffectiveFrom: startError }) };
  };
  const errors = state.showErrors ? basicsErrors() : {};

  const termOptions = [
    { value: '', label: 'Seleccionar período…' },
    ...(terminos ?? []).map((t) => ({
      value: String(t.id),
      label: t.description ? `${t.year} — ${t.description}` : String(t.year),
    })),
  ];

  function handleContinuar() {
    if (countErrors(basicsErrors()) > 0) {
      dispatch({ type: 'SHOW_ERRORS' });
      return;
    }
    dispatch({ type: 'IR_A_PASO', paso: 'detalle' });
  }

  return (
    <Card className="flex flex-col gap-5 p-6">
      <FormField id="course-name" label="Nombre del curso" error={errors.name}>
        <Input
          {...fieldProps('course-name', errors.name, true)}
          value={state.name}
          onChange={(e) => dispatch({ type: 'SET', campo: 'name', valor: e.target.value })}
          placeholder="Ej. Curso de Excel Avanzado"
        />
      </FormField>

      {termsFailed ? (
        <LoadErrorState error={termsError} onRetry={refetchTerms} resource="los períodos académicos" bare />
      ) : (
        <SelectField
          id="course-term"
          label="Período académico"
          required
          error={errors.termId}
          value={state.termId}
          onChange={(v) => dispatch({ type: 'SET', campo: 'termId', valor: v })}
          options={loadingTerms ? [{ value: '', label: 'Cargando…' }] : termOptions}
        />
      )}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <FormField id="course-capacity" label="Cupo" error={errors.capacity}>
          <Input
            {...fieldProps('course-capacity', errors.capacity, true)}
            type="number"
            min={1}
            value={state.capacity}
            onChange={(e) => dispatch({ type: 'SET', campo: 'capacity', valor: e.target.value })}
            placeholder="Ej. 30"
          />
        </FormField>
        <FormField id="course-price" label="Cuota mensual" error={errors.price}>
          <Input
            {...fieldProps('course-price', errors.price, true)}
            type="number"
            min={0}
            step={0.01}
            value={state.price}
            onChange={(e) => dispatch({ type: 'SET', campo: 'price', valor: e.target.value })}
            placeholder="Ej. 15000"
          />
        </FormField>
      </div>

      {approvalRequired && (
        <>
          <PriceStartField
            id="course-price-start"
            value={state.priceEffectiveFrom}
            error={errors.priceEffectiveFrom}
            onChange={(value) => dispatch({ type: 'SET', campo: 'priceEffectiveFrom', valor: value })}
          />
          <PriceApprovalNotice />
        </>
      )}

      <SelectField
        id="course-teaching-mode"
        label="Modalidad"
        value={state.teachingMode}
        onChange={(v) => dispatch({ type: 'SET', campo: 'teachingMode', valor: v })}
        options={TEACHING_MODE_OPTIONS}
      />

      <SelectField
        id="course-area"
        label="Categoría"
        error={errors.area}
        value={state.area}
        onChange={(v) => dispatch({ type: 'SET', campo: 'area', valor: v })}
        options={REQUIRED_CATEGORY_OPTIONS}
      />

      <PreceptorMultiSelect
        label="Responsable"
        value={state.responsiblePreceptorIds}
        onChange={(ids) => dispatch({ type: 'SET', campo: 'responsiblePreceptorIds', valor: ids })}
        error={errors.responsiblePreceptorIds}
        hint="Preceptor de todo el curso"
      />

      {countErrors(errors) > 0 && (
        <FieldError className="text-size-13">
          {invalidFieldsSummary(errors)}
        </FieldError>
      )}

      <div className="flex justify-end">
        <Button variant="primary" onClick={handleContinuar}>
          Continuar
        </Button>
      </div>
    </Card>
  );
}

function Paso2Detalle({ state, dispatch }) {
  const createCourse = useCreateCourse();
  const approvalRequired = !!usePriceApproval('courses').data?.required;
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);
  const navigate = useNavigate();
  const isDirector = useActiveRole().roleBase === 'director';

  async function handleCrear() {
    const found = validateCourseDetail(state);
    setErrors(found);
    setSubmitError(null);
    if (countErrors(found) > 0) return;
    try {
      const body = {
        name: state.name.trim(),
        termId: parseInt(state.termId),
        capacity: parseInt(state.capacity),
        price: { amount: String(parseFloat(state.price)), currency: 'ARS' },
        responsiblePreceptorIds: state.responsiblePreceptorIds,
        ...(approvalRequired && state.priceEffectiveFrom && { priceEffectiveFrom: state.priceEffectiveFrom }),
        ...(state.teachingMode && { teachingMode: state.teachingMode }),
        area: state.area,
        ...(state.schedule.trim() && { schedule: state.schedule.trim() }),
        ...(state.durationMonths && { durationMonths: parseInt(state.durationMonths) }),
        ...(state.durationHours.trim() && { durationHours: parseInt(state.durationHours) }),
        ...(state.registrationStart && { registrationStart: state.registrationStart }),
        ...(state.registrationEnd && { registrationEnd: state.registrationEnd }),
        ...(state.awardedTitle.trim() && { awardedTitle: state.awardedTitle.trim() }),
        ...(state.audienceAndOutcomes.trim() && { audienceAndOutcomes: state.audienceAndOutcomes.trim() }),
        ...(state.admissionRequirements.trim() && { admissionRequirements: state.admissionRequirements.trim() }),
      };
      const result = await createCourse.mutateAsync(body);
      toast.success(approvalRequired ? 'Curso creado. El precio quedó esperando aprobación.' : 'Curso creado');
      navigate(isDirector ? `/oferta-academica/cursos/${result.id}` : `/gestion-academica/cursos/${result.id}`);
    } catch (err) {
      const failure = describeSaveError(err, 'No se pudo crear el curso. Revisá los datos e intentá de nuevo.');
      if (failure.field === 'registrationEnd') setErrors({ registrationEnd: failure.message });
      else setSubmitError(failure.message);
    }
  }

  return (
    <Card className="flex flex-col gap-5 p-6">
      <FormField id="course-schedule" label="Horario" optional>
        <Input
          id="course-schedule"
          value={state.schedule}
          onChange={(e) => dispatch({ type: 'SET', campo: 'schedule', valor: e.target.value })}
          placeholder="Ej. Lunes y miércoles 18–20 hs"
        />
      </FormField>

      <FormField id="course-duration" label="Duración (meses)" error={errors.durationMonths}>
        <Input
          {...fieldProps('course-duration', errors.durationMonths, true)}
          type="number"
          min={1}
          value={state.durationMonths}
          onChange={(e) => dispatch({ type: 'SET', campo: 'durationMonths', valor: e.target.value })}
          placeholder="Ej. 3"
        />
      </FormField>

      <FormField
        id="course-hours"
        label="Carga horaria (horas)"
        optional
        hint="Total de horas del curso, en números enteros."
        error={errors.durationHours}
      >
        <Input
          {...fieldProps('course-hours', errors.durationHours, false)}
          type="number"
          min={1}
          step={1}
          value={state.durationHours}
          onChange={(e) => dispatch({ type: 'SET', campo: 'durationHours', valor: e.target.value })}
          placeholder="Ej. 40"
        />
      </FormField>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <FormField id="course-registration-start" label="Inicio de inscripción" optional>
          <Input
            id="course-registration-start"
            type="datetime-local"
            value={state.registrationStart}
            onChange={(e) => dispatch({ type: 'SET', campo: 'registrationStart', valor: e.target.value })}
          />
        </FormField>
        <FormField id="course-registration-end" label="Cierre de inscripción" optional error={errors.registrationEnd}>
          <Input
            {...fieldProps('course-registration-end', errors.registrationEnd)}
            type="datetime-local"
            value={state.registrationEnd}
            onChange={(e) => dispatch({ type: 'SET', campo: 'registrationEnd', valor: e.target.value })}
          />
        </FormField>
      </div>

      <FormField id="course-awarded-title" label="Título que otorga" optional>
        <Input
          id="course-awarded-title"
          maxLength={200}
          value={state.awardedTitle}
          onChange={(e) => dispatch({ type: 'SET', campo: 'awardedTitle', valor: e.target.value })}
        />
      </FormField>

      <FormField id="course-audience" label="A quién va dirigido y qué se aprende" optional>
        <Textarea
          id="course-audience"
          rows={4}
          maxLength={5000}
          value={state.audienceAndOutcomes}
          onChange={(e) => dispatch({ type: 'SET', campo: 'audienceAndOutcomes', valor: e.target.value })}
        />
      </FormField>

      <FormField id="course-admission" label="Requisitos de admisión" optional>
        <Textarea
          id="course-admission"
          rows={3}
          maxLength={5000}
          value={state.admissionRequirements}
          onChange={(e) => dispatch({ type: 'SET', campo: 'admissionRequirements', valor: e.target.value })}
        />
      </FormField>

      {countErrors(errors) > 0 && (
        <FieldError className="text-size-13">
          {invalidFieldsSummary(errors)}
        </FieldError>
      )}
      {submitError && (
        <FieldError className="text-size-13">
          {submitError}
        </FieldError>
      )}

      <Notice tone="accent">
        {priceSummary({ price: state.price, approvalRequired, effectiveFrom: state.priceEffectiveFrom })}
      </Notice>

      <div className="flex items-center justify-between">
        <Button variant="outline" onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'datos' })}>
          Atrás
        </Button>
        <Button variant="primary" loading={createCourse.isPending} onClick={handleCrear}>
          Crear curso
        </Button>
      </div>
    </Card>
  );
}

const FIELD_KEYS = [
  'name',
  'termId',
  'capacity',
  'price',
  'priceEffectiveFrom',
  'teachingMode',
  'area',
  'schedule',
  'durationMonths',
  'durationHours',
  'registrationStart',
  'registrationEnd',
  'awardedTitle',
  'audienceAndOutcomes',
  'admissionRequirements',
];

export function CursoWizard() {
  const [state, dispatch] = useReducer(reducer, null, estadoInicial);
  const initial = estadoInicial();
  const dirty = FIELD_KEYS.some((key) => state[key] !== initial[key]) || state.responsiblePreceptorIds.length > 0;
  const { guardDialog } = useUnsavedChangesGuard(dirty);
  const isDirector = useActiveRole().roleBase === 'director';
  const back = isDirector
    ? { to: '/oferta-academica?tab=cursos', label: 'Oferta académica' }
    : { to: '/gestion-academica?section=cursos', label: 'Cursos' };

  function handleStepClick(paso) {
    if (paso !== 'datos' && countErrors(validateCourseBasics(state)) > 0) {
      dispatch({ type: 'IR_A_PASO', paso: 'datos' });
      dispatch({ type: 'SHOW_ERRORS' });
      return;
    }
    dispatch({ type: 'IR_A_PASO', paso });
  }

  return (
    <PageContainer
      back={back}
      title="Nuevo curso"
    >
      <div className="flex flex-col gap-4">
        <Stepper
          pasos={PASOS}
          pasoActual={state.paso}
          pasosVisitados={state.pasosVisitados}
          onStepClick={handleStepClick}
        />

        {state.paso === 'datos' && <Paso1Datos state={state} dispatch={dispatch} />}
        {state.paso === 'detalle' && <Paso2Detalle state={state} dispatch={dispatch} />}
        {guardDialog}
      </div>
    </PageContainer>
  );
}
