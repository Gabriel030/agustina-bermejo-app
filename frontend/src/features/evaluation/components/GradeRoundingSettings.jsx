import { useState } from 'react';
import { AlertCircle, Check } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { ChangesTable } from '@/components/ChangesTable';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { ChoiceChip } from '@/components/ChoiceChip';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useChangeGradeRounding, useGradeRounding } from '../hooks/useGradeRounding';
import {
  CONFIGURE_GRADE_ROUNDING_PERMISSION,
  FINAL_DECIMALS_OPTIONS,
  GRADE_ROUNDING_MODES,
  GRADE_ROUNDING_MODE_LABEL,
  GRADE_ROUNDING_SOURCE_LABEL,
  courseworkExamples,
  effectiveYearOptions,
  finalExample,
  gradeRoundingChangeRows,
  gradeRoundingDraft,
  gradeRoundingPayload,
  hasGradeRoundingChanges,
} from '../lib/gradeRounding';

function ModeChoice({ id, label, value, onChange }) {
  return (
    <div className="flex flex-col gap-2">
      <span id={id} className="text-size-13 font-semibold text-ink">
        {label}
      </span>
      <div role="group" aria-labelledby={id} className="flex flex-wrap gap-2">
        {GRADE_ROUNDING_MODES.map((mode) => (
          <ChoiceChip key={mode.value} shape="pill" className="min-h-11 md:min-h-8" selected={value === mode.value} onClick={() => onChange(mode.value)}>
            {mode.label}
          </ChoiceChip>
        ))}
      </div>
    </div>
  );
}

function ScheduledChanges({ inForce, settings }) {
  const scheduled = settings.filter((setting) => setting.effectiveFromYear > inForce.year);
  if (scheduled.length === 0) return null;
  return (
    <ul aria-label="Cambios programados" className="flex flex-col gap-1.5">
      {scheduled.map((setting) => (
        <li key={setting.effectiveFromYear} className="flex flex-wrap items-center gap-2 text-size-13 text-ink-soft">
          <StatusPill tone="accent">Desde {setting.effectiveFromYear}</StatusPill>
          <span>
            Cursada: {GRADE_ROUNDING_MODE_LABEL[setting.courseworkMode].toLowerCase()} · Final: {GRADE_ROUNDING_MODE_LABEL[setting.finalMode].toLowerCase()}
          </span>
        </li>
      ))}
    </ul>
  );
}

