import { useCallback, useState } from 'react';
import { PageContainer } from '@/components/PageContainer';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { TableToolbar } from '@/components/table/TableToolbar';
import { useAuth } from '@/context/AuthContext';
import { describeError } from '@/api/describeError';
import { IssueSelectedButton } from '@/features/graduation/certificates/components/IssueSelectedButton';
import { useGraduationCertificateCounts } from '@/features/graduation/certificates/hooks/useGraduationCertificateCounts';
import { EligibleBatchConfirmDialog } from '@/features/graduation/certificates/components/EligibleBatchConfirmDialog';
import { ImportedReviewPanel } from '@/features/graduation/certificates/components/ImportedReviewPanel';
import { EligibleBatchResult } from '@/features/graduation/certificates/components/EligibleBatchResult';
import { EligibleGraduatesTable } from '@/features/graduation/certificates/components/EligibleGraduatesTable';
import { IssuedCertificatesTable } from '@/features/graduation/certificates/components/IssuedCertificatesTable';
import { EligiblePreviewDialog } from '@/features/graduation/certificates/components/EligiblePreviewDialog';
import { usePendingImportedReviewCount } from '@/features/graduation/certificates/hooks/useImportedReview';
import {
  useEligibleGraduates,
  useIssueGraduationBatch,
  usePreviewGraduationCertificate,
} from '@/features/graduation/certificates/hooks/useStaffGraduationCertificates';
import {
  BATCH_LIMIT,
  batchItemOf,
  eligibleKey,
  isSelectable,
  resolveFilters,
  singleKindOf,
  singleStatusOf,
  titleNameOf,
} from '@/features/graduation/certificates/lib/staffGraduationCertificates';

