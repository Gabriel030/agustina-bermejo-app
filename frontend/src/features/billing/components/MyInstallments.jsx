import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { DataTable } from '@/components/table/DataTable';
import { useMisComprobantes } from '@/hooks/useBilling';
import { formatDate, invoiceStatusInfo, invoiceSubtitle, invoiceTitle, latestReceiptByInvoice } from '@/lib/billing';
import { moneyValue } from '@/lib/utils';
import { MY_CREDIT_NOTES_PATH } from '../credit-notes/CreditBalanceCard';
import { InvoiceAmountCell } from './InvoiceAmountCell';
import {
  DEFAULT_INSTALLMENT_FILTER,
  INSTALLMENT_FILTERS,
  countInstallmentsByFilter,
  installmentDisplayStatus,
  installmentFilterOf,
  matchesInstallmentFilter,
  matchesInstallmentSearch,
} from './installmentFilters';
import { useMyInstallments } from '../hooks/useMyInstallments';

function InstallmentsSkeleton() {
  return (
    <div className="flex flex-col divide-y divide-border rounded-card border border-border bg-surface" aria-busy="true">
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

const ALL_CAREERS = 'all';

function enrollmentKey(type, id) {
  return `${type}:${id}`;
}

function buildColumns(receiptsByInvoice) {
  return [
    {
      id: 'concept',
      header: 'Concepto',
      accessorFn: (installment) => invoiceTitle(installment.invoice),
      cell: ({ row }) => {
        const { invoice, enrollmentType, enrollmentId, productName } = row.original;
        const concept = invoiceTitle(invoice);
        const subtitle = invoiceSubtitle(invoice);
        return (
          <Link
            to={`/alumno/pagos/${enrollmentType}/${enrollmentId}`}
            aria-label={`Ver ${concept}${productName ? ` de ${productName}` : ''}`}
            className="font-medium text-ink"
          >
            {concept}
            {subtitle && <small className="block text-xs font-normal text-ink-faint">{subtitle}</small>}
          </Link>
        );
      },
      meta: { cardTitle: true },
    },
    {
      id: 'career',
      header: 'Carrera',
      accessorFn: (installment) => installment.productName ?? '',
      cell: ({ row }) => <span className="whitespace-normal text-ink-soft">{row.original.productName}</span>,
    },
    {
      id: 'dueDate',
      header: 'Vencimiento',
      accessorFn: (installment) => installment.invoice.dueDate ?? '',
      cell: ({ row }) => <span className="text-ink-faint">{formatDate(row.original.invoice.dueDate) || '-'}</span>,
    },
    {
      id: 'amount',
      header: 'Importe',
      accessorFn: (installment) => moneyValue(installment.invoice.totalAmount),
      cell: ({ row }) => <InvoiceAmountCell invoice={row.original.invoice} />,
      meta: { align: 'right' },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (installment) => invoiceStatusInfo(installmentDisplayStatus(installment, receiptsByInvoice)).label,
      cell: ({ row }) => {
        const statusInfo = invoiceStatusInfo(installmentDisplayStatus(row.original, receiptsByInvoice));
        return <StatusPill tone={statusInfo.tone}>{statusInfo.label}</StatusPill>;
      },
    },
  ];
}

export function MyInstallments({ enrollments, enrollmentsLoading, enrollmentsError, onRetryEnrollments }) {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const [search, setSearch] = useState('');
  const filter = installmentFilterOf(searchParams.get('status') ?? DEFAULT_INSTALLMENT_FILTER);
  const careerKey = searchParams.get('carrera') ?? ALL_CAREERS;

  const { installments, isLoading: installmentsLoading, isError: installmentsError, refetch } = useMyInstallments(enrollments);
  const { data: receipts } = useMisComprobantes();
  const receiptsByInvoice = useMemo(() => latestReceiptByInvoice(receipts), [receipts]);
  const columns = useMemo(() => buildColumns(receiptsByInvoice), [receiptsByInvoice]);

  const loading = enrollmentsLoading || installmentsLoading;
  const ofCareer = installments.filter(
    (installment) => careerKey === ALL_CAREERS || enrollmentKey(installment.enrollmentType, installment.enrollmentId) === careerKey,
  );
  const searched = ofCareer.filter((installment) => matchesInstallmentSearch(installment, search));
  const counts = countInstallmentsByFilter(searched, receiptsByInvoice);
  const visible = searched.filter((installment) => matchesInstallmentFilter(installment, filter, receiptsByInvoice));

  function updateParam(key, value, defaultValue) {
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (value === defaultValue) next.delete(key);
        else next.set(key, value);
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

  const showTable = !loading && !enrollmentsError && !installmentsError;

  return (
    <>
      <div className="flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:items-center">
        <Buscador
          value={search}
          onChange={setSearch}
          placeholder="Buscar concepto o carrera…"
          ariaLabel="Buscar concepto o carrera"
        />
        <div className="flex flex-col gap-3 sm:ml-auto sm:flex-row sm:items-center">
          <Select value={careerKey} onValueChange={(value) => updateParam('carrera', value, ALL_CAREERS)}>
            <SelectTrigger aria-label="Carrera" className="w-full data-[size=default]:h-11 sm:w-72">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={ALL_CAREERS}>Todas las carreras y cursos</SelectItem>
              {enrollments.map((enrollment) => (
                <SelectItem key={enrollmentKey(enrollment.type, enrollment.id)} value={enrollmentKey(enrollment.type, enrollment.id)}>
                  {enrollment.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Button asChild variant="outline" className="min-h-11">
            <Link to={MY_CREDIT_NOTES_PATH}>Mis notas de crédito</Link>
          </Button>
        </div>
      </div>

      <KpiSegmentedGroup label="Filtrar cuotas por estado">
        {INSTALLMENT_FILTERS.map((option) => (
          <KpiFilterChip
            key={option.key}
            variant="segmented"
            label={option.label}
            count={loading || enrollmentsError || installmentsError ? '–' : counts[option.key]}
            pressed={filter.key === option.key}
            onClick={() => updateParam('status', option.key, DEFAULT_INSTALLMENT_FILTER)}
          />
        ))}
      </KpiSegmentedGroup>

      {loading && <InstallmentsSkeleton />}

      {!loading && enrollmentsError && <LoadErrorState onRetry={onRetryEnrollments} resource="tus inscripciones" />}

      {!loading && !enrollmentsError && installmentsError && <LoadErrorState onRetry={refetch} resource="tus cuotas" />}

      {showTable && (
        <DataTable
          columns={columns}
          data={visible}
          getRowId={(installment) => String(installment.invoice.id)}
          initialSorting={[{ id: 'dueDate', desc: true }]}
          onRowClick={(installment) => navigate(`/alumno/pagos/${installment.enrollmentType}/${installment.enrollmentId}`)}
          emptyState={<EmptyState title={emptyText()} className="py-12" />}
          caption="Cuotas"
        />
      )}
    </>
  );
}
