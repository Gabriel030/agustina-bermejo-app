import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CalendarRange, TriangleAlert } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { DatePicker } from '@/components/DatePicker';
import { EmptyState } from '@/components/EmptyState';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PreceptorMultiSelect } from '@/components/PreceptorMultiSelect';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect } from '@/components/ui/native-select';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { toast } from '@/components/ui/toast-store';
import { useCreateCohort, useCreateProgramTermCohort, useProgramBillingTemplates } from '@/features/academic-structure/hooks/useCohorts';
import { useTerminos } from '@/features/academic-structure/hooks/useTerminos';
import { INTAKE_OPTIONS, termOptionLabel, validateCohortForm } from '@/features/academic-structure/lib/cohortForm';
import { useCan } from '@/hooks/useCan';
import { useMyModules } from '@/hooks/useMyModules';

const EMPTY_FORM = {
  sourceId: '',
  intake: '',
  admissionStart: '',
  admissionEnd: '',
  cursadaStart: '',
  entryFeeDiscount: '',
  responsiblePreceptorIds: [],
};

function describeCreationError(error, { intake, termYear }) {
  if (error?.code === 'PROGRAM_COHORT_ALREADY_EXISTS') {
    const intakeLabel = INTAKE_OPTIONS.find((option) => option.value === intake)?.label;
    return {
      title: `Ya existe una cohorte de ${intakeLabel} en el ciclo ${termYear}.`,
      message: 'Cambiá el semestre o el ciclo lectivo.',
    };
  }
  return { title: 'No se pudo crear la cohorte', message: describeError(error, { fallback: 'Probá de nuevo en un momento.' }).message };
}

function Field({ id, label, error, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children}
      <FieldError id={`${id}-error`}>{error}</FieldError>
    </div>
  );
}

function fieldProps(id, error) {
  return { id, 'aria-invalid': !!error || undefined, 'aria-describedby': error ? `${id}-error` : undefined };
}

function MissingTerms({ onClose }) {
  const navigate = useNavigate();
  const canManageTerms = useCan('academicstructure.manage_terms');
  return (
    <EmptyState
      icon={CalendarRange}
      title="Falta el ciclo lectivo"
      description="No hay ningún ciclo lectivo cargado."
      action={
        canManageTerms && (
          <Button
            type="button"
            variant="outline"
            onClick={() => {
              onClose();
              navigate('/periodos');
            }}
          >
            Ir a ciclos lectivos
          </Button>
        )
      }
    />
  );
}

