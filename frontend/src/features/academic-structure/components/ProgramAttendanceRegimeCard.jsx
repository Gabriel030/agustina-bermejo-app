import { useEffect, useId, useRef, useState } from 'react';
import { AlertCircle, Lock, TriangleAlert } from 'lucide-react';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import {
  useProgramAttendanceRegime,
  useSaveProgramAttendanceRegime,
} from '@/features/academic-structure/hooks/useProgramAttendanceRegime';
import {
  PER_CLASS,
  PER_HOUR,
  REGIME_LABELS,
  buildRegimeChangeRows,
  regimeChangeCount,
  toRegimeDraft,
  toRegimePayload,
  validateRegimeDraft,
} from '@/features/academic-structure/lib/programAttendanceRegime';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const REGIME_OPTIONS = [
  { value: PER_CLASS, hint: 'Cada clase con inasistencia suma una, dure lo que dure.' },
  { value: PER_HOUR, hint: 'Cada inasistencia pesa según cuántas horas cátedra dura la clase.' },
];

const READ_ONLY_TEXT = 'El régimen de asistencia lo define el Director.';

function describeCurrent(saved) {
  return saved.regime === PER_HOUR
    ? `${REGIME_LABELS[PER_HOUR]} (hora cátedra de ${saved.classHourMinutes} min)`
    : REGIME_LABELS[PER_CLASS];
}

function RegimeOptions({ draft, minutesError, onChange }) {
  const fieldId = useId();
  return (
    <div className="flex flex-col gap-3">
      <RadioGroup value={draft.regime} onValueChange={(regime) => onChange({ regime })} aria-label="Régimen de asistencia" className="gap-3">
        {REGIME_OPTIONS.map((option) => (
          <Label key={option.value} htmlFor={`${fieldId}-${option.value}`} className="w-auto cursor-pointer items-start gap-2.5">
            <RadioGroupItem id={`${fieldId}-${option.value}`} value={option.value} className="mt-0.5" />
            <span className="flex flex-col">
              <b className="text-size-13-5">{REGIME_LABELS[option.value]}</b>
              <span className="text-size-12-5 font-normal text-ink-soft">{option.hint}</span>
            </span>
          </Label>
        ))}
      </RadioGroup>
      {draft.regime === PER_HOUR && (
        <div className="flex max-w-xs flex-col gap-1.5 pl-6">
          <Label htmlFor={`${fieldId}-minutes`}>Duración de la hora cátedra (minutos)</Label>
          <Input
            id={`${fieldId}-minutes`}
            inputMode="numeric"
            autoComplete="off"
            className="w-28"
            value={draft.minutes}
            aria-invalid={minutesError ? 'true' : undefined}
            aria-describedby={minutesError ? `${fieldId}-minutes-error` : `${fieldId}-minutes-hint`}
            onChange={(event) => onChange({ minutes: event.target.value })}
          />
          {minutesError ? (
            <FieldError id={`${fieldId}-minutes-error`}>{minutesError}</FieldError>
          ) : (
            <p id={`${fieldId}-minutes-hint`} className="text-size-12 text-ink-faint">Entre 1 y 240 minutos.</p>
          )}
        </div>
      )}
    </div>
  );
}

function RegimeEditor({ programId, saved }) {
  const save = useSaveProgramAttendanceRegime(programId);
  const [draft, setDraft] = useState(() => toRegimeDraft(saved));
  const [step, setStep] = useState('changes');
  const [saveError, setSaveError] = useState(null);
  const confirmHeadingRef = useRef(null);

  const changeCount = regimeChangeCount(saved, draft);
  const minutesError = validateRegimeDraft(draft);

  useEffect(() => {
    if (step === 'confirm') confirmHeadingRef.current?.focus();
  }, [step]);

  function edit(patch) {
    setDraft((current) => ({ ...current, ...patch }));
  }

  function discard() {
    setDraft(toRegimeDraft(saved));
    toast.success('Cambios descartados');
  }

  function review() {
    if (minutesError || changeCount === 0) return;
    setSaveError(null);
    setStep('confirm');
  }

  async function confirm() {
    setSaveError(null);
    try {
      const updated = await save.mutateAsync(toRegimePayload(draft));
      setDraft(toRegimeDraft(updated));
      setStep('changes');
      toast.success('Régimen de asistencia guardado');
    } catch (error) {
      setSaveError(describeError(error, { fallback: 'No pudimos guardar el régimen de asistencia. Probá de nuevo.' }).message);
    }
  }

  const stepper = (
    <Stepper
      pasos={STEPS}
      pasoActual={step}
      pasosVisitados={step === 'confirm' ? ['changes', 'confirm'] : ['changes']}
      onStepClick={(key) => key === 'changes' && !save.isPending && setStep('changes')}
      compact
    />
  );

  if (step === 'confirm') {
    return (
      <>
        {stepper}
        <h3 ref={confirmHeadingRef} tabIndex={-1} className="font-heading text-size-15 font-semibold text-ink outline-none">
          Qué cambia
        </h3>
        <ChangesTable rows={buildRegimeChangeRows(saved, draft)} />
        <Notice tone="warning" icon={TriangleAlert} title="Afecta a las inasistencias ya registradas" role="note">
          Las inasistencias ya cargadas en esta carrera se vuelven a calcular con el régimen nuevo. El porcentaje de inasistencias de cada alumno puede cambiar, y con él quién queda libre.
        </Notice>
        {saveError && (
          <Notice tone="danger" icon={AlertCircle} title="No pudimos guardar el régimen" role="alert">
            {saveError} Tus cambios siguen acá.
          </Notice>
        )}
        <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="outline" className="min-h-11 md:min-h-9" disabled={save.isPending} onClick={() => setStep('changes')}>
            Volver
          </Button>
          <Button type="button" className="min-h-11 md:min-h-9" loading={save.isPending} onClick={confirm}>
            Confirmar y guardar
          </Button>
        </div>
      </>
    );
  }

  return (
    <>
      {stepper}
      <RegimeOptions draft={draft} minutesError={minutesError} onChange={edit} />
      <ChangesBar
        changeCount={changeCount}
        blockedReason={minutesError ? 'Corregí la duración de la hora cátedra para poder revisar' : undefined}
        info="Primero revisás qué cambia y después confirmás. El régimen nuevo se aplica también a las inasistencias ya registradas."
        onDiscard={discard}
        onReview={review}
      />
    </>
  );
}

function ForbiddenRegime() {
  return (
    <Notice tone="neutral" icon={Lock} title="Sin acceso" role="status">
      No tenés permiso para ver el régimen de asistencia de esta carrera. Lo define el Director.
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
    return <p className="text-size-14 font-semibold text-ink">{describeCurrent(query.data)}</p>;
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
        <p className="text-size-12-5 text-ink-soft">Cómo se cuentan las inasistencias de los alumnos de esta carrera.</p>
      </div>
      <RegimeContent programId={programId} canEdit={canEdit} query={query} />
      {!canEdit && !forbidden && <ReadOnlyNotice role="status">{READ_ONLY_TEXT}</ReadOnlyNotice>}
    </Card>
  );
}
