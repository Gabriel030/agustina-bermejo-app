import { useId, useState } from 'react';
import { AlertCircle, Lock, TriangleAlert } from 'lucide-react';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { PlanVersionDialogShell } from '@/features/academic-structure/components/plan-versions/PlanVersionDialogShell';
import {
  useProgramAttendanceRegime,
  useSaveProgramAttendanceRegime,
} from '@/features/academic-structure/hooks/useProgramAttendanceRegime';
import {
  PER_CLASS,
  PER_HOUR,
  REGIME_LABELS,
  applyRegimeQuestion,
  buildRegimeChangeRows,
  isMinutesMissing,
  regimeChangeCount,
  toRegimeDraft,
  toRegimePayload,
  validateRegimeDraft,
} from '@/features/academic-structure/lib/programAttendanceRegime';
import { cn } from '@/lib/utils';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const REGIME_OPTIONS = [
  { value: PER_CLASS, hint: 'Cada inasistencia pesa 1, sin importar cuánto dure la clase.' },
  { value: PER_HOUR, hint: 'Cada inasistencia pesa las horas cátedra de la clase: faltar a una de 2 h pesa el doble que a una de 1 h.' },
];

const ACTION_BUTTON = 'min-h-11 md:min-h-8';
const READ_ONLY_TEXT = 'El régimen lo define la Dirección.';
const MINUTES_HINT = 'Sin valor por defecto: hasta cargarla, la carrera sigue por clase. Ejemplo: con 40, una clase de 19:00 a 20:20 pesa 2.';

function RegimeOptions({ draft, savedRegime, minutesError, readOnly, onChange }) {
  const fieldId = useId();
  const legendId = `${fieldId}-legend`;
  return (
    <div className="flex flex-col gap-3">
      <p id={legendId} className="font-heading text-size-14 font-bold text-ink">
        Cómo se cuentan las inasistencias
      </p>
      <RadioGroup value={draft.regime} onValueChange={(regime) => onChange({ regime })} aria-labelledby={legendId} disabled={readOnly} className="gap-2.5">
        {REGIME_OPTIONS.map((option) => (
          <Label
            key={option.value}
            htmlFor={`${fieldId}-${option.value}`}
            className={cn(
              'w-auto items-start gap-2.5 rounded-control border border-border p-3',
              readOnly ? 'cursor-not-allowed' : 'cursor-pointer',
              draft.regime === option.value && 'border-primary bg-accent-soft',
            )}
          >
            <RadioGroupItem id={`${fieldId}-${option.value}`} value={option.value} className="mt-0.5" />
            <span className="flex flex-col gap-1">
              <span className="flex flex-wrap items-center gap-2">
                <b className="text-size-13-5">{REGIME_LABELS[option.value]}</b>
                {savedRegime === option.value && <StatusPill tone="neutral" icon={null}>Vigente</StatusPill>}
              </span>
              <span className="text-size-12-5 font-normal text-ink-soft">{option.hint}</span>
            </span>
          </Label>
        ))}
      </RadioGroup>
      {draft.regime === PER_HOUR && (
        <div className="flex max-w-xs flex-col gap-1.5">
          <Label htmlFor={`${fieldId}-minutes`}>Duración de la hora cátedra (minutos)</Label>
          <Input
            id={`${fieldId}-minutes`}
            inputMode="numeric"
            autoComplete="off"
            className="w-28"
            placeholder="Ej.: 40"
            value={draft.minutes}
            readOnly={readOnly}
            disabled={readOnly}
            aria-invalid={minutesError ? 'true' : undefined}
            aria-describedby={minutesError ? `${fieldId}-minutes-error` : `${fieldId}-minutes-hint`}
            onChange={(event) => onChange({ minutes: event.target.value })}
          />
          {minutesError ? (
            <FieldError id={`${fieldId}-minutes-error`}>{minutesError}</FieldError>
          ) : (
            <p id={`${fieldId}-minutes-hint`} className="text-size-12 text-ink-faint">{MINUTES_HINT}</p>
          )}
        </div>
      )}
      {draft.regime === PER_HOUR && !readOnly && (
        <Notice tone="warning" icon={TriangleAlert} title="Cambiar el régimen recalcula las inasistencias" role="note">
          Cambia el porcentaje y el riesgo de los alumnos de todas las comisiones de la carrera. El historial de asistencia no se modifica.
        </Notice>
      )}
    </div>
  );
}

