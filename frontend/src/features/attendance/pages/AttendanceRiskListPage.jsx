import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CircleCheck, Lock, Search, SlidersHorizontal, TriangleAlert } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { GlassCard } from '@/components/GlassCard';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Notice } from '@/components/Notice';
import { Paginador } from '@/components/Paginador';
import { InfoTip } from '@/components/charts/InfoTip';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { useRoleBasePath, usePrograms, useTerminos } from '@/features/academic-structure';
import { buildAttendanceRiskColumns } from '@/features/attendance/components/attendanceRiskColumns';
import { useAttendanceRiskCount, useAttendanceRiskList } from '@/features/attendance/hooks/useAttendanceRisk';
import { ATTENDANCE_RISK_PAGE_SIZE, readAttendanceRiskFilters } from '@/features/attendance/lib/attendanceRiskList';

const PAGE_TITLE = 'Alumnos en riesgo';
const PAGE_DESCRIPTION = 'Por porcentaje de inasistencias, de mayor a menor';
const FILTERS_ID = 'attendance-risk-filters';

const PAGE_HELP = (
  <InfoTip label="Qué es esta pantalla">
    Alumnos con inasistencias por encima del 80 % del máximo permitido en su materia. Se calcula al consultar, no se guarda.
  </InfoTip>
);

function AttendanceRiskForbidden({ basePath }) {
  return (
    <GlassCard className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState
        icon={<Lock className="size-8 text-ink-faint" aria-hidden="true" />}
        title="No tenés permiso para ver este listado"
        action={
          <Button asChild variant="outline">
            <Link to={`${basePath}/inicio`}>Ir a Inicio</Link>
          </Button>
        }
      />
    </GlassCard>
  );
}

function AttendanceRiskLoadError({ onRetry }) {
  return (
    <GlassCard className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState
        icon={<TriangleAlert className="size-8 text-danger-ink" aria-hidden="true" />}
        title="No pudimos cargar el listado"
        description="Revisá tu conexión y volvé a intentarlo."
        action={
          <Button variant="outline" onClick={onRetry}>
            Reintentar
          </Button>
        }
      />
    </GlassCard>
  );
}

function selectorsFailureMessage(programsFailed, termsFailed) {
  if (programsFailed && termsFailed) return 'No pudimos cargar las carreras ni los períodos.';
  if (programsFailed) return 'No pudimos cargar las carreras. Podés filtrar por período y estado.';
  return 'No pudimos cargar los períodos. Podés filtrar por carrera y estado.';
}

function AttendanceRiskEmptyWithoutRisk() {
  return (
    <EmptyState
      icon={<CircleCheck className="size-8 text-success-ink" aria-hidden="true" />}
      title="Ningún alumno en riesgo"
      description="Ninguna inscripción supera el 80 % del máximo permitido."
    />
  );
}

