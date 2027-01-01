import { useMemo, useState } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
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
import { paymentOriginState } from '@/hooks/usePaymentReturn';
import { formatDate, invoiceDisplayStatus, invoiceStatusInfo, isInvoicePayable, latestReceiptByInvoice } from '@/lib/billing';
import { cn } from '@/lib/utils';
import { ACCOUNT_ANCHOR } from '../advance-enrollment-fee/NextYearBlock';
import {
  accountTotals,
  installmentTitle,
  isFullyCoveredByScholarship,
  isLateFeeDebitNote,
  nextPayableByCurrency,
  orderAccountInstallments,
} from './accountInstallments';
import { AccountSummaryCard } from './AccountSummaryCard';
import { InvoiceAmountCell } from './InvoiceAmountCell';
import { InvoiceDetail } from './InvoiceDetail';
import { PaymentDateCell } from './PaymentDateCell';
import {
  DEFAULT_INSTALLMENT_FILTER,
  INSTALLMENT_FILTERS,
  countInstallmentsByFilter,
  installmentDisplayStatus,
  installmentFilterOf,
  installmentSubtitle,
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

function InstallmentConcept({ installment, receipt, next, originTitle }) {
  const { invoice } = installment;
  const note = isLateFeeDebitNote(invoice);
  const blocked = next && next.invoice.id !== invoice.id;
  const rejected = receipt?.status === 'REJECTED' && isInvoicePayable(invoice);
  const subtitle = note && originTitle ? `Recargo por mora de ${originTitle}` : installmentSubtitle(installment);
  return (
    <div className={cn('flex flex-col whitespace-normal', note && 'border-l-2 border-border pl-3')}>
      <span className="font-medium text-ink">{installmentTitle(installment)}</span>
      <span className="text-xs text-ink-faint">{subtitle}</span>
      {isFullyCoveredByScholarship(invoice) && <span className="text-xs text-ink-faint">Cubierta 100% por beca</span>}
      {blocked && <span className="text-xs text-ink-soft">Primero pagá: {installmentTitle(next)}</span>}
      {rejected && <span className="text-xs text-danger">Comprobante rechazado: {receipt.rejectionReason}</span>}
    </div>
  );
}

function InstallmentAction({ installment, receipt, next }) {
  const navigate = useNavigate();
  const { pathname, search } = useLocation();
  const { invoice } = installment;
  const underReview = invoiceDisplayStatus(invoice, receipt) === 'PAYMENT_UNDER_REVIEW';
  if (!underReview && !isInvoicePayable(invoice)) return null;
  const blocked = !underReview && next && next.invoice.id !== invoice.id;
  const step = underReview ? 'transferencia' : 'seleccion';
  const idle = receipt?.status === 'REJECTED' ? 'Volver a enviar' : 'Pagar';
  return (
    <div className="flex justify-end">
      <Button
        className="min-h-11"
        size="sm"
        variant={underReview || blocked ? 'outline' : 'primary'}
        disabled={blocked}
        onClick={() => navigate(`/alumno/pagos/${invoice.id}/${step}`, { state: paymentOriginState(`${pathname}${search}`, 'Volver a las cuotas') })}
      >
        {underReview ? 'Ver estado' : blocked ? 'Pagar' : idle}
      </Button>
    </div>
  );
}

function buildColumns(receiptsByInvoice, nextByCurrency, titlesById) {
  const nextFor = ({ invoice }) => (invoice.issuingReason === 'PROGRAM_ADMISSION' ? null : nextByCurrency.get(invoice.currency));
  return [
    {
      id: 'concept',
      header: 'Concepto',
      enableSorting: false,
      cell: ({ row }) => {
        const installment = row.original;
        const { invoice } = installment;
        const payable = isInvoicePayable(invoice) && invoiceDisplayStatus(invoice, receiptsByInvoice.get(invoice.id)) !== 'PAYMENT_UNDER_REVIEW';
        return (
          <InstallmentConcept
            installment={installment}
            receipt={receiptsByInvoice.get(invoice.id)}
            next={payable ? nextFor(installment) : null}
            originTitle={titlesById.get(invoice.originInvoiceId)}
          />
        );
      },
      meta: { cardTitle: true },
    },
    {
      id: 'dueDate',
      header: 'Vencimiento',
      enableSorting: false,
      cell: ({ row }) => <span className="text-ink-faint">{formatDate(row.original.invoice.dueDate) || '-'}</span>,
    },
    {
      id: 'paymentDate',
      header: 'Fecha de pago',
      enableSorting: false,
      cell: ({ row }) => <PaymentDateCell invoice={row.original.invoice} />,
    },
    {
      id: 'amount',
      header: 'Importe',
      enableSorting: false,
      cell: ({ row }) => <InvoiceAmountCell invoice={row.original.invoice} />,
      meta: { align: 'right' },
    },
    {
      id: 'status',
      header: 'Estado',
      enableSorting: false,
      cell: ({ row }) => {
        const statusInfo = invoiceStatusInfo(installmentDisplayStatus(row.original, receiptsByInvoice));
        return <StatusPill tone={statusInfo.tone}>{statusInfo.label}</StatusPill>;
      },
    },
    {
      id: 'action',
      header: '',
      enableSorting: false,
      cell: ({ row }) => (
        <InstallmentAction
          installment={row.original}
          receipt={receiptsByInvoice.get(row.original.invoice.id)}
          next={nextFor(row.original)}
        />
      ),
    },
  ];
}

export function MyInstallments({ enrollments, enrollmentsLoading, enrollmentsError, onRetryEnrollments }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const [search, setSearch] = useState('');
  const filter = installmentFilterOf(searchParams.get('status') ?? DEFAULT_INSTALLMENT_FILTER);
  const careerKey = searchParams.get('carrera') ?? ALL_CAREERS;

  const { installments, isLoading: installmentsLoading, isError: installmentsError, refetch } = useMyInstallments(enrollments);
  const { data: receipts } = useMisComprobantes();
  const receiptsByInvoice = useMemo(() => latestReceiptByInvoice(receipts), [receipts]);
  const nextByCurrency = nextPayableByCurrency(installments, receiptsByInvoice);
  const titlesById = new Map(installments.map((installment) => [installment.invoice.id, installmentTitle(installment)]));
  const columns = buildColumns(receiptsByInvoice, nextByCurrency, titlesById);

  const loading = enrollmentsLoading || installmentsLoading;
  const ofCareer = installments.filter(
    (installment) => careerKey === ALL_CAREERS || enrollmentKey(installment.enrollmentType, installment.enrollmentId) === careerKey,
  );
  const searched = ofCareer.filter((installment) => matchesInstallmentSearch(installment, search));
  const counts = countInstallmentsByFilter(searched, receiptsByInvoice);
  const visible = orderAccountInstallments(
    searched.filter((installment) => matchesInstallmentFilter(installment, filter, receiptsByInvoice)),
  );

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
      <AccountSummaryCard totals={showTable ? accountTotals(installments, receiptsByInvoice) : null} />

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
        <div id={ACCOUNT_ANCHOR}>
          <DataTable
            key={`${filter.key}:${careerKey}:${search}`}
            columns={columns}
            data={visible}
            getRowId={(installment) => String(installment.invoice.id)}
            renderExpanded={(row) => <InvoiceDetail invoice={row.original.invoice} />}
            expandLabel={(installment) => `Ver detalle de ${installmentTitle(installment)}`}
            expandOnRowClick
            emptyState={<EmptyState title={emptyText()} className="py-12" />}
            caption="Cuotas"
            minWidth={760}
          />
        </div>
      )}
    </>
  );
}
