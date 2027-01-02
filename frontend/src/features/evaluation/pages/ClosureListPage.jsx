import { useCallback, useEffect, useMemo, useRef } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { useClosureList, useClosureTerms } from '../hooks/useClosureList';
import { buildClosureListColumns } from '../components/closureListColumns';
import {
  CLOSURE_KPIS,
  CLOSURE_LIST_PAGE_SIZE,
  CLOSURE_LIST_STATUS,
  CLOSURE_SORT_BY_COLUMN,
  CLOSURE_STATUS_FILTER_OPTIONS,
  CLOSURE_TEXT_FILTERS,
  closureColumnOfSort,
  closureSheetPath,
  closureStudentCount,
} from '../lib/closureList';

const PAGE_DESCRIPTION = 'Notas finales de cada comisión: revisalas y aprobá el cierre.';

function readFilters(searchParams) {
  const status = searchParams.get('status');
  const page = Number(searchParams.get('page'));
  return {
    status: status in CLOSURE_LIST_STATUS ? status : null,
    termId: searchParams.get('termId') ?? '',
    q: searchParams.get('q') ?? '',
    commission: searchParams.get('commission') ?? '',
    instructor: searchParams.get('instructor') ?? '',
    minStudents: closureStudentCount(searchParams.get('minStudents')),
    maxStudents: closureStudentCount(searchParams.get('maxStudents')),
    sort: Object.values(CLOSURE_SORT_BY_COLUMN).includes(searchParams.get('sort')) ? searchParams.get('sort') : null,
    descending: searchParams.get('descending') === 'true',
    page: Number.isInteger(page) && page > 0 ? page : 1,
  };
}

function writeFilters(filters) {
  const params = new URLSearchParams();
  if (filters.status) params.set('status', filters.status);
  if (filters.termId) params.set('termId', filters.termId);
  if (filters.q) params.set('q', filters.q);
  if (filters.commission) params.set('commission', filters.commission);
  if (filters.instructor) params.set('instructor', filters.instructor);
  if (filters.minStudents) params.set('minStudents', filters.minStudents);
  if (filters.maxStudents) params.set('maxStudents', filters.maxStudents);
  if (filters.sort) {
    params.set('sort', filters.sort);
    if (filters.descending) params.set('descending', 'true');
  }
  if (filters.page > 1) params.set('page', String(filters.page));
  return params;
}

function useClosureFilters() {
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = readFilters(searchParams);
  const latest = useRef(filters);
  useEffect(() => {
    latest.current = filters;
  }, [filters]);
  const update = useCallback(
    (changes) => {
      latest.current = { ...latest.current, page: 1, ...changes };
      setSearchParams(writeFilters(latest.current), { replace: true });
    },
    [setSearchParams],
  );
  return { filters, update };
}

export function ClosureListPage({ role }) {
  const navigate = useNavigate();
  const location = useLocation();
  const from = `${location.pathname}${location.search}`;
  const { filters, update } = useClosureFilters();
  const { data, isLoading, isFetching, isError, error, refetch } = useClosureList(filters);
  const { data: terms = [] } = useClosureTerms();

  const columns = useMemo(() => buildClosureListColumns(role, from), [role, from]);
  const facets = useMemo(
    () => ({ term: terms.map((term) => ({ value: String(term.id), label: term.description })), status: CLOSURE_STATUS_FILTER_OPTIONS }),
    [terms],
  );
  const columnFilters = [
    ...(filters.termId ? [{ id: 'term', value: [filters.termId] }] : []),
    ...(filters.status ? [{ id: 'status', value: [filters.status] }] : []),
    ...Object.entries(CLOSURE_TEXT_FILTERS)
      .filter(([, key]) => filters[key])
      .map(([id, key]) => ({ id, value: filters[key] })),
    ...(filters.minStudents || filters.maxStudents
      ? [{ id: 'students', value: { from: filters.minStudents, to: filters.maxStudents } }]
      : []),
  ];
  const activeFilters = columnFilters.length + (filters.q ? 1 : 0);
  const hasFilters = activeFilters > 0;

  const changeColumnFilters = (next) => {
    const term = next.find((filter) => filter.id === 'term');
    const status = next.find((filter) => filter.id === 'status');
    const students = next.find((filter) => filter.id === 'students');
    const texts = Object.entries(CLOSURE_TEXT_FILTERS).map(([id, key]) => [key, next.find((filter) => filter.id === id)?.value ?? '']);
    update({
      termId: term?.value[0] ?? '',
      status: status?.value[0] ?? null,
      ...Object.fromEntries(texts),
      minStudents: closureStudentCount(students?.value.from),
      maxStudents: closureStudentCount(students?.value.to),
    });
  };
  const clearFilters = () =>
    update({ status: null, termId: '', q: '', commission: '', instructor: '', minStudents: '', maxStudents: '' });
  const sorting = filters.sort ? [{ id: closureColumnOfSort(filters.sort), desc: filters.descending }] : [];
  const changeSorting = (next) =>
    update(next.length ? { sort: CLOSURE_SORT_BY_COLUMN[next[0].id], descending: next[0].desc } : { sort: null, descending: false });

  if (isError && !data) {
    return (
      <PageContainer title="Cierres de comisión" description={PAGE_DESCRIPTION}>
        <LoadErrorState error={error} resource="los cierres de comisión" onRetry={refetch} distinguishForbidden />
      </PageContainer>
    );
  }

  const total = data?.totalElements ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / CLOSURE_LIST_PAGE_SIZE));
  const filteredEmpty = (
    <EmptyState
      variant="filtered"
      title="Ninguna comisión coincide"
      description="Probá con otra búsqueda o quitá los filtros."
      action={
        <Button variant="outline" onClick={clearFilters} className="min-h-11 md:min-h-8">
          Limpiar filtros
        </Button>
      }
    />
  );
  const initialEmpty = (
    <EmptyState title="Todavía no hay cierres de comisión" description="Cuando una comisión tenga la planilla lista para cerrar, aparece acá." />
  );

  return (
    <PageContainer title="Cierres de comisión" description={PAGE_DESCRIPTION}>
      <KpiSegmentedGroup label="Filtrar por estado del cierre">
        {CLOSURE_KPIS.map((kpi) => (
          <KpiFilterChip
            key={kpi.countKey}
            variant="segmented"
            label={kpi.label}
            count={data ? data.counts[kpi.countKey] : '–'}
            pressed={filters.status === kpi.status}
            onClick={() => update({ status: filters.status === kpi.status ? null : kpi.status })}
          />
        ))}
      </KpiSegmentedGroup>
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={filters.q}
          onSearchChange={(text) => update({ q: text.trim() })}
          searchLabel="Buscar comisiones"
          searchPlaceholder="Buscar por comisión o docente"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        <DataTable
          manual
          compact
          columns={columns}
          data={data?.items}
          getRowId={(item) => `${item.sectionKind}-${item.sectionId}`}
          isLoading={isLoading}
          isFetching={isFetching && !isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage="No pudimos cargar los cierres de comisión"
          minWidth={880}
          columnFilters={columnFilters}
          onColumnFiltersChange={changeColumnFilters}
          sorting={sorting}
          onSortingChange={changeSorting}
          facets={facets}
          pagination={{ page: filters.page, totalPages, totalCount: total, pageSize: CLOSURE_LIST_PAGE_SIZE }}
          onPageChange={(page) => update({ page })}
          onRowClick={(item) => navigate(closureSheetPath(role, item), { state: { from } })}
          emptyState={hasFilters ? filteredEmpty : initialEmpty}
          filteredEmptyState={filteredEmpty}
        />
      </div>
    </PageContainer>
  );
}
