import { useState } from 'react';
import { Download, Inbox } from 'lucide-react';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { describeError } from '@/api/describeError';
import { FeedbackDetailSheet } from '@/features/platform/components/FeedbackDetailSheet';
import { FEEDBACK_COLUMNS } from '@/features/platform/components/feedbackInboxColumns';
import { usePlatformFeedback } from '@/features/platform/hooks/usePlatformFeedback';
import { usePlatformFeedbackExport } from '@/features/platform/hooks/usePlatformFeedbackExport';
import {
  EMPTY_FEEDBACK_FILTERS,
  FEEDBACK_STATUSES,
  applyFeedbackColumnFilters,
  feedbackColumnFilters,
  feedbackFacetOptions,
  feedbackFilterCount,
  feedbackSortParam,
  feedbackStatusLabel,
  feedbackTotalCount,
  hasFeedbackFilters,
  isFeedbackRangeInvalid,
} from '@/features/platform/lib/feedbackInbox';

const INITIAL_SORTING = [{ id: 'submittedAt', desc: true }];

const SEGMENTS = [{ status: null, label: 'Todos' }, ...FEEDBACK_STATUSES.map((status) => ({ status, label: feedbackStatusLabel(status) }))];

function StatusSegments({ counts, selected, onSelect }) {
  const countOf = (status) => (status ? (counts?.[status] ?? 0) : feedbackTotalCount(counts));
  return (
    <KpiSegmentedGroup label="Estado">
      {SEGMENTS.map(({ status, label }) => (
        <KpiFilterChip key={label} variant="segmented" label={label} count={counts ? countOf(status) : undefined} pressed={selected === status} onClick={() => onSelect(status)} />
      ))}
    </KpiSegmentedGroup>
  );
}

export function FeedbackInbox() {
  const [filters, setFilters] = useState(EMPTY_FEEDBACK_FILTERS);
  const [sorting, setSorting] = useState(INITIAL_SORTING);
  const [page, setPage] = useState(1);
  const [selected, setSelected] = useState(null);
  const rangeInvalid = isFeedbackRangeInvalid(filters);
  const effectiveFilters = rangeInvalid ? { ...filters, from: '', to: '' } : filters;
  const query = usePlatformFeedback(effectiveFilters, feedbackSortParam(sorting), page);
  const csv = usePlatformFeedbackExport(effectiveFilters);

  const changeFilters = (next) => {
    setFilters(next);
    setPage(1);
  };
  const clearFilters = () => changeFilters(EMPTY_FEEDBACK_FILTERS);

  if (query.isError && query.error?.status === 403) {
    return (
      <PageContainer title="Feedback">
        <Card className="flex flex-1 flex-col p-12" role="alert">
          <EmptyState variant="forbidden" title="No tenés acceso a esta pantalla" description="El feedback está disponible solo para el administrador de la plataforma." />
        </Card>
      </PageContainer>
    );
  }

  const filtered = hasFeedbackFilters(filters);
  const filteredEmptyState = (
    <EmptyState
      variant="filtered"
      title="Ningún feedback coincide"
      description="Probá con otros filtros o quitá alguno para ver más resultados."
      action={<Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={clearFilters}>Limpiar filtros</Button>}
    />
  );
  const initialEmptyState = <EmptyState icon={Inbox} title="Todavía no llegó feedback" description="Lo que escriban los usuarios de los institutos va a aparecer acá." />;

  return (
    <PageContainer title="Feedback">
      <StatusSegments counts={query.data?.counts} selected={filters.status} onSelect={(status) => changeFilters({ ...filters, status })} />
      <TableToolbar
        search={filters.search}
        onSearchChange={(search) => changeFilters({ ...filters, search })}
        searchLabel="Buscar en título y detalle"
        searchPlaceholder="Buscar en título y detalle"
        activeFilters={feedbackFilterCount(filters)}
        onClearFilters={clearFilters}
      >
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8" loading={csv.pending} onClick={csv.exportCsv}>
          <Download aria-hidden="true" className="size-4" />
          Exportar CSV
        </Button>
      </TableToolbar>
      {rangeInvalid && <p role="alert" className="text-size-14 font-semibold text-danger">La fecha «Desde» no puede ser posterior a «Hasta».</p>}
      {csv.truncated && (
        <Notice tone="warning" role="status">El archivo se cortó en las primeras 5.000 filas. Filtrá para exportar el resto.</Notice>
      )}
      {csv.failure && <Notice tone="danger" role="alert">{describeError(csv.failure).message}</Notice>}
      <DataTable
        manual
        caption="Feedback"
        columns={FEEDBACK_COLUMNS}
        data={query.data?.items}
        getRowId={(item) => item.id}
        onRowClick={setSelected}
        minWidth={960}
        sorting={sorting}
        onSortingChange={(next) => {
          setSorting(next);
          setPage(1);
        }}
        isLoading={query.isLoading}
        isFetching={query.isFetching && !query.isLoading}
        isError={query.isError}
        onRetry={query.refetch}
        errorMessage="No pudimos cargar el feedback"
        columnFilters={feedbackColumnFilters(filters)}
        onColumnFiltersChange={(columnFilters) => changeFilters(applyFeedbackColumnFilters(filters, columnFilters))}
        facets={feedbackFacetOptions(query.data?.facets)}
        pagination={{ page, totalPages: Math.max(1, query.data?.totalPages ?? 1), totalCount: query.data?.totalCount ?? 0 }}
        onPageChange={setPage}
        emptyState={filtered ? filteredEmptyState : initialEmptyState}
        filteredEmptyState={filteredEmptyState}
      />
      <FeedbackDetailSheet item={selected} onClose={() => setSelected(null)} />
    </PageContainer>
  );
}
