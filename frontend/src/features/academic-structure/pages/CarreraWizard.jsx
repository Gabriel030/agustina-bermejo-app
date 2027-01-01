import { useReducer, useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { useNavigate } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Notice } from '@/components/Notice';
import { PriceApprovalNotice, PriceStartField } from '@/features/academic-structure/components/PriceStartField';
import { usePriceApproval } from '@/features/academic-structure/hooks/useOfferingPrices';
import { priceStartError, priceSummary } from '@/features/academic-structure/lib/priceStart';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { useCreateProgram } from '@/features/academic-structure/hooks/usePrograms';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import { UsesCreditsField } from '@/features/academic-structure/components/UsesCreditsField';
import { CATEGORY_OPTIONS, REQUIRED_CATEGORY_OPTIONS } from '@/features/academic-structure/lib/categoryOptions';
import { TEACHING_MODE_OPTIONS } from '@/lib/teachingMode';
import {
  countErrors,
  describeSaveError,
  fieldProps,
  invalidFieldsSummary,
  validateProgramFields,
} from '@/features/academic-structure/lib/offeringForm';
import { useActiveRole } from '@/hooks/useActiveRole';

const PASOS = [
  { key: 'datos', label: 'Datos básicos' },
  { key: 'contenido', label: 'Contenido académico' },
];

const LEVEL_OPTIONS = [
  { value: '', label: 'Sin especificar' },
  { value: 'UNDERGRADUATE', label: 'Pregrado' },
  { value: 'BACHELOR', label: 'De grado' },
  { value: 'GRADUATE', label: 'Posgrado' },
  { value: 'EXTENSION', label: 'Extensión' },
  { value: 'DIPLOMA', label: 'Diplomatura' },
];