export function StaffGraduationCertificates() {
  const { usuario } = useAuth();
  const isDirector = (usuario?.roles ?? []).includes('DIRECTOR');
  const pendingReviews = usePendingImportedReviewCount({ enabled: isDirector });
  const [view, setView] = useState('eligible');
  const [filters, setFilters] = useState([]);
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(1);
  const [selected, setSelected] = useState(() => new Map());
  const [issuance, setIssuance] = useState(null);
  const [batchResult, setBatchResult] = useState(null);
  const [preview, setPreview] = useState(null);
  const [actionError, setActionError] = useState(null);

  const kind = singleKindOf(filters);
  const counts = useGraduationCertificateCounts();
  const status = singleStatusOf(filters);
  const titleName = titleNameOf(filters);
  const eligible = useEligibleGraduates({ kind, status, titleName, query, page });
  const issueBatch = useIssueGraduationBatch();
  const previewCertificate = usePreviewGraduationCertificate();

  const rows = eligible.data?.content ?? [];
  const totalPages = eligible.data?.totalPages ?? 1;
  const canSelectMore = selected.size < BATCH_LIMIT;

  const changeFilters = useCallback((nextFilters) => {
    setFilters(nextFilters);
    setPage(1);
    setSelected(new Map());
    setBatchResult(null);
    setActionError(null);
  }, []);

  const changeQuery = useCallback((nextQuery) => {
    setQuery(nextQuery);
    setPage(1);
    setSelected(new Map());
  }, []);

  const toggleRow = useCallback((row) => {
    if (!isSelectable(row)) return;
    const key = eligibleKey(row);
    setSelected((current) => {
      const next = new Map(current);
      if (next.has(key)) next.delete(key);
      else if (next.size < BATCH_LIMIT) next.set(key, row);
      return next;
    });
  }, []);

  const closePreview = useCallback(() => {
    if (preview) URL.revokeObjectURL(preview.url);
    setPreview(null);
  }, [preview]);

  const openPreview = useCallback(
    async (row) => {
      setActionError(null);
      try {
        const { blob } = await previewCertificate.mutateAsync(batchItemOf(row));
        if (preview) URL.revokeObjectURL(preview.url);
        setPreview({ url: URL.createObjectURL(blob), row });
      } catch (error) {
        setActionError(describeError(error).message);
      }
    },
    [previewCertificate, preview],
  );

  const confirmIssuance = useCallback(async () => {
    const rowsToIssue = issuance;
    try {
      const response = await issueBatch.mutateAsync(rowsToIssue.map(batchItemOf));
      setBatchResult({ response, rows: rowsToIssue });
      setSelected(new Map());
      setActionError(null);
    } catch (error) {
      setActionError(describeError(error).message);
    } finally {
      setIssuance(null);
    }
  }, [issuance, issueBatch]);

  const selectedRows = [...selected.values()];
  const isEligibleView = view === 'eligible';
  const reviewLabel = 'Revisión de importados';

  const eligibleView = (
    <div className="flex flex-col gap-4">
      {batchResult && (
        <EligibleBatchResult response={batchResult.response} rows={batchResult.rows} onDismiss={() => setBatchResult(null)} />
      )}

      {actionError && (
        <p role="alert" className="text-size-14 font-medium text-danger">
          {actionError}
        </p>
      )}

      <TableToolbar
        search={query}
        onSearchChange={changeQuery}
        searchLabel="Buscar por nombre o documento"
        searchPlaceholder="Buscar por nombre o documento"
        activeFilters={filters.filter((filter) => filter.value?.length).length}
        onClearFilters={() => changeFilters([])}
      >
        <span className="text-size-13 text-ink-faint">
          {selected.size} seleccionados · máximo {BATCH_LIMIT}
        </span>
      </TableToolbar>

      <EligibleGraduatesTable
        rows={rows}
        query={query}
        isLoading={eligible.isPending}
        isError={eligible.isError}
        onRetry={eligible.refetch}
        selected={selected}
        canSelectMore={canSelectMore}
        onToggle={toggleRow}
        onPreview={openPreview}
        onIssue={(row) => setIssuance([row])}
        pagination={{ page, totalPages, totalCount: eligible.data?.totalElements ?? 0 }}
        onPageChange={setPage}
        columnFilters={filters}
        onColumnFiltersChange={(updater) => changeFilters(resolveFilters(updater, filters))}
      />
    </div>
  );

  return (
    <PageContainer
      title="Egresos"
      description="Certificados de egreso de carreras y cursos, listos para emitir y ya emitidos."
      action={
        isEligibleView && (
          <IssueSelectedButton
            disabled={selected.size === 0}
            onClick={() => setIssuance(selectedRows)}
            className="max-sm:w-full"
          />
        )
      }
    >
      <KpiSegmentedGroup label="Estado de los certificados de egreso">
        <KpiFilterChip
          variant="segmented"
          label="Por emitir"
          count={counts.eligible ?? '–'}
          pressed={view === 'eligible'}
          onClick={() => setView('eligible')}
        />
        <KpiFilterChip
          variant="segmented"
          label="Emitidos"
          count={counts.issued ?? '–'}
          pressed={view === 'issued'}
          onClick={() => setView('issued')}
        />
        {isDirector && (
          <KpiFilterChip
            variant="segmented"
            label={reviewLabel}
            ariaLabel={pendingReviews.data > 0 ? `${reviewLabel}, ${pendingReviews.data} pendientes` : reviewLabel}
            count={pendingReviews.data ?? '–'}
            pressed={view === 'review'}
            onClick={() => setView('review')}
          />
        )}
      </KpiSegmentedGroup>

      {view === 'eligible' && eligibleView}
      {view === 'issued' && <IssuedCertificatesTable />}
      {view === 'review' && isDirector && <ImportedReviewPanel />}

      <EligibleBatchConfirmDialog
        rows={issuance}
        pending={issueBatch.isPending}
        onCancel={() => setIssuance(null)}
        onConfirm={confirmIssuance}
      />
      <EligiblePreviewDialog preview={preview} onClose={closePreview} />
    </PageContainer>
  );
}