export function AttendanceRiskListPage() {
  const basePath = useRoleBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
  const [filtersOpen, setFiltersOpen] = useState(false);
  const filters = readAttendanceRiskFilters(searchParams);
  const scope = { programId: filters.programId, termId: filters.termId };
  const list = useAttendanceRiskList(filters);
  const counts = useAttendanceRiskCount(scope);
  const programs = usePrograms();
  const terms = useTerminos();

  const updateFilters = (changes) => {
    const next = { ...filters, page: 1, ...changes };
    const params = new URLSearchParams();
    if (next.programId) params.set('programId', next.programId);
    if (next.termId) params.set('termId', next.termId);
    if (next.status) params.set('status', next.status);
    if (next.page > 1) params.set('page', String(next.page));
    setSearchParams(params, { replace: true });
  };

  const hasFilters = Boolean(filters.programId || filters.termId || filters.status);
  const clearFilters = () => updateFilters({ programId: '', termId: '', status: null });
  const countOf = (value) => (counts.data ? value : '–');
  const selectorsFailed = programs.isError || terms.isError;
  const retrySelectors = () => {
    if (programs.isError) programs.refetch();
    if (terms.isError) terms.refetch();
  };

  if (list.isError && !list.data) {
    return (
      <PageContainer title={PAGE_TITLE} description={PAGE_DESCRIPTION} titleHelp={PAGE_HELP}>
        {list.error?.status === 403 ? (
          <AttendanceRiskForbidden basePath={basePath} />
        ) : (
          <AttendanceRiskLoadError onRetry={list.refetch} />
        )}
      </PageContainer>
    );
  }

  const total = list.data?.totalElements ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / ATTENDANCE_RISK_PAGE_SIZE));
  const activeFilterCount = [filters.programId, filters.termId, filters.status].filter(Boolean).length;

  return (
    <PageContainer title={PAGE_TITLE} description={PAGE_DESCRIPTION} titleHelp={PAGE_HELP}>
      <KpiSegmentedGroup label="Filtrar por estado de riesgo">
        <KpiFilterChip
          variant="segmented"
          label="Todas"
          count={countOf(counts.data?.total)}
          pressed={!filters.status}
          onClick={() => updateFilters({ status: null })}
        />
        <KpiFilterChip
          variant="segmented"
          label="Superaron el máximo"
          count={countOf(counts.data?.free)}
          pressed={filters.status === 'FREE'}
          onClick={() => updateFilters({ status: filters.status === 'FREE' ? null : 'FREE' })}
        />
        <KpiFilterChip
          variant="segmented"
          label="Cerca del límite"
          count={countOf(counts.data?.nearLimit)}
          pressed={filters.status === 'NEAR_LIMIT'}
          onClick={() => updateFilters({ status: filters.status === 'NEAR_LIMIT' ? null : 'NEAR_LIMIT' })}
        />
      </KpiSegmentedGroup>
      {counts.isError && (
        <Notice tone="warning" role="status">
          No pudimos cargar los contadores. Los números aparecen cuando se recupere la conexión.
        </Notice>
      )}
      <GlassCard className="flex flex-col gap-3 p-4">
        {selectorsFailed && (
          <Notice tone="warning" role="status" className="flex flex-wrap items-center justify-between gap-2">
            <span>{selectorsFailureMessage(programs.isError, terms.isError)}</span>
            <Button variant="link" type="button" onClick={retrySelectors}>
              Reintentar
            </Button>
          </Notice>
        )}
        <div className="flex flex-wrap items-center gap-3">
          <Button
            type="button"
            variant="outline"
            className="md:hidden"
            aria-expanded={filtersOpen}
            aria-controls={FILTERS_ID}
            onClick={() => setFiltersOpen((open) => !open)}
          >
            <SlidersHorizontal className="size-4" aria-hidden="true" />
            Filtros{activeFilterCount > 0 ? ` (${activeFilterCount})` : ''}
          </Button>
          <div id={FILTERS_ID} className={`md:contents ${filtersOpen ? 'flex w-full flex-col gap-3' : 'max-md:hidden'}`}>
          <NativeSelect
            aria-label="Carrera"
            className="w-full md:w-auto md:min-w-48"
            value={filters.programId}
            disabled={programs.isError}
            onChange={(event) => updateFilters({ programId: event.target.value })}
          >
            {programs.isError ? (
              <NativeSelectOption value="">No disponible</NativeSelectOption>
            ) : (
              <>
                <NativeSelectOption value="">Todas las carreras</NativeSelectOption>
                {(programs.data ?? []).map((program) => (
                  <NativeSelectOption key={program.id} value={String(program.id)}>
                    {program.name}
                  </NativeSelectOption>
                ))}
              </>
            )}
          </NativeSelect>
          <NativeSelect
            aria-label="Período"
            className="w-full md:w-auto md:min-w-48"
            value={filters.termId}
            disabled={terms.isError}
            onChange={(event) => updateFilters({ termId: event.target.value })}
          >
            {terms.isError ? (
              <NativeSelectOption value="">No disponible</NativeSelectOption>
            ) : (
              <>
                <NativeSelectOption value="">Todos los períodos</NativeSelectOption>
                {(terms.data ?? []).map((term) => (
                  <NativeSelectOption key={term.id} value={String(term.id)}>
                    {term.description}
                  </NativeSelectOption>
                ))}
              </>
            )}
          </NativeSelect>
          </div>
          <span role="status" aria-live="polite" className="ml-auto text-size-14 text-ink-soft">
            {list.data ? `${total} ${total === 1 ? 'alumno' : 'alumnos'}` : ''}
          </span>
        </div>
        <DataTable
          columns={buildAttendanceRiskColumns(basePath)}
          data={list.data?.items}
          getRowId={(item) => String(item.enrollmentId)}
          isLoading={list.isLoading}
          isError={list.isError}
          onRetry={list.refetch}
          errorMessage="No pudimos cargar el listado."
          mobileLayout="cards"
          minWidth={880}
          className="table-fixed"
          emptyState={
            hasFilters ? (
              <EmptyState
                icon={<Search className="size-8 text-ink-faint" aria-hidden="true" />}
                title="No hay alumnos con estos filtros"
                description="Probá con otra carrera o período."
                action={
                  <Button variant="outline" onClick={clearFilters}>
                    Limpiar filtros
                  </Button>
                }
              />
            ) : (
              <AttendanceRiskEmptyWithoutRisk />
            )
          }
        />
        <Paginador page={filters.page} totalPages={totalPages} onChange={(page) => updateFilters({ page })} />
      </GlassCard>
    </PageContainer>
  );
}
