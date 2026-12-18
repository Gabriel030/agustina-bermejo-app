import { useEffect, useRef, useState } from 'react';
import { AlertCircle, Check } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Stepper } from '@/components/Stepper';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Switch } from '@/components/ui/switch';
import { useUnsavedChangesGuard } from '@/features/academic-structure';
import { describeError } from '@/api/describeError';
import { ShiftDayPreview } from '../components/ShiftDayPreview';
import { TimeRangeField } from '../components/TimeRangeField';
import { useSaveShiftRanges, useShiftRanges } from '../hooks/useShiftRanges';
import { SHIFT_LABELS } from '../lib/shifts';
import {
  SHIFT_ORDER,
  buildShiftChangeRows,
  moduleCount,
  sectionsLeftWithoutShift,
  shiftChangeCount,
  toDraft,
  toPayload,
  validateShiftDraft,
} from '../lib/shiftRanges';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

function ShiftRow({ shift, saved, value, error, onChange }) {
  const changed = ['active', 'startTime', 'endTime'].some((field) => saved[field] !== value[field]);
  const modules = moduleCount(value);
  const labelId = `shift-${shift}-label`;
  return (
    <div className="flex flex-col gap-3 py-4 lg:flex-row lg:items-start lg:justify-between">
      <div className="flex min-w-0 items-center gap-3 lg:w-64">
        <Switch
          id={`shift-${shift}-active`}
          checked={value.active}
          onCheckedChange={(active) => onChange({ active })}
          aria-labelledby={labelId}
        />
        <div className="flex min-w-0 flex-col gap-0.5 text-size-14">
          <span id={labelId} className="font-semibold text-ink">
            {SHIFT_LABELS[shift]}
            {changed && (
              <StatusPill tone="accent" icon={Check} className="ml-2 align-middle">
                Modificado
              </StatusPill>
            )}
          </span>
          <span className="text-size-12 text-ink-faint">{value.active ? 'Activado' : 'Apagado'}</span>
        </div>
      </div>
      <div className="flex flex-col gap-1.5 lg:flex-1">
        <TimeRangeField
          idPrefix={`shift-${shift}`}
          start={value.startTime}
          end={value.endTime}
          disabled={!value.active}
          invalid={Boolean(error)}
          onChange={onChange}
        />
        {value.active && !error && modules > 0 && (
          <span className="text-size-12 tabular-nums text-ink-faint">≈ {modules} módulos de 40 min</span>
        )}
        {value.active && error && (
          <span role="alert" className="flex items-center gap-1 text-size-12 font-medium text-danger">
            <AlertCircle className="size-3.5 shrink-0" aria-hidden="true" />
            {error}
          </span>
        )}
      </div>
    </div>
  );
}

function LoadingShifts() {
  return (
    <Card className="flex flex-col gap-5 p-5" aria-busy="true" aria-label="Cargando turnos">
      {SHIFT_ORDER.map((shift) => (
        <div key={shift} className="flex items-center gap-3">
          <Skeleton className="h-6 w-11" />
          <Skeleton className="h-10 w-36" />
          <Skeleton className="h-10 w-36" />
        </div>
      ))}
    </Card>
  );
}