function GradeRoundingEditor({ overview, subjectId, idPrefix }) {
  const change = useChangeGradeRounding({ subjectId });
  const { inForce, settings } = overview;
  const [edits, setEdits] = useState({});
  const [reviewing, setReviewing] = useState(false);
  const [saveError, setSaveError] = useState(null);
  const draft = { ...gradeRoundingDraft(inForce), ...edits };
  const changed = hasGradeRoundingChanges(inForce, draft);
  const [firstCoursework, secondCoursework] = courseworkExamples(draft.courseworkMode);
  const example = finalExample(draft.finalMode, draft.finalDecimals);

  function edit(changes) {
    setEdits((current) => ({ ...current, ...changes }));
    setSaveError(null);
  }

  function discard() {
    setEdits({});
    setReviewing(false);
    setSaveError(null);
  }

  async function apply() {
    setSaveError(null);
    try {
      await change.mutateAsync({ effectiveFromYear: draft.effectiveFromYear, ...gradeRoundingPayload(draft, inForce) });
      setEdits({});
      setReviewing(false);
      toast.success('Redondeo de notas guardado.');
    } catch (error) {
      setSaveError(describeError(error).message);
    }
  }

  const errorNotice = saveError && (
    <Notice tone="danger" icon={AlertCircle} role="alert">
      {saveError} Tus cambios siguen acá.
    </Notice>
  );

  if (reviewing) {
    return (
      <>
        {errorNotice}
        <section aria-label="Cambios de redondeo" className="flex flex-col gap-3">
          <h3 className="font-heading text-size-14 font-semibold text-ink">Cambios de redondeo por aplicar</h3>
          <ChangesTable rows={gradeRoundingChangeRows(inForce, draft)} />
        </section>
        <div className="flex flex-wrap items-center justify-end gap-2">
          <span className="mr-auto text-size-13 text-ink-soft">Revisá antes de aplicar</span>
          <Button type="button" variant="outline" className="min-h-11 md:min-h-8" disabled={change.isPending} onClick={() => setReviewing(false)}>
            Volver
          </Button>
          <Button type="button" variant="primary" className="min-h-11 md:min-h-8" loading={change.isPending} onClick={apply}>
            Aplicar cambio
          </Button>
        </div>
      </>
    );
  }

  return (
    <>
      {errorNotice}
      <div className="flex flex-wrap items-center gap-2 text-size-13 text-ink-soft">
        <StatusPill tone={inForce.source === 'DEFAULT' ? 'neutral' : 'accent'}>{GRADE_ROUNDING_SOURCE_LABEL[inForce.source]}</StatusPill>
        <span>Rige en el ciclo lectivo {inForce.year}</span>
      </div>
      <ScheduledChanges inForce={inForce} settings={settings} />
      <ModeChoice id={`${idPrefix}-coursework`} label="Nota final de cursada" value={draft.courseworkMode} onChange={(courseworkMode) => edit({ courseworkMode })} />
      <p className="text-size-14 text-ink-soft">
        Con este redondeo, {firstCoursework.entered} se guarda como <b className="tabular-nums text-ink">{firstCoursework.stored}</b> y {secondCoursework.entered} como{' '}
        <b className="tabular-nums text-ink">{secondCoursework.stored}</b>.
      </p>
      <ModeChoice id={`${idPrefix}-final`} label="Nota del examen final" value={draft.finalMode} onChange={(finalMode) => edit({ finalMode })} />
      {draft.finalMode === 'NONE' && (
        <div className="flex flex-col gap-1.5">
          <Label htmlFor={`${idPrefix}-decimals`}>Decimales del examen final</Label>
          <NativeSelect
            id={`${idPrefix}-decimals`}
            className="w-28 [&_select]:h-11 md:[&_select]:h-8"
            value={String(draft.finalDecimals)}
            onChange={(event) => edit({ finalDecimals: Number(event.target.value) })}
          >
            {FINAL_DECIMALS_OPTIONS.map((decimals) => (
              <NativeSelectOption key={decimals} value={String(decimals)}>
                {decimals}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
      )}
      <p className="text-size-14 text-ink-soft">
        {example.entered} en el acta se guarda como <b className="tabular-nums text-ink">{example.stored}</b>.
      </p>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor={`${idPrefix}-year`}>Rige desde</Label>
        <NativeSelect
          id={`${idPrefix}-year`}
          className="w-52 [&_select]:h-11 md:[&_select]:h-8"
          value={String(draft.effectiveFromYear)}
          onChange={(event) => edit({ effectiveFromYear: Number(event.target.value) })}
        >
          {effectiveYearOptions(inForce).map((year) => (
            <NativeSelectOption key={year} value={String(year)}>
              Ciclo lectivo {year}
            </NativeSelectOption>
          ))}
        </NativeSelect>
        <p className="text-size-12 text-ink-faint">Los cierres ya confirmados conservan su redondeo.</p>
      </div>
      <div className="flex flex-wrap items-center justify-end gap-2">
        <span className="mr-auto text-size-13 text-ink-soft">{changed ? '1 cambio en el redondeo' : 'Sin cambios en el redondeo'}</span>
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8" disabled={!changed} onClick={discard}>
          Descartar cambios de redondeo
        </Button>
        <Button type="button" variant="primary" className="min-h-11 md:min-h-8" disabled={!changed} onClick={() => setReviewing(true)}>
          Revisar y aplicar
        </Button>
      </div>
    </>
  );
}

export function useCanConfigureGradeRounding() {
  const { permissionCodes } = useMyPermissions();
  return {
    resolved: permissionCodes !== null,
    allowed: permissionCodes?.has(CONFIGURE_GRADE_ROUNDING_PERMISSION) ?? false,
  };
}

export function GradeRoundingSettings({ subjectId = null, hideWithoutPermission = false, idPrefix = 'grade-rounding' }) {
  const { resolved, allowed } = useCanConfigureGradeRounding();
  const query = useGradeRounding({ subjectId, enabled: allowed });

  if (resolved && !allowed) {
    if (hideWithoutPermission) return null;
    return <ReadOnlyNotice>Para ver y cambiar el redondeo de notas hace falta el permiso de configuración de redondeo.</ReadOnlyNotice>;
  }
  if (query.isError) {
    return <LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="el redondeo de notas" distinguishForbidden />;
  }
  if (!query.data) {
    return (
      <div className="flex flex-col gap-3" role="status" aria-label="Cargando redondeo de notas">
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
      </div>
    );
  }
  return <GradeRoundingEditor overview={query.data} subjectId={subjectId} idPrefix={idPrefix} />;
}