function NuevaCohortForm({ programId, billingMode, onClose }) {
  const billingOff = billingMode === 'OFF';
  const templatesQuery = useProgramBillingTemplates(billingOff ? null : programId);
  const termsQuery = useTerminos();
  const createFromTemplate = useCreateCohort();
  const createFromTerm = useCreateProgramTermCohort();
  const [form, setForm] = useState(EMPTY_FORM);
  const [submitted, setSubmitted] = useState(false);
  const [serverError, setServerError] = useState(null);

  const terms = termsQuery.data ?? [];
  const templates = templatesQuery.data ?? [];
  const missingTemplates = !billingOff && templatesQuery.isSuccess && templates.length === 0;
  const pending = createFromTemplate.isPending || createFromTerm.isPending;
  const errors = submitted ? validateCohortForm(form, { billingMode }) : {};

  function change(field, value) {
    setServerError(null);
    setForm((current) => ({ ...current, [field]: value }));
  }

  function templateLabel(template) {
    const term = terms.find((candidate) => String(candidate.id) === String(template.termId));
    const yearLabel = term ? String(term.year) : `Término ${template.termId}`;
    return `${yearLabel} — ${template.recurringFeeInvoicesCount} cuotas`;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitted(true);
    setServerError(null);
    if (Object.keys(validateCohortForm(form, { billingMode })).length > 0) return;
    const { sourceId, entryFeeDiscount, responsiblePreceptorIds, ...dates } = form;
    try {
      if (billingOff) {
        await createFromTerm.mutateAsync({
          programId,
          termId: Number(sourceId),
          ...dates,
          ...(responsiblePreceptorIds.length > 0 ? { responsiblePreceptorIds } : {}),
        });
      } else {
        await createFromTemplate.mutateAsync({
          templateId: Number(sourceId),
          ...dates,
          responsiblePreceptorIds,
          ...(entryFeeDiscount !== '' ? { entryFeeDiscountPoints: Number(entryFeeDiscount) } : {}),
        });
      }
      toast.success('Cohorte creada.');
      onClose();
    } catch (error) {
      const termId = billingOff ? sourceId : templates.find((template) => String(template.id) === sourceId)?.termId;
      const termYear = terms.find((term) => String(term.id) === String(termId))?.year;
      setServerError(describeCreationError(error, { intake: form.intake, termYear }));
    }
  }

  if (billingOff && termsQuery.isLoading) {
    return <div className="px-4"><Skeleton rows={3} /></div>;
  }
  if (billingOff && termsQuery.isError) {
    return <LoadErrorState error={termsQuery.error} onRetry={termsQuery.refetch} resource="los ciclos lectivos" bare />;
  }
  if (billingOff && terms.length === 0) {
    return <MissingTerms onClose={onClose} />;
  }

  const sourceLabel = billingOff ? 'Ciclo lectivo' : 'Cobro';

  return (
    <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
      <div className="flex flex-1 flex-col gap-4 overflow-auto px-4 pb-4">
        {serverError && (
          <Notice tone="danger" icon={TriangleAlert} role="alert" title={serverError.title}>
            {serverError.message}
          </Notice>
        )}
        {missingTemplates && (
          <Notice tone="warning">
            Esta carrera todavía no tiene un año lectivo configurado, que define cuántas cuotas se facturan en el año.
            Dirección tiene que cargarla antes de abrir una cohorte.
          </Notice>
        )}
        <div className="grid gap-3 sm:grid-cols-2">
          <Field id="cohort-source" label={sourceLabel} error={errors.sourceId}>
            <NativeSelect {...fieldProps('cohort-source', errors.sourceId)} value={form.sourceId} onChange={(e) => change('sourceId', e.target.value)}>
              <option value="">Seleccioná</option>
              {billingOff
                ? terms.map((term) => (
                    <option key={term.id} value={term.id}>
                      {termOptionLabel(term, terms)}
                    </option>
                  ))
                : templates.map((template) => (
                    <option key={template.id} value={template.id}>
                      {templateLabel(template)}
                    </option>
                  ))}
            </NativeSelect>
          </Field>
          <Field id="cohort-intake" label="Semestre de ingreso" error={errors.intake}>
            <NativeSelect {...fieldProps('cohort-intake', errors.intake)} value={form.intake} onChange={(e) => change('intake', e.target.value)}>
              <option value="">Seleccioná</option>
              {INTAKE_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </NativeSelect>
          </Field>
        </div>
        <div className="grid gap-3 sm:grid-cols-2">
          <Field id="cohort-admission-start" label="Inicio de admisión" error={errors.admissionStart}>
            <DatePicker {...fieldProps('cohort-admission-start', errors.admissionStart)} value={form.admissionStart} onChange={(value) => change('admissionStart', value)} />
          </Field>
          <Field id="cohort-admission-end" label="Fin de admisión" error={errors.admissionEnd}>
            <DatePicker {...fieldProps('cohort-admission-end', errors.admissionEnd)} value={form.admissionEnd} onChange={(value) => change('admissionEnd', value)} />
          </Field>
        </div>
        <Field id="cohort-cursada-start" label="Inicio de cursada" error={errors.cursadaStart}>
          <DatePicker {...fieldProps('cohort-cursada-start', errors.cursadaStart)} value={form.cursadaStart} onChange={(value) => change('cursadaStart', value)} />
        </Field>
        <PreceptorMultiSelect
          label="Responsable"
          optional={billingOff}
          value={form.responsiblePreceptorIds}
          onChange={(ids) => change('responsiblePreceptorIds', ids)}
          disabled={pending}
          error={errors.responsiblePreceptorIds}
          hint={billingOff ? 'Hace falta para abrir la cohorte.' : 'Preceptor de toda la cohorte'}
        />
        {!billingOff && (
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="cohort-entry-fee-discount">Descuento de la matrícula de ingreso (%)</Label>
            <Input
              id="cohort-entry-fee-discount"
              type="number"
              min="0"
              max="100"
              step="0.01"
              value={form.entryFeeDiscount}
              onChange={(e) => change('entryFeeDiscount', e.target.value)}
              placeholder={form.intake === 'SECOND' ? '50 (por defecto)' : '0 (sin descuento)'}
            />
            <p className="text-size-12 text-ink-faint">
              Si lo dejás vacío se usa el valor por defecto: 50% para el 2do semestre y sin descuento para el 1er semestre.
            </p>
          </div>
        )}
      </div>
      <SheetFooter className="flex-row justify-end gap-2 border-t border-border p-4">
        <Button type="button" variant="ghost" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="submit" variant="primary" loading={pending} disabled={missingTemplates}>
          Crear cohorte
        </Button>
      </SheetFooter>
    </form>
  );
}

export function NuevaCohortSheet({ open, onClose, programId, programName }) {
  const { billingMode } = useMyModules();

  return (
    <Sheet open={open} onOpenChange={(isOpen) => !isOpen && onClose()}>
      <SheetContent className="gap-0 p-0 sm:max-w-md">
        <SheetHeader>
          <SheetTitle>Nueva cohorte de ingreso</SheetTitle>
          <SheetDescription>{programName ?? 'Grupo de ingresantes de la carrera.'}</SheetDescription>
        </SheetHeader>
        {open && billingMode && <NuevaCohortForm programId={programId} billingMode={billingMode} onClose={onClose} />}
      </SheetContent>
    </Sheet>
  );
}