function ShiftsEditor({ ranges }) {
  const save = useSaveShiftRanges();
  const saved = toDraft(ranges);
  const [edits, setEdits] = useState({});
  const [step, setStep] = useState('changes');
  const [saveError, setSaveError] = useState(null);
  const confirmHeadingRef = useRef(null);

  const draft = Object.fromEntries(SHIFT_ORDER.map((shift) => [shift, { ...saved[shift], ...edits[shift] }]));
  const changeCount = shiftChangeCount(saved, draft);
  const errors = validateShiftDraft(draft);
  const invalidCount = Object.keys(errors).length;
  const { guardDialog } = useUnsavedChangesGuard(
    changeCount > 0,
    `Tenés ${changeCount} ${changeCount === 1 ? 'cambio sin guardar' : 'cambios sin guardar'} en los turnos. Si salís ahora, se pierden.`,
  );

  useEffect(() => {
    if (step === 'confirm') confirmHeadingRef.current?.focus();
  }, [step]);

  function edit(shift, patch) {
    setEdits((current) => ({ ...current, [shift]: { ...current[shift], ...patch } }));
  }

  function discard() {
    setEdits({});
    toast.success('Cambios descartados');
  }

  function review() {
    if (invalidCount > 0 || changeCount === 0) return;
    setSaveError(null);
    setStep('confirm');
  }

  function backToChanges() {
    setStep('changes');
  }

  async function confirm() {
    setSaveError(null);
    try {
      await save.mutateAsync(toPayload(draft));
      setEdits({});
      setStep('changes');
      toast.success('Turnos guardados');
    } catch (error) {
      setSaveError({
        message: describeError(error, { fallback: 'No pudimos guardar los turnos. Probá de nuevo.' }).message,
        sections: sectionsLeftWithoutShift(error),
      });
    }
  }

  const stepper = (
    <Stepper
      pasos={STEPS}
      pasoActual={step}
      pasosVisitados={step === 'confirm' ? ['changes', 'confirm'] : ['changes']}
      onStepClick={(key) => key === 'changes' && !save.isPending && backToChanges()}
      compact
    />
  );

  if (step === 'confirm') {
    return (
      <>
        {stepper}
        {saveError && (
          <Notice tone="danger" role="alert" className="flex items-start gap-2 px-4 py-3 text-size-14">
            <AlertCircle className="mt-0.5 size-4 shrink-0 text-danger" aria-hidden="true" />
            <div className="flex flex-col gap-1">
              <span>{saveError.message} Tus cambios siguen acá.</span>
              {saveError.sections.length > 0 && (
                <>
                  <span className="font-semibold">Comisiones afectadas ({saveError.sections.length}):</span>
                  <ul className="list-disc pl-5">
                    {saveError.sections.map((name) => (
                      <li key={name}>{name}</li>
                    ))}
                  </ul>
                </>
              )}
            </div>
          </Notice>
        )}
        <Card className="flex flex-col gap-4 p-5">
          <h2 ref={confirmHeadingRef} tabIndex={-1} className="font-heading text-size-17 font-semibold text-ink outline-none">
            Qué cambia
          </h2>
          <ChangesTable rows={buildShiftChangeRows(saved, draft)} />
        </Card>
        <StickyActionBar
          compact="menu"
          aria-label="Confirmar los cambios"
          summary={`${changeCount} ${changeCount === 1 ? 'cambio' : 'cambios'}`}
          hint="Define la grilla de módulos de todas las comisiones."
          compactHint="Para todo el instituto"
          primary={{ label: 'Confirmar y guardar', loading: save.isPending, loadingLabel: 'Confirmar y guardar', onClick: confirm }}
          secondary={[{ key: 'back', label: 'Volver', disabled: save.isPending, onSelect: backToChanges }]}
        />
        {guardDialog}
      </>
    );
  }

  return (
    <>
      {stepper}
      <Card className="flex flex-col divide-y divide-border px-5 py-2">
        {SHIFT_ORDER.map((shift) => (
          <ShiftRow key={shift} shift={shift} saved={saved[shift]} value={draft[shift]} error={errors[shift]} onChange={(patch) => edit(shift, patch)} />
        ))}
      </Card>
      {errors.general && (
        <Notice tone="danger" role="alert" className="px-4 py-3">
          {errors.general}
        </Notice>
      )}
      <Card className="flex flex-col gap-3 p-5">
        <h2 className="font-heading text-size-15 font-semibold text-ink">Vista previa del día</h2>
        <ShiftDayPreview draft={draft} />
      </Card>
      <ChangesBar
        changeCount={changeCount}
        blockedReason={invalidCount > 0 ? 'Corregí los turnos marcados para poder revisar' : undefined}
        info="Primero revisás qué cambia y después confirmás. Si un cambio deja comisiones sin turno, no se guarda."
        onDiscard={discard}
        onReview={review}
      />
      {guardDialog}
    </>
  );
}

export function Shifts() {
  const query = useShiftRanges();
  return (
    <PageContainer title="Turnos" description="Franja horaria de cada turno. Define la grilla de módulos de las comisiones.">
      {query.isPending && <LoadingShifts />}
      {query.isError && <LoadErrorState error={query.error} onRetry={() => query.refetch()} resource="los turnos" distinguishForbidden backTo="/director/inicio" backLabel="el inicio" />}
      {query.data && <ShiftsEditor ranges={query.data} />}
    </PageContainer>
  );
}

export default Shifts;