function estadoInicial() {
  return {
    paso: 'datos',
    pasosVisitados: ['datos'],
    showErrors: false,
    name: '',
    totalYears: '',
    level: '',
    teachingMode: '',
    area: '',
    usesCredits: true,
    totalCreditsRequired: '',
    price: '',
    priceEffectiveFrom: '',
    enrollmentFee: '',
    totalHoursRequired: '',
    awardedTitle: '',
    graduationProfile: '',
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

function visibleBasicErrors(state) {
  const found = validateProgramFields(state, { requireCredits: false, requireArea: true });
  return Object.fromEntries(
    Object.entries({ name: found.name, totalYears: found.totalYears, area: found.area }).filter(([, v]) => v),
  );
}

function Paso1Datos({ state, dispatch, onCancel }) {
  const errors = state.showErrors ? visibleBasicErrors(state) : {};

  function handleContinuar() {
    if (countErrors(visibleBasicErrors(state)) > 0) {
      dispatch({ type: 'SHOW_ERRORS' });
      return;
    }
    dispatch({ type: 'IR_A_PASO', paso: 'contenido' });
  }

  return (
    <Card className="flex flex-col gap-5 p-6">
      <FormField id="program-name" label="Nombre de la carrera" plainLabel required error={errors.name}>
        <Input
          {...fieldProps('program-name', errors.name, true)}
          value={state.name}
          onChange={(e) => dispatch({ type: 'SET', campo: 'name', valor: e.target.value })}
          placeholder="Ej. Licenciatura en Enfermería"
        />
      </FormField>

      <FormField id="program-years" label="Duración (años)" plainLabel required error={errors.totalYears}>
        <Input
          {...fieldProps('program-years', errors.totalYears, true)}
          type="number"
          min={1}
          max={10}
          value={state.totalYears}
          onChange={(e) => dispatch({ type: 'SET', campo: 'totalYears', valor: e.target.value })}
          placeholder="Ej. 3"
        />
      </FormField>

      <SelectField
        id="program-level"
        label="Nivel"
        plainLabel
        value={state.level}
        onChange={(v) => dispatch({ type: 'SET', campo: 'level', valor: v })}
        options={LEVEL_OPTIONS}
      />

      <SelectField
        id="program-teaching-mode"
        label="Modalidad"
        plainLabel
        value={state.teachingMode}
        onChange={(v) => dispatch({ type: 'SET', campo: 'teachingMode', valor: v })}
        options={TEACHING_MODE_OPTIONS}
      />

      <UsesCreditsField value={state.usesCredits} onChange={(valor) => dispatch({ type: 'SET', campo: 'usesCredits', valor })} />

      <SelectField
        id="program-area"
        label="Categoría"
        plainLabel
        required
        error={errors.area}
        value={state.area}
        onChange={(v) => dispatch({ type: 'SET', campo: 'area', valor: v })}
        options={REQUIRED_CATEGORY_OPTIONS}
      />

      {countErrors(errors) > 0 && (
        <FieldError className="text-size-13">
          {invalidFieldsSummary(errors)}
        </FieldError>
      )}

      <div className="flex items-center justify-end gap-2">
        <Button variant="ghost" onClick={onCancel}>
          Cancelar
        </Button>
        <Button variant="primary" onClick={handleContinuar}>
          Siguiente
        </Button>
      </div>
    </Card>
  );
}

function Paso2Contenido({ state, dispatch }) {
  const { roleBase } = useActiveRole();
  const createProgram = useCreateProgram();
  const approvalRequired = !!usePriceApproval('programs').data?.required;
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);
  const navigate = useNavigate();

  async function handleCrear() {
    const startError = approvalRequired ? priceStartError(state.priceEffectiveFrom) : null;
    const found = {
      ...validateProgramFields(state, { requireCredits: true, usesCredits: state.usesCredits, requirePrices: true }),
      ...(startError && { priceEffectiveFrom: startError }),
    };
    setErrors(found);
    setSubmitError(null);
    if (countErrors(found) > 0) return;
    try {
      const body = {
        name: state.name.trim(),
        totalYears: parseInt(state.totalYears),
        ...(state.level && { level: state.level }),
        ...(state.teachingMode && { teachingMode: state.teachingMode }),
        area: state.area,
        usesCredits: state.usesCredits,
        ...(state.usesCredits && { totalCreditsRequired: parseInt(state.totalCreditsRequired) }),
        price: { amount: String(parseFloat(state.price)), currency: 'ARS' },
        enrollmentFeeAmount: { amount: String(parseFloat(state.enrollmentFee)), currency: 'ARS' },
        ...(approvalRequired && { priceEffectiveFrom: state.priceEffectiveFrom }),
        ...(state.totalHoursRequired && { totalHoursRequired: parseInt(state.totalHoursRequired) }),
        ...(state.awardedTitle.trim() && { awardedTitle: state.awardedTitle.trim() }),
        ...(state.graduationProfile.trim() && { graduationProfile: state.graduationProfile.trim() }),
        ...(state.admissionRequirements.trim() && { admissionRequirements: state.admissionRequirements.trim() }),
      };
      const result = await createProgram.mutateAsync(body);
      toast.success(approvalRequired ? 'Carrera creada. El precio quedó esperando aprobación.' : 'Carrera creada');
      navigate(roleBase === 'director' ? `/oferta-academica/carreras/${result.id}` : `/gestion-academica/carreras/${result.id}`);
    } catch (err) {
      setSubmitError(describeSaveError(err, 'No se pudo crear la carrera. Intentá de nuevo.').message);
    }
  }

  return (
    <Card className="flex flex-col gap-5 p-6">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        {state.usesCredits && (
          <FormField id="program-credits" label="Créditos requeridos" required error={errors.totalCreditsRequired}>
            <Input
              {...fieldProps('program-credits', errors.totalCreditsRequired, true)}
              type="number"
              min={0}
              value={state.totalCreditsRequired}
              onChange={(e) => dispatch({ type: 'SET', campo: 'totalCreditsRequired', valor: e.target.value })}
              placeholder="Ej. 180"
            />
          </FormField>
        )}
        <FormField id="program-price" label="Cuota mensual" required error={errors.price}>
          <Input
            {...fieldProps('program-price', errors.price, true)}
            type="number"
            min={0}
            step={0.01}
            value={state.price}
            onChange={(e) => dispatch({ type: 'SET', campo: 'price', valor: e.target.value })}
            placeholder="Ej. 48000"
          />
        </FormField>
        <FormField id="program-enrollment-fee" label="Matrícula" required error={errors.enrollmentFee}>
          <Input
            {...fieldProps('program-enrollment-fee', errors.enrollmentFee, true)}
            type="number"
            min={0}
            step={0.01}
            value={state.enrollmentFee}
            onChange={(e) => dispatch({ type: 'SET', campo: 'enrollmentFee', valor: e.target.value })}
            placeholder="Ej. 95000"
          />
        </FormField>
        {approvalRequired && (
          <PriceStartField
            id="program-price-start"
            value={state.priceEffectiveFrom}
            error={errors.priceEffectiveFrom}
            onChange={(value) => dispatch({ type: 'SET', campo: 'priceEffectiveFrom', valor: value })}
          />
        )}
        <FormField id="program-hours" label="Horas requeridas" optional error={errors.totalHoursRequired}>
          <Input
            {...fieldProps('program-hours', errors.totalHoursRequired)}
            type="number"
            min={0}
            value={state.totalHoursRequired}
            onChange={(e) => dispatch({ type: 'SET', campo: 'totalHoursRequired', valor: e.target.value })}
            placeholder="Ej. 2400"
          />
        </FormField>
      </div>

      {approvalRequired && <PriceApprovalNotice />}

      <FormField id="program-awarded-title" label="Título que otorga" optional>
        <Input
          id="program-awarded-title"
          maxLength={200}
          value={state.awardedTitle}
          onChange={(e) => dispatch({ type: 'SET', campo: 'awardedTitle', valor: e.target.value })}
        />
      </FormField>

      <FormField id="program-profile" label="Perfil del egresado" optional>
        <Textarea
          id="program-profile"
          rows={4}
          value={state.graduationProfile}
          onChange={(e) => dispatch({ type: 'SET', campo: 'graduationProfile', valor: e.target.value })}
          placeholder="Describí las competencias y habilidades del egresado…"
        />
      </FormField>

      <FormField id="program-admission" label="Requisitos de admisión" optional>
        <Textarea
          id="program-admission"
          rows={3}
          value={state.admissionRequirements}
          onChange={(e) => dispatch({ type: 'SET', campo: 'admissionRequirements', valor: e.target.value })}
          placeholder="Ej. Título secundario completo…"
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
        {priceSummary({ price: state.price, enrollmentFee: state.enrollmentFee, approvalRequired, effectiveFrom: state.priceEffectiveFrom })}
      </Notice>

      <div className="flex items-center justify-between">
        <Button variant="outline" onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'datos' })}>
          Atrás
        </Button>
        <Button variant="primary" loading={createProgram.isPending} onClick={handleCrear}>
          Crear carrera
        </Button>
      </div>
    </Card>
  );
}

