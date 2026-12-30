import { useId } from 'react';
import { Lock, TriangleAlert } from 'lucide-react';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { useProgramAttendanceRegime } from '@/features/academic-structure/hooks/useProgramAttendanceRegime';
import {
  PER_CLASS,
  PER_HOUR,
  REGIME_LABELS,
  toRegimeDraft,
} from '@/features/academic-structure/lib/programAttendanceRegime';
import { cn } from '@/lib/utils';

const REGIME_OPTIONS = [
  { value: PER_CLASS, hint: 'Cada inasistencia pesa 1, sin importar cuánto dure la clase.' },
  { value: PER_HOUR, hint: 'Cada inasistencia pesa las horas cátedra de la clase: faltar a una de 2 h pesa el doble que a una de 1 h.' },
];

const READ_ONLY_TEXT = 'El régimen lo define la Dirección.';
const MINUTES_HINT = 'Sin valor por defecto: hasta cargarla, la carrera sigue por clase. Ejemplo: con 40, una clase de 19:00 a 20:20 pesa 2.';

export function RegimeOptions({ draft, savedRegime, minutesError, readOnly, onChange }) {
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

function RegimeContent({ query }) {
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
  return <RegimeReadOnly saved={query.data} />;
}

export function ProgramAttendanceRegimeCard({ programId }) {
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
      {!forbidden && <ReadOnlyNotice role="status">{READ_ONLY_TEXT}</ReadOnlyNotice>}
      <RegimeContent query={query} />
    </Card>
  );
}
