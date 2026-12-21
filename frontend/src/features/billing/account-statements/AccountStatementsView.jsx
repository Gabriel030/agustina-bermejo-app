import { useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { TableToolbar } from '@/components/table/TableToolbar';
import { useAccountStatements, ACCOUNT_STATEMENTS_PAGE_SIZE } from '@/features/billing/hooks/useAccountStatements';
import { AccountStatementsSummary } from './AccountStatementsSummary';
import { AccountStatementsTable } from './AccountStatementsTable';
import { SEGMENTS, segmentOf, sortParamsOf } from './accountStatements';

function totalPagesOf(data) {
  return data ? Math.max(1, Math.ceil(data.totalElements / (data.size || ACCOUNT_STATEMENTS_PAGE_SIZE))) : 1;
}

export function AccountStatementsView() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const segment = segmentOf(searchParams.get('estado'));
  const [search, setSearch] = useState('');
  const [career, setCareer] = useState(undefined);
  const [sorting, setSorting] = useState([]);
  const [page, setPage] = useState(0);
  const searchTerm = search.trim() || undefined;

  const statements = useAccountStatements({ status: segment.status, search: searchTerm, career, ...sortParamsOf(sorting), page });
  const counts = statements.data?.counts;
  const isFiltered = Boolean(searchTerm || career || segment.status);

  const columnFilters = useMemo(() => {
    const filters = [];
    if (career) filters.push({ id: 'career', value: [career] });
    if (segment.status) filters.push({ id: 'standing', value: [segment.status] });
    return filters;
  }, [career, segment.status]);

  function changeSorting(next) {
    setSorting(next);
    setPage(0);
  }

  function changeSegment(next) {
    setPage(0);
    setSearchParams(
      (previous) => {
        if (next.status) previous.set('estado', next.id);
        else previous.delete('estado');
        return previous;
      },
      { replace: true },
    );
  }

  function changeColumnFilters(nextFilters) {
    setCareer(nextFilters.find((filter) => filter.id === 'career')?.value?.[0]);
    const nextStatus = nextFilters.find((filter) => filter.id === 'standing')?.value?.[0];
    changeSegment(SEGMENTS.find((candidate) => candidate.status === nextStatus) ?? SEGMENTS[0]);
  }

  function changeSearch(value) {
    setSearch(value);
    setPage(0);
  }

  function clearFilters() {
    setSearch('');
    setCareer(undefined);
    setPage(0);
    changeSegment(SEGMENTS[0]);
  }

  return (
    <div className="flex flex-col gap-5">
      <AccountStatementsSummary />
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={search}
          onSearchChange={changeSearch}
          searchLabel="Buscar alumno por nombre o DNI"
          searchPlaceholder="Buscar alumno por nombre o DNI…"
          activeFilters={career ? 1 : 0}
          onClearFilters={() => {
            setCareer(undefined);
            setPage(0);
          }}
        >
          <KpiSegmentedGroup label="Filtrar por estado">
            {SEGMENTS.map((candidate) => (
              <KpiFilterChip
                key={candidate.id}
                variant="segmented"
                label={candidate.label}
                count={counts?.[candidate.countKey] ?? '–'}
                pressed={segment.id === candidate.id}
                onClick={() => changeSegment(candidate)}
              />
            ))}
          </KpiSegmentedGroup>
        </TableToolbar>
        <AccountStatementsTable
          data={statements.data?.items}
          isLoading={statements.isLoading}
          isFetching={statements.isFetching && !statements.isLoading}
          isError={statements.isError}
          onRetry={statements.refetch}
          page={page}
          totalPages={totalPagesOf(statements.data)}
          totalCount={statements.data?.totalElements}
          onPageChange={setPage}
          sorting={sorting}
          onSortingChange={changeSorting}
          columnFilters={columnFilters}
          onColumnFiltersChange={changeColumnFilters}
          careers={statements.data?.careers}
          isFiltered={isFiltered}
          onClearFilters={clearFilters}
          onOpenStudent={(studentId) => navigate(`?alumno=${studentId}`)}
        />
      </div>
    </div>
  );
}