const FIELD_KEYS = [
  'name',
  'totalYears',
  'level',
  'teachingMode',
  'area',
  'usesCredits',
  'totalCreditsRequired',
  'price',
  'priceEffectiveFrom',
  'enrollmentFee',
  'totalHoursRequired',
  'awardedTitle',
  'graduationProfile',
  'admissionRequirements',
];

export function CarreraWizard() {
  const [state, dispatch] = useReducer(reducer, null, estadoInicial);
  const initial = estadoInicial();
  const dirty = FIELD_KEYS.some((key) => state[key] !== initial[key]);
  const { guardDialog } = useUnsavedChangesGuard(dirty);
  const navigate = useNavigate();
  const isDirector = useActiveRole().roleBase === 'director';
  const exitTo = isDirector ? '/oferta-academica' : '/gestion-academica?section=carreras';
  const breadcrumb = [{ label: isDirector ? 'Oferta académica' : 'Gestión académica', to: exitTo }, { label: 'Nueva carrera' }];

  function handleStepClick(paso) {
    if (paso !== 'datos' && countErrors(visibleBasicErrors(state)) > 0) {
      dispatch({ type: 'IR_A_PASO', paso: 'datos' });
      dispatch({ type: 'SHOW_ERRORS' });
      return;
    }
    dispatch({ type: 'IR_A_PASO', paso });
  }

  return (
    <PageContainer
      breadcrumb={breadcrumb}
      description="Completá los datos de la carrera en dos pasos. Queda como borrador hasta que la actives."
      title="Nueva carrera"
    >
      <div className="flex flex-col gap-4">
        <Stepper
          pasos={PASOS}
          pasoActual={state.paso}
          pasosVisitados={state.pasosVisitados}
          onStepClick={handleStepClick}
          compact
        />

        {state.paso === 'datos' && <Paso1Datos state={state} dispatch={dispatch} onCancel={() => navigate(exitTo)} />}
        {state.paso === 'contenido' && <Paso2Contenido state={state} dispatch={dispatch} />}
        {guardDialog}
      </div>
    </PageContainer>
  );
}
