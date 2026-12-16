import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { Card } from '@/components/Card';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Paginador, RangeSummary } from '@/components/Paginador';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Table, TableHeader, TableBody, TableRow, TableHead, TableCell } from '@/components/ui/table';
import { useMisComprobantes } from '@/hooks/useBilling';
import { formatDate, invoiceStatusInfo, invoiceTitle, latestReceiptByInvoice } from '@/lib/billing';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';
import { MY_CREDIT_NOTES_PATH } from '../credit-notes/CreditBalanceCard';
import { InvoiceAmountCell } from './InvoiceAmountCell';
import {
  DEFAULT_INSTALLMENT_FILTER,
  INSTALLMENT_FILTERS,
  countInstallmentsByFilter,
  installmentDisplayStatus,
  installmentFilterOf,
  installmentSubtitle,
  matchesInstallmentFilter,
  matchesInstallmentSearch,
  sortByDueDateDescending,
} from './installmentFilters';
import { useMyInstallments } from '../hooks/useMyInstallments';

function InstallmentRow({ installment, receiptsByInvoice }) {
  const navigate = useNavigate();
  const { invoice, enrollmentType, enrollmentId } = installment;
  const detailPath = `/alumno/pagos/${enrollmentType}/${enrollmentId}`;
  const statusInfo = invoiceStatusInfo(installmentDisplayStatus(installment, receiptsByInvoice));
  const concept = invoiceTitle(invoice);
  const subtitle = installmentSubtitle(installment);
  return (
    <TableRow className="cursor-pointer" onClick={() => navigate(detailPath)}>
      <TableCell className="pl-5 font-medium text-ink">
        {concept}
        {subtitle && <small className="block text-xs font-normal text-ink-faint">{subtitle}</small>}
      </TableCell>
      <TableCell className="text-ink-faint">{formatDate(invoice.dueDate) || '-'}</TableCell>
      <TableCell className="text-right">
        <InvoiceAmountCell invoice={invoice} />
      </TableCell>
      <TableCell>
        <StatusPill tone={statusInfo.tone}>{statusInfo.label}</StatusPill>
      </TableCell>
      <TableCell className="pr-5 text-right">
        <Link
          to={detailPath}
          aria-label={`Ver ${concept}${installment.productName ? ` de ${installment.productName}` : ''}`}
          onClick={(event) => event.stopPropagation()}
          className="inline-flex min-h-11 min-w-11 items-center justify-center text-ink-faint"
        >
          <ChevronRight size={16} aria-hidden="true" />
        </Link>
      </TableCell>
    </TableRow>
  );
}

function InstallmentsSkeleton() {
  return (
    <div className="flex flex-col divide-y divide-border" aria-busy="true">
      {[1, 2, 3].map((i) => (
        <div key={i} className="flex items-center gap-4 px-5 py-4">
          <Skeleton className="h-4 w-48" />
          <Skeleton className="h-4 w-16" />
          <Skeleton className="h-6 w-20 rounded-full" />
        </div>
      ))}
    </div>
  );
}

export function MyInstallments({ enrollments, enrollmentsLoading, enrollmentsError, onRetryEnrollments }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(1);
  const filter = installmentFilterOf(searchParams.get('status') ?? DEFAULT_INSTALLMENT_FILTER);

  const { installments, isLoading: installmentsLoading, isError: installmentsError, refetch } = useMyInstallments(enrollments);
  const { data: receipts } = useMisComprobantes();
  const receiptsByInvoice = useMemo(() => latestReceiptByInvoice(receipts), [receipts]);

  const loading = enrollmentsLoading || installmentsLoading;
  const searched = installments.filter((installment) => matchesInstallmentSearch(installment, search));
  const counts = countInstallmentsByFilter(searched, receiptsByInvoice);
  const visible = sortByDueDateDescending(
    searched.filter((installment) => matchesInstallmentFilter(installment, filter, receiptsByInvoice)),
  );
  const totalPages = Math.max(1, Math.ceil(visible.length / STANDARD_PAGE_SIZE));
  const currentPage = Math.min(page, totalPages);
  const pageRows = visible.slice((currentPage - 1) * STANDARD_PAGE_SIZE, currentPage * STANDARD_PAGE_SIZE);

  function changeSearch(value) {
    setSearch(value);
    setPage(1);
  }

  function selectFilter(key) {
    setPage(1);
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (key === DEFAULT_INSTALLMENT_FILTER) next.delete('status');
        else next.set('status', key);
        return next;
      },
      { replace: true },
    );
  }

  function emptyText() {
    if (enrollments.length === 0) return 'No tenés inscripciones activas.';
    if (search.trim()) return 'No hay resultados para esa búsqueda.';
    return filter.emptyText;
  }

  return (
    <>
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
        <Buscador
          value={search}
          onChange={changeSearch}
          placeholder="Buscar concepto o carrera…"
          ariaLabel="Buscar concepto o carrera"
          className="md:max-w-none sm:flex-1"
        />
        <Button asChild variant="outline" className="min-h-11 sm:ml-auto">
          <Link to={MY_CREDIT_NOTES_PATH}>Mis notas de crédito</Link>
        </Button>
      </div>

      <KpiSegmentedGroup label="Filtrar cuotas por estado">
        {INSTALLMENT_FILTERS.map((option) => (
          <KpiFilterChip
            key={option.key}
            variant="segmented"
            label={option.label}
            count={loading || enrollmentsError || installmentsError ? '–' : counts[option.key]}
            pressed={filter.key === option.key}
            onClick={() => selectFilter(option.key)}
          />
        ))}
      </KpiSegmentedGroup>

      <Card className="overflow-hidden p-0">
        {loading && <InstallmentsSkeleton />}

        {!loading && enrollmentsError && (
          <LoadErrorState onRetry={onRetryEnrollments} resource="tus inscripciones" bare />
        )}

        {!loading && !enrollmentsError && installmentsError && (
          <LoadErrorState onRetry={refetch} resource="tus cuotas" bare />
        )}

        {!loading && !enrollmentsError && !installmentsError && visible.length === 0 && (
          <EmptyState title={emptyText()} className="py-12" />
        )}

        {!loading && !enrollmentsError && !installmentsError && visible.length > 0 && (
          <>
            <Table className="min-w-[640px]">
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-5">Concepto</TableHead>
                  <TableHead>Vencimiento</TableHead>
                  <TableHead className="text-right">Importe</TableHead>
                  <TableHead>Estado</TableHead>
                  <TableHead className="pr-5">
                    <span className="sr-only">Abrir</span>
                  </TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {pageRows.map((installment) => (
                  <InstallmentRow key={installment.invoice.id} installment={installment} receiptsByInvoice={receiptsByInvoice} />
                ))}
              </TableBody>
            </Table>
            {totalPages > 1 ? (
              <Paginador
                page={currentPage}
                totalPages={totalPages}
                onChange={setPage}
                total={visible.length}
                pageSize={STANDARD_PAGE_SIZE}
              />
            ) : (
              <div className="border-t border-border px-4 py-3">
                <RangeSummary page={1} pageSize={STANDARD_PAGE_SIZE} total={visible.length} />
              </div>
            )}
          </>
        )}
      </Card>
    </>
  );
}
