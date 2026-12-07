import { Link, useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { GlassCard } from '@/components/GlassCard';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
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

const PAGE_HELP = (
  <InfoTip label="Qué es esta pantalla">
    Alumnos con inasistencias por encima del 80 % del máximo permitido en su materia. Se calcula al consultar, no se guarda.
  </InfoTip>
);

const EMPTY_WITHOUT_RISK = (
  <EmptyState icon="✓" title="Ningún alumno en riesgo" description="Ninguna inscripción supera el 80 % del máximo permitido." />
);

function AttendanceRiskForbidden({ basePath }) {
  return (
    <GlassCard className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState
        icon="🔒"
        title="No tenés permiso para ver este listado"
        description="Consultá con Administración si lo necesitás."
        action={
          <Button asChild variant="outline">
            <Link to={`${basePath}/inicio`}>Volver al inicio</Link>
          </Button>
        }
      />
    </GlassCard>
  );
}

export function AttendanceRiskListPage() {
  const basePath = useRoleBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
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

  if (list.isError && !list.data) {
    return (
      <PageContainer title={PAGE_TITLE} titleHelp={PAGE_HELP}>
        {list.error?.status === 403 ? (
          <AttendanceRiskForbidden basePath={basePath} />
        ) : (
          <LoadErrorState error={list.error} resource="el listado de alumnos en riesgo" onRetry={list.refetch} />
        )}
      </PageContainer>
    );
  }

  const total = list.data?.totalElements ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / ATTENDANCE_RISK_PAGE_SIZE));

  return (
    <PageContainer title={PAGE_TITLE} titleHelp={PAGE_HELP}>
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
      {counts.isError && <Notice tone="warning" role="status">No pudimos cargar los contadores. Los números aparecen cuando se recupere la conexión.</Notice>}
      <GlassCard className="flex flex-col gap-3 p-4">
        <div className="flex flex-wrap items-center gap-3">
          <NativeSelect
            aria-label="Carrera"
            className="w-auto min-w-48"
            value={filters.programId}
            onChange={(event) => updateFilters({ programId: event.target.value })}
          >
            <NativeSelectOption value="">Todas las carreras</NativeSelectOption>
            {(programs.data ?? []).map((program) => (
              <NativeSelectOption key={program.id} value={String(program.id)}>
                {program.name}
              </NativeSelectOption>
            ))}
          </NativeSelect>
          <NativeSelect
            aria-label="Período"
            className="w-auto min-w-48"
            value={filters.termId}
            onChange={(event) => updateFilters({ termId: event.target.value })}
          >
            <NativeSelectOption value="">Todos los períodos</NativeSelectOption>
            {(terms.data ?? []).map((term) => (
              <NativeSelectOption key={term.id} value={String(term.id)}>
                {term.description}
              </NativeSelectOption>
            ))}
          </NativeSelect>
          {hasFilters && (
            <Button variant="link" type="button" onClick={clearFilters}>
              Limpiar filtros
            </Button>
          )}
          <span role="status" aria-live="polite" className="text-size-14 text-ink-soft sm:ml-auto">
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
              <EmptyState title="No hay alumnos con estos filtros" description="Probá con otra carrera o período." />
            ) : (
              EMPTY_WITHOUT_RISK
            )
          }
        />
        <Paginador page={filters.page} totalPages={totalPages} onChange={(page) => updateFilters({ page })} />
      </GlassCard>
    </PageContainer>
  );
}