function RegimeConfirmDialog({ saved, draft, onClose, onApplied, save }) {
  const [step, setStep] = useState('changes');
  const [saveError, setSaveError] = useState(null);

  async function apply() {
    setSaveError(null);
    try {
      const updated = await save.mutateAsync(toRegimePayload(draft));
      onApplied(updated);
    } catch (error) {
      setSaveError(describeError(error, { fallback: 'No pudimos aplicar el régimen de asistencia. Probá de nuevo.' }).message);
    }
  }

  function goBack() {
    setSaveError(null);
    setStep('changes');
  }

  const footer =
    step === 'changes' ? (
      <>
        <Button type="button" variant="outline" className={ACTION_BUTTON} onClick={onClose}>
          Cancelar
        </Button>
        <Button type="button" variant="primary" className={ACTION_BUTTON} onClick={() => setStep('confirm')}>
          Siguiente
        </Button>
      </>
    ) : (
      <>
        <Button type="button" variant="outline" className={ACTION_BUTTON} disabled={save.isPending} onClick={goBack}>
          Volver
        </Button>
        <Button type="button" variant="primary" className={ACTION_BUTTON} loading={save.isPending} onClick={apply}>
          Aplicar régimen
        </Button>
      </>
    );

  return (
    <PlanVersionDialogShell
      title={step === 'changes' ? 'Cambios del régimen' : applyRegimeQuestion(draft)}
      description={`Paso ${step === 'changes' ? 1 : 2} de 2`}
      busy={save.isPending}
      onClose={onClose}
      footer={footer}
    >
      <Stepper pasos={STEPS} pasoActual={step} />
      {step === 'changes' ? (
        <ChangesTable rows={buildRegimeChangeRows(saved, draft)} />
      ) : (
        <p className="text-size-13 text-ink-soft">
          Se recalculan las inasistencias y el riesgo de los alumnos de todas las comisiones de la carrera. El historial de asistencia no se modifica.
        </p>
      )}
      {saveError && (
        <Notice tone="danger" icon={AlertCircle} title="No pudimos aplicar el régimen" role="alert">
          {saveError} Tus cambios siguen acá.
        </Notice>
      )}
    </PlanVersionDialogShell>
  );
}

function reviewBlockedReason(draft, minutesError) {
  if (minutesError) return 'Corregí la duración de la hora cátedra para poder revisar';
  if (isMinutesMissing(draft)) return 'Cargá la duración de la hora cátedra para poder revisar';
  return undefined;
}

function RegimeEditor({ programId, saved }) {
  const save = useSaveProgramAttendanceRegime(programId);
  const [draft, setDraft] = useState(() => toRegimeDraft(saved));
  const [confirming, setConfirming] = useState(false);

  const changeCount = regimeChangeCount(saved, draft);
  const minutesError = validateRegimeDraft(draft);
  const blockedReason = reviewBlockedReason(draft, minutesError);

  function edit(patch) {
    setDraft((current) => ({ ...current, ...patch }));
  }

  function discard() {
    setDraft(toRegimeDraft(saved));
    toast.success('Cambios descartados');
  }

  function review() {
    if (blockedReason || changeCount === 0) return;
    setConfirming(true);
  }

  function applied(updated) {
    setDraft(toRegimeDraft(updated));
    setConfirming(false);
    toast.success('Régimen aplicado', { description: 'Las inasistencias de la carrera se recalcularon.' });
  }

  return (
    <>
      <RegimeOptions draft={draft} savedRegime={saved.regime} minutesError={minutesError} onChange={edit} />
      <ChangesBar
        changeCount={changeCount}
        blockedReason={blockedReason}
        info="Los cambios no se aplican hasta que los confirmás."
        onDiscard={discard}
        onReview={review}
      />
      {confirming && <RegimeConfirmDialog saved={saved} draft={draft} save={save} onClose={() => setConfirming(false)} onApplied={applied} />}
    </>
  );
}

function RegimeReadOnly({ saved }) {
  return (
    <>
      <RegimeOptions draft={toRegimeDraft(saved)} savedRegime={saved.regime} readOnly onChange={() => {}} />
      <ChangesBar readOnly changeCount={0} />
    </>
  );
}

function ForbiddenRegime() {
  return (
    <Notice tone="neutral" icon={Lock} title="Sin acceso" role="status">
      No tenés permiso para ver el régimen de asistencia de esta carrera. Lo define la Dirección.
    </Notice>
  );
}

function RegimeContent({ programId, canEdit, query }) {
  if (query.isPending) {
    return (
      <div aria-busy="true" aria-label="Cargando régimen de asistencia" className="flex flex-col gap-2">
        <Skeleton className="h-5 w-48" />
        <Skeleton className="h-5 w-64" />
      </div>
    );
  }
  if (query.isError) {
    if (query.error?.status === 403) return <ForbiddenRegime />;
    return <LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="el régimen de asistencia" />;
  }
  if (!canEdit) {
    return <RegimeReadOnly saved={query.data} />;
  }
  return <RegimeEditor programId={programId} saved={query.data} />;
}

export function ProgramAttendanceRegimeCard({ programId, canEdit }) {
  const query = useProgramAttendanceRegime(programId);
  const headingId = useId();
  const forbidden = query.error?.status === 403;
  return (
    <Card role="region" aria-labelledby={headingId} className="flex flex-col gap-4 p-4 md:p-5">
      <div className="flex flex-col gap-1">
        <h2 id={headingId} className="font-heading text-size-15 font-semibold text-ink">
          Régimen de asistencia
        </h2>
        <p className="text-size-12-5 text-ink-soft">Cómo cuentan las inasistencias de los alumnos de toda la carrera.</p>
      </div>
      {!canEdit && !forbidden && <ReadOnlyNotice role="status">{READ_ONLY_TEXT}</ReadOnlyNotice>}
      <RegimeContent programId={programId} canEdit={canEdit} query={query} />
    </Card>
  );
}
