import { useCallback, useEffect, useMemo, useRef } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { CircleCheck, Lock, TriangleAlert } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Notice } from '@/components/Notice';
import { InfoTip } from '@/components/charts/InfoTip';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Button } from '@/components/ui/button';
import { usePrograms, useRoleBasePath } from '@/features/academic-structure';
import { buildAttendanceRiskColumns } from '@/features/attendance/components/attendanceRiskColumns';
import { useAttendanceRiskCount, useAttendanceRiskList } from '@/features/attendance/hooks/useAttendanceRisk';
import {
  ATTENDANCE_RISK_PAGE_SIZE,
  ATTENDANCE_RISK_SORT_BY_COLUMN,
  attendanceRiskColumnOfSort,
  readAttendanceRiskFilters,
  writeAttendanceRiskFilters,
} from '@/features/attendance/lib/attendanceRiskList';

const PAGE_TITLE = 'Alumnos en riesgo';
const PAGE_DESCRIPTION = 'Por porcentaje de inasistencias, de mayor a menor.';

const PAGE_HELP = (
  <InfoTip label="Qué es esta pantalla">
    Alumnos con inasistencias por encima del 80 % del máximo permitido en su materia. Se calcula al consultar, no se guarda.
  </InfoTip>
);

function AttendanceRiskForbidden({ basePath }) {
  return (
    <Card className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState
        icon={<Lock className="size-8 text-ink-faint" aria-hidden="true" />}
        title="No tenés permiso para ver este listado"
        action={
          <Button asChild variant="outline">
            <Link to={`${basePath}/inicio`}>Ir a Inicio</Link>
          </Button>
        }
      />
    </Card>
  );
}

function AttendanceRiskLoadError({ onRetry }) {
  return (
    <Card className="flex flex-1 flex-col p-12" role="alert">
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
    </Card>
  );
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

function useAttendanceRiskFilters() {
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = readAttendanceRiskFilters(searchParams);
  const latest = useRef(filters);
  useEffect(() => {
    latest.current = filters;
  }, [filters]);
  const update = useCallback(
    (changes) => {
      latest.current = { ...latest.current, page: 1, ...changes };
      setSearchParams(writeAttendanceRiskFilters(latest.current), { replace: true });
    },
    [setSearchParams],
  );
  return { filters, update };
}

export function AttendanceRiskListPage() {
  const basePath = useRoleBasePath();
  const navigate = useNavigate();
  const { filters, update } = useAttendanceRiskFilters();
  const list = useAttendanceRiskList(filters);
  const counts = useAttendanceRiskCount();
  const { data: programs = [] } = usePrograms();
  const columns = useMemo(() => buildAttendanceRiskColumns(basePath), [basePath]);
  const facets = useMemo(
    () => ({ program: programs.map((program) => ({ value: String(program.id), label: program.name })) }),
    [programs],
  );

  const columnFilters = filters.programId ? [{ id: 'program', value: [filters.programId] }] : [];
  const sorting = filters.sort ? [{ id: attendanceRiskColumnOfSort(filters.sort), desc: filters.descending }] : [];
  const changeColumnFilters = (next) => {
    const program = next.find((filter) => filter.id === 'program');
    update({ programId: program?.value[0] ?? '' });
  };
  const changeSorting = (next) =>
    update(next.length ? { sort: ATTENDANCE_RISK_SORT_BY_COLUMN[next[0].id], descending: next[0].desc } : { sort: null, descending: false });
  const setStatus = (status) => update({ status });
  const activeFilters = [filters.q, filters.programId, filters.status].filter(Boolean).length;
  const hasFilters = activeFilters > 0;
  const countOf = (value) => (counts.data ? value : '–');
  const clearFilters = () => update({ q: '', programId: '', status: null });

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

  return (
    <PageContainer title={PAGE_TITLE} description={PAGE_DESCRIPTION} titleHelp={PAGE_HELP}>
      <KpiSegmentedGroup label="Filtrar por estado de riesgo">
        <KpiFilterChip variant="segmented" label="Todas" count={countOf(counts.data?.total)} pressed={!filters.status} onClick={() => setStatus(null)} />
        <KpiFilterChip
          variant="segmented"
          label="Superaron el máximo"
          count={countOf(counts.data?.free)}
          pressed={filters.status === 'FREE'}
          onClick={() => setStatus(filters.status === 'FREE' ? null : 'FREE')}
        />
        <KpiFilterChip
          variant="segmented"
          label="Cerca del límite"
          count={countOf(counts.data?.nearLimit)}
          pressed={filters.status === 'NEAR_LIMIT'}
          onClick={() => setStatus(filters.status === 'NEAR_LIMIT' ? null : 'NEAR_LIMIT')}
        />
      </KpiSegmentedGroup>
      {counts.isError && (
        <Notice tone="warning" role="status">
          No pudimos cargar los contadores. Los números aparecen cuando se recupere la conexión.
        </Notice>
      )}
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={filters.q}
          onSearchChange={(text) => update({ q: text.trim() })}
          searchLabel="Buscar por alumno o materia"
          searchPlaceholder="Buscar por alumno o materia"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        <DataTable
          manual
          compact
          columns={columns}
          data={list.data?.items}
          getRowId={(item) => String(item.enrollmentId)}
          isLoading={list.isLoading}
          isFetching={list.isFetching && !list.isLoading}
          isError={list.isError}
          onRetry={list.refetch}
          errorMessage="No pudimos cargar el listado."
          caption="Alumnos en riesgo"
          minWidth={1000}
          columnFilters={columnFilters}
          onColumnFiltersChange={changeColumnFilters}
          sorting={sorting}
          onSortingChange={changeSorting}
          facets={facets}
          pagination={{ page: filters.page, totalPages, totalCount: total, pageSize: ATTENDANCE_RISK_PAGE_SIZE }}
          onPageChange={(page) => update({ page })}
          onRowClick={(item) => navigate(`${basePath}/alumnos/${item.studentId}`)}
          emptyState={
            hasFilters ? (
              <EmptyState variant="filtered" title="No hay alumnos con estos filtros" description="Probá con otra búsqueda o quitá los filtros." onClearFilters={clearFilters} />
            ) : (
              <AttendanceRiskEmptyWithoutRisk />
            )
          }
        />
      </div>
    </PageContainer>
  );
}
