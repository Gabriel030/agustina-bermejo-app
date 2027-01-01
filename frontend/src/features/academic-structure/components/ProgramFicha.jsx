import { useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { TriangleAlert } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { toast } from '@/components/ui/toast-store';
import {
  EditingStatus,
  ElsewhereCard,
  FichaCard,
  FichaChangesBar,
  FichaHeaderActions,
  FichaReview,
  FichaSections,
  ReadField,
} from '@/features/academic-structure/components/OfferingFicha';
import { PriceStatusNotices, PriceStatusPill } from '@/features/academic-structure/components/PriceStatus';
import { RegimeOptions } from '@/features/academic-structure/components/ProgramAttendanceRegimeCard';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';
import { useProgramCohorts } from '@/features/academic-structure/hooks/useCohorts';
import { useCurriculumPlans } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { useFichaDraft } from '@/features/academic-structure/hooks/useFichaDraft';
import { usePriceStatus } from '@/features/academic-structure/hooks/useOfferingPrices';
import {
  useProgramAttendanceRegime,
  useSaveProgramAttendanceRegime,
} from '@/features/academic-structure/hooks/useProgramAttendanceRegime';
import { useUpdateProgram } from '@/features/academic-structure/hooks/usePrograms';
import { categoryLabel } from '@/features/academic-structure/lib/categoryOptions';
import { defaultPlanOf } from '@/features/academic-structure/lib/curriculumPlans';
import {
  PROGRAM_SECTIONS,
  buildChangeRows,
  changedFields,
  toProgramDraft,
  toProgramPayload,
  validateProgramDraft,
} from '@/features/academic-structure/lib/offeringDraft';
import { describeSaveError } from '@/features/academic-structure/lib/offeringForm';
import {
  PER_HOUR,
  REGIME_LABELS,
  buildRegimeChangeRows,
  isMinutesMissing,
  regimeChangeCount,
  toRegimeDraft,
  toRegimePayload,
  validateRegimeDraft,
} from '@/features/academic-structure/lib/programAttendanceRegime';
import { todayIsoDate } from '@/lib/billing';

const DATA_KEYS = PROGRAM_SECTIONS.flatMap((section) => section.fields.map((field) => field.key));

function RegimeSection({ query, editing, draft, minutesError, onChange }) {
  const saved = query.data;
  function content() {
    if (query.isPending) return <Skeleton className="h-10 w-full rounded-control" />;
    if (query.isError) {
      return <LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="el régimen de asistencia" />;
    }
    if (editing) {
      return <RegimeOptions draft={draft} savedRegime={saved.regime} minutesError={minutesError} onChange={onChange} />;
    }
    return (
      <>
        <dl className="grid grid-cols-1 gap-3.5 md:grid-cols-3">
          <ReadField label="Cómo se cuentan las inasistencias" value={REGIME_LABELS[saved.regime]} />
          {saved.regime === PER_HOUR && <ReadField label="Duración de la hora cátedra" value={`${saved.classHourMinutes} minutos`} />}
        </dl>
        <p className="text-size-12 text-ink-faint">
          {saved.regime === PER_HOUR
            ? 'Cada inasistencia pesa las horas cátedra de la clase.'
            : 'Cada inasistencia pesa 1, sin importar cuánto dure la clase.'}
        </p>
      </>
    );
  }
  return (
    <FichaCard title="Régimen de asistencia" description="Cómo cuentan las inasistencias en toda la carrera.">
      {content()}
    </FichaCard>
  );
}

function elsewhereRows({ program, programId, links, plans, cohorts }) {
  const plan = defaultPlanOf(plans.data ?? [], todayIsoDate());
  const describe = (query, value) => (query.isError ? 'No disponible' : query.isPending ? 'Cargando…' : value);
  const management = `/gestion-academica/carreras/${programId}`;
  const link = (to) => (links ? { to } : { note: 'Solo lectura' });
  const versions = plans.data?.length ?? 0;
  return [
    {
      label: 'Plan de estudios',
      value: describe(plans, plan ? `Versión ${plan.versionNumber} · ${plan.subjectCount} materias` : 'Sin plan cargado'),
      ...link(`${management}?tab=plan`),
    },
    {
      label: 'Versiones del plan',
      value: describe(plans, `${versions} ${versions === 1 ? 'versión' : 'versiones'}`),
      ...link(`${management}?tab=versiones`),
    },
    {
      label: 'Cohortes',
      value: describe(cohorts, cohorts.data?.map((cohort) => cohort.name).join(' · ') || 'Sin cohortes'),
      ...link(`${management}?tab=cohortes`),
    },
    {
      label: 'Estado y catálogo',
      value: `${program.status === 'INACTIVE' ? 'Inactiva' : 'Activa'} · ${program.visibleInCatalog ? 'En catálogo' : 'No publicada'}`,
      ...link(management),
    },
    {
      label: 'Reglas de aprobación',
      value: 'No son por carrera: se asignan a cada materia o comisión',
      ...(links ? { to: '/reglas-de-aprobacion' } : { note: 'Las define Dirección' }),
    },
    { label: 'Preceptores', value: 'Por comisión', below: true },
  ];
}

export function ProgramFicha({ programId, program, roleBase, canEdit, actions, back, children }) {
  const queryClient = useQueryClient();
  const regime = useProgramAttendanceRegime(programId);
  const plans = useCurriculumPlans(programId);
  const cohorts = useProgramCohorts(programId);
  const updateProgram = useUpdateProgram(programId);
  const saveRegime = useSaveProgramAttendanceRegime(programId);
  const priceStatus = usePriceStatus('programs', programId, { enabled: canEdit }).data;
  const [failure, setFailure] = useState(null);
  const [applying, setApplying] = useState(false);

  const base = { ...toProgramDraft(program), ...(regime.data && toRegimeDraft(regime.data)) };
  const ficha = useFichaDraft(base);
  const { draft, editing } = ficha;

  const dataFields = changedFields(PROGRAM_SECTIONS, base, draft);
  const regimeCount = regime.data ? regimeChangeCount(regime.data, draft) : 0;
  const changeCount = dataFields.length + regimeCount;
  const dataErrors = dataFields.length > 0 ? validateProgramDraft(draft) : {};
  const minutesError =
    regimeCount > 0 ? validateRegimeDraft(draft) ?? (isMinutesMissing(draft) ? 'Cargá la duración de la hora cátedra.' : null) : null;
  const errors = minutesError ? { ...dataErrors, minutes: minutesError } : dataErrors;
  const { guardDialog } = useUnsavedChangesGuard(editing && changeCount > 0);

  const rows = [
    ...buildChangeRows(dataFields, base, draft),
    ...(regimeCount > 0 ? buildRegimeChangeRows(regime.data, draft).filter((row) => !row.unchanged) : []),
  ];

  async function apply() {
    setFailure(null);
    setApplying(true);
    const failed = [];
    let applied = false;
    if (dataFields.length > 0) {
      try {
        const updated = await updateProgram.mutateAsync(toProgramPayload(draft));
        if (updated?.id) queryClient.setQueryData(['programs', programId], updated);
        ficha.forget(DATA_KEYS);
        applied = true;
      } catch (error) {
        failed.push({ what: 'los datos de la carrera', message: describeSaveError(error, 'Probá de nuevo.').message });
      }
    }
    if (regimeCount > 0) {
      try {
        await saveRegime.mutateAsync(toRegimePayload(draft));
        ficha.forget(['regime', 'minutes']);
        applied = true;
      } catch (error) {
        failed.push({ what: 'el régimen de asistencia', message: describeError(error, { fallback: 'Probá de nuevo.' }).message });
      }
    }
    setApplying(false);
    if (failed.length === 0) {
      ficha.stop();
      toast.success('Cambios aplicados');
      return;
    }
    setFailure({
      title: `No pudimos aplicar ${failed.map((item) => item.what).join(' ni ')}`,
      message: `${[...new Set(failed.map((item) => item.message))].join(' ')}${applied ? ' Lo demás sí quedó aplicado.' : ''}`,
    });
  }

  const years = `${program.totalYears} ${program.totalYears === 1 ? 'año' : 'años'}`;

  return (
    <PageContainer
      title={program.name}
      description={
        <span className="flex flex-wrap items-center gap-2">
          {`${years} · ${categoryLabel(program.area)}`}
          <PriceStatusPill status={priceStatus} />
          <EditingStatus editing={editing} readOnly={!canEdit} />
        </span>
      }
      back={back}
      action={!ficha.step && (canEdit || actions) && (
        <div className="flex flex-wrap gap-2 max-sm:w-full">
          {canEdit && <FichaHeaderActions ficha={ficha} hasChanges={changeCount > 0} />}
          {actions}
        </div>
      )}
    >
      <div className="flex flex-col gap-4">
        {ficha.step ? (
          <FichaReview
            ficha={{ ...ficha, setStep: (step) => { setFailure(null); ficha.setStep(step); } }}
            rows={rows}
            consequence={
              regimeCount > 0
                ? 'Se recalculan las inasistencias y el riesgo de los alumnos de todas las comisiones de la carrera. El historial de asistencia no se modifica.'
                : 'Los datos nuevos quedan vigentes al aplicar.'
            }
            failure={failure}
            applying={applying}
            onApply={apply}
          />
        ) : (
          <>
            <PriceStatusNotices
              status={priceStatus}
              approvalsPath={roleBase === 'director' ? '/aprobaciones/facturacion' : null}
              retry="Cargá uno nuevo desde Precios."
            />
            <FichaSections sections={PROGRAM_SECTIONS} base={base} draft={draft} editing={editing} errors={errors} onChange={ficha.change} />
            <RegimeSection query={regime} editing={editing} draft={draft} minutesError={minutesError} onChange={(patch) => Object.entries(patch).forEach(([key, value]) => ficha.change(key, value))} />
            {editing && regimeCount > 0 && draft.regime !== regime.data.regime && draft.regime !== PER_HOUR && (
              <Notice tone="warning" icon={TriangleAlert} title="Cambiar el régimen recalcula las inasistencias" role="note">
                Cambia el porcentaje y el riesgo de los alumnos de todas las comisiones. El historial no se modifica.
              </Notice>
            )}
            <ElsewhereCard
              editing={editing}
              rows={elsewhereRows({ program, programId, links: canEdit && roleBase === 'director', plans, cohorts })}
            />
            {children}
            <FichaChangesBar ficha={ficha} changeCount={changeCount} errors={errors} />
          </>
        )}
        {guardDialog}
      </div>
    </PageContainer>
  );
}
