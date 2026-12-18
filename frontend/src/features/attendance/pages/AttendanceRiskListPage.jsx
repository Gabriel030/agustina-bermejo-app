import { useMemo, useState } from 'react';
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
import { countActiveFilters } from '@/components/table/filterState';
import { Button } from '@/components/ui/button';
import { useRoleBasePath } from '@/features/academic-structure';
import { buildAttendanceRiskColumns } from '@/features/attendance/components/attendanceRiskColumns';
import { useAttendanceRiskCount, useAttendanceRiskList } from '@/features/attendance/hooks/useAttendanceRisk';
import { attendanceRiskStudentLabel, readAttendanceRiskFilters } from '@/features/attendance/lib/attendanceRiskList';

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

function matchesSearch(item, needle) {
  if (!needle) return true;
  const haystack = [attendanceRiskStudentLabel(item), `${item.firstName} ${item.lastName}`, item.documentNumber, item.subjectName, item.sectionName]
    .join(' ')
    .toLowerCase();
  return haystack.includes(needle);
}

export function AttendanceRiskListPage() {
  const basePath = useRoleBasePath();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const [query, setQuery] = useState('');
  const [columnFilters, setColumnFilters] = useState([]);
  const filters = readAttendanceRiskFilters(searchParams);
  const list = useAttendanceRiskList(filters);
  const counts = useAttendanceRiskCount();
  const columns = useMemo(() => buildAttendanceRiskColumns(basePath), [basePath]);

  const setStatus = (status) => setSearchParams(status ? new URLSearchParams({ status }) : new URLSearchParams(), { replace: true });
  const needle = query.trim().toLowerCase();
  const rows = useMemo(() => (list.data?.items ?? []).filter((item) => matchesSearch(item, needle)), [list.data, needle]);
  const activeFilters = countActiveFilters(columnFilters) + (needle ? 1 : 0);
  const hasFilters = activeFilters > 0 || Boolean(filters.status);
  const countOf = (value) => (counts.data ? value : '–');
  const clearFilters = () => {
    setQuery('');
    setColumnFilters([]);
    setStatus(null);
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
      {list.data?.truncated && (
        <Notice tone="warning" role="status">
          Hay más alumnos en riesgo de los que se pueden mostrar juntos: acotá con el estado para ver el resto.
        </Notice>
      )}
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={query}
          onSearchChange={setQuery}
          searchLabel="Buscar por alumno o materia"
          searchPlaceholder="Buscar por alumno o materia"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        <DataTable
          compact
          columns={columns}
          data={rows}
          getRowId={(item) => String(item.enrollmentId)}
          isLoading={list.isLoading}
          isError={list.isError}
          onRetry={list.refetch}
          errorMessage="No pudimos cargar el listado."
          caption="Alumnos en riesgo"
          minWidth={1000}
          columnFilters={columnFilters}
          onColumnFiltersChange={setColumnFilters}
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
