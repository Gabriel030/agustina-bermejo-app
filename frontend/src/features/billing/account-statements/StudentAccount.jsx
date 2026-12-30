import { Fragment, useEffect, useState } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { ChevronDown, ChevronUp, CreditCard, FilePlus2, ReceiptText } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';
import { Table, TableHeader, TableBody, TableRow, TableHead, TableCell } from '@/components/ui/table';
import { formatDate, invoiceDisplayStatus, invoiceStatusInfo, invoiceSubtitle, invoiceTitle, isInvoicePayable } from '@/lib/billing';
import { sumMoney } from '@/features/billing/dashboard/dashboardMetrics';
import { AdvanceEnrollmentFeeStaffSection } from '@/features/billing/advance-enrollment-fee/AdvanceEnrollmentFeeStaffSection';
import { AnnualUpfrontStaffSection } from '@/features/billing/annual-upfront/AnnualUpfrontStaffSection';
import { CashPaymentDialog } from '@/features/billing/components/CashPaymentDialog';
import { StudentCreditAllocationsCard } from '@/features/billing/credit-allocations/StudentCreditAllocationsCard';
import { STUDENT_PAYMENTS_ANCHOR, StudentPaymentsCard } from '@/features/billing/payment-reversals/StudentPaymentsCard';
import { CancelInvoiceDialog } from '@/features/billing/credit-notes/CancelInvoiceDialog';
import { InvoiceActions } from '@/features/billing/credit-notes/InvoiceActions';
import { PendingAuthorizationBanner } from '@/features/billing/credit-notes/PendingAuthorizationBanner';
import { StudentCreditNotesSection } from '@/features/billing/credit-notes/StudentCreditNotesSection';
import { pendingAuthorizationOf } from '@/features/billing/credit-notes/creditNotes';
import { useStudentCreditBalance } from '@/features/billing/hooks/useCreditNotes';
import { InvoiceAmountCell } from '@/features/billing/components/InvoiceAmountCell';
import { InvoiceDetail } from '@/features/billing/components/InvoiceDetail';
import { PaymentDateCell } from '@/features/billing/components/PaymentDateCell';
import { useExpandedRows } from '@/features/billing/hooks/useExpandedRows';
import { formatMoney, moneyValue } from '@/lib/utils';
import { useLegajoAlumno } from '@/features/identity';
import { useAdminBillingOverview } from '@/hooks/useBilling';
import { useRoleBasePath } from '@/features/academic-structure';
import { smoothScrollBehavior } from '@/lib/scrollBehavior';
import { PAYMENT_STANDING_CONFIG } from '@/features/billing/paymentStanding';
import { openReceiptFile } from './openReceiptFile';
import { useCan } from '@/hooks/useCan';
import { useMyModules } from '@/hooks/useMyModules';

function formatMonto(money) {
  return formatMoney(money) || '-';
}

function scrollToStudentPayments() {
  document.getElementById(STUDENT_PAYMENTS_ANCHOR)?.scrollIntoView({ behavior: smoothScrollBehavior(), block: 'start' });
}

function InvoicesTable({ invoices, billing }) {
  const { isExpanded, toggle } = useExpandedRows();

  return (
    <Table className="min-w-[760px]">
      <TableHeader>
        <TableRow>
          <TableHead>Concepto</TableHead>
          <TableHead>Vencimiento</TableHead>
          <TableHead>Fecha de pago</TableHead>
          <TableHead className="text-right">Importe</TableHead>
          <TableHead>Estado</TableHead>
          <TableHead className="w-10" />
        </TableRow>
      </TableHeader>
      <TableBody>
        {invoices.map((inv) => {
          const statusInfo = invoiceStatusInfo(invoiceDisplayStatus(inv));
          const open = isExpanded(inv.id);
          const awaitingAuthorization = pendingAuthorizationOf(inv) != null;
          const concept = invoiceTitle(inv);
          return (
            <Fragment key={inv.id}>
              <TableRow className="cursor-pointer" onClick={() => toggle(inv.id)}>
                <TableCell className="font-medium">
                  {concept}
                  {invoiceSubtitle(inv) && <small className="block text-xs font-normal text-ink-faint">{invoiceSubtitle(inv)}</small>}
                </TableCell>
                <TableCell className="text-ink-faint">{formatDate(inv.dueDate)}</TableCell>
                <TableCell>
                  <PaymentDateCell invoice={inv} />
                </TableCell>
                <TableCell className="text-right">
                  <InvoiceAmountCell invoice={inv} />
                </TableCell>
                <TableCell>
                  <div className="flex flex-wrap items-center gap-1.5">
                    <StatusPill tone={statusInfo.tone}>
                      {inv.paymentStatus === 'CANCELLED' && inv.invoiceType === 'LATE_FEE' ? 'Recargo anulado' : statusInfo.label}
                    </StatusPill>
                    {awaitingAuthorization && (
                      <StatusPill tone="warning" dot>
                        Autorización pendiente
                      </StatusPill>
                    )}
                  </div>
                </TableCell>
                <TableCell>
                  <Button
                    variant="ghost"
                    size="icon-xs"
                    type="button"
                    aria-expanded={open}
                    aria-controls={`invoice-detail-${inv.id}`}
                    aria-label={`Ver detalle de ${concept}`}
                    className="text-ink-faint">
                    {open ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                  </Button>
                </TableCell>
              </TableRow>
              {open && (
                <TableRow id={`invoice-detail-${inv.id}`} className="hover:bg-transparent">
                  <TableCell colSpan={6} className="bg-neutral-bg/40 px-4">
                    <InvoiceDetail
                      invoice={inv}
                      onViewReceipt={openReceiptFile}
                      onViewPayments={scrollToStudentPayments}
                      reviewLink
                      showDocumentStatus
                      actions={
                        <InvoiceActions
                          invoice={inv}
                          invoices={billing.invoices}
                          studentId={billing.studentId}
                          studentName={billing.studentName}
                          onCancel={billing.onCancel}
                        />
                      }
                    />
                  </TableCell>
                </TableRow>
              )}
            </Fragment>
          );
        })}
      </TableBody>
    </Table>
  );
}

function EnrollmentCard({ enrollment, billing, defaultExpanded = false }) {
  const isProgram = enrollment.enrollmentType === 'PROGRAM';
  const [expanded, setExpanded] = useState(defaultExpanded);

  const standingInfo = PAYMENT_STANDING_CONFIG[enrollment.paymentStatus] ?? {
    label: enrollment.paymentStatus,
    tone: 'neutral',
  };

  const invoices = enrollment.invoices ?? [];

  const productLabel = `${enrollment.enrollmentType === 'COURSE' ? 'Curso' : 'Carrera'}: ${enrollment.productName ?? enrollment.enrollmentId}`;

  return (
    <div className="rounded-control border border-border bg-surface">
      <Button
        type="button"
        variant="ghost"
        aria-expanded={expanded}
        onClick={() => setExpanded((v) => !v)}
        className="flex h-auto min-h-11 w-full justify-start gap-4 rounded-control border-0 p-4 text-left font-normal whitespace-normal hover:bg-transparent dark:hover:bg-transparent hover:text-inherit active:not-aria-[haspopup]:translate-y-0 aria-expanded:bg-transparent aria-expanded:text-inherit md:min-h-0"
      >
        <div className="flex-1 min-w-0">
          <p className="truncate text-base font-semibold text-ink">{productLabel}</p>
          {enrollment.paymentStatusUpdatedAt && (
            <p className="text-xs text-ink-faint">
              Desde {formatDate(enrollment.paymentStatusUpdatedAt)}
            </p>
          )}
        </div>
        <StatusPill tone={standingInfo.tone}>{standingInfo.label}</StatusPill>
        {expanded ? <ChevronUp size={16} className="shrink-0 text-ink-faint" /> : <ChevronDown size={16} className="shrink-0 text-ink-faint" />}
      </Button>

      {expanded && (
        <div className="flex flex-col gap-3 border-t border-border px-4 pb-4 pt-3">
          {isProgram && <AnnualUpfrontStaffSection enrollmentId={enrollment.enrollmentId} studentId={billing.studentId} />}
          {isProgram && <AdvanceEnrollmentFeeStaffSection enrollmentId={enrollment.enrollmentId} invoices={invoices} />}
          {invoices.length === 0 ? (
            <p className="py-4 text-center text-sm text-ink-faint">Sin cuotas generadas todavía.</p>
          ) : (
            <InvoicesTable invoices={invoices} billing={billing} />
          )}

        </div>
      )}
    </div>
  );
}

function payableInvoicesOf(overview) {
  return (overview ?? []).flatMap((enrollment) => enrollment.invoices ?? []).filter(
    (invoice) => isInvoicePayable(invoice) && invoiceDisplayStatus(invoice) !== 'PAYMENT_UNDER_REVIEW',
  );
}

function cashCurrencyOf(overview) {
  return payableInvoicesOf(overview)[0]?.outstandingAmount?.currency ?? 'ARS';
}

function outstandingDebtOf(overview) {
  const invoices = payableInvoicesOf(overview);
  if (invoices.length === 0) return null;
  const currencies = new Set(invoices.map((invoice) => invoice.outstandingAmount?.currency));
  if (currencies.size !== 1) return null;
  return sumMoney(invoices.map((invoice) => invoice.outstandingAmount));
}

function UploadReceiptButton({ disabled, reason, onClick }) {
  const button = (
    <Button variant="outline" className="w-full sm:w-auto" onClick={onClick} disabled={disabled}>
      <ReceiptText />
      Cargar comprobante
    </Button>
  );
  if (!reason) return button;
  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild>
          <span tabIndex={0} className="inline-flex w-full sm:w-auto [&>button]:w-full">
            {button}
          </span>
        </TooltipTrigger>
        <TooltipContent>{reason}</TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}

export function StudentAccount({ studentId }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const location = useLocation();
  const navigate = useNavigate();
  const [showCashPayment, setShowCashPayment] = useState(false);
  const [cancelTarget, setCancelTarget] = useState(null);
  const canRegisterCash = useCan('billing.register_cash_payment');
  const canSubmitReceipt = useCan('billing.submit_bank_transfer_receipt');

  const canCreateCharge = useCan('enrollment.create_ad_hoc_invoice');
  const { billingMode } = useMyModules();
  const { data: selectedStudent, isError: studentFailed } = useLegajoAlumno(studentId);
  const {
    data: overview,
    isLoading: loadingOverview,
    isFetching: fetchingOverview,
    isError: overviewFailed,
    refetch: refetchOverview,
  } = useAdminBillingOverview(studentId);
  const { data: creditBalance } = useStudentCreditBalance(studentId);
  const debtIsCurrent = !fetchingOverview && !overviewFailed;

  const allInvoices = (overview ?? []).flatMap((enrollment) => enrollment.invoices ?? []);
  const debt = debtIsCurrent ? outstandingDebtOf(overview) : null;
  const hasPayableInvoices = payableInvoicesOf(overview).length > 0;
  const accountBase = useRoleBasePath();
  const availableCredit = creditBalance?.availableCredit;
  const studentName = selectedStudent ? `${selectedStudent.apellido}, ${selectedStudent.nombre}` : undefined;
  const requestedCancelId = location.state?.cancelInvoiceId;

  useEffect(() => {
    if (!requestedCancelId || !overview) return;
    const target = overview.flatMap((enrollment) => enrollment.invoices ?? []).find((invoice) => invoice.id === requestedCancelId);
    if (target) setCancelTarget(target);
    navigate(`${location.pathname}${location.search}`, { replace: true, state: null });
  }, [requestedCancelId, overview, location.pathname, location.search, navigate]);

  function backToList() {
    const next = new URLSearchParams(searchParams);
    next.delete('alumno');
    setSearchParams(next);
  }

  const billing = {
    invoices: allInvoices,
    studentId,
    studentName,
    onCancel: (invoice) => setCancelTarget(invoice),
  };

  return (
    <div className="flex flex-col gap-5">
      {selectedStudent ? (
        <Card className="p-4">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div className="min-w-0">
              <p className="font-semibold text-ink">
                {selectedStudent.apellido}, {selectedStudent.nombre}
              </p>
              <p className="text-sm text-ink-faint">DNI {selectedStudent.dni}</p>
            </div>
            <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:gap-4">
              {availableCredit && moneyValue(availableCredit) > 0 && (
                <div className="sm:text-right">
                  <p className="text-xs text-ink-faint">Saldo a favor</p>
                  <p className="text-lg font-semibold tabular-nums text-success">{formatMonto(availableCredit)}</p>
                </div>
              )}
              {debt && (
                <div className="sm:text-right">
                  <p className="text-xs text-ink-faint">Deuda</p>
                  <p className="text-lg font-semibold tabular-nums text-ink">{formatMonto(debt)}</p>
                </div>
              )}
              <div className="flex flex-col gap-2 sm:flex-row">
                {canRegisterCash && (
                  <Button variant="primary" className="w-full sm:w-auto" onClick={() => setShowCashPayment(true)} disabled={!debtIsCurrent}>
                    <CreditCard size={14} className="mr-1.5" />
                    Cobrar en efectivo
                  </Button>
                )}
                {canSubmitReceipt && (
                  <UploadReceiptButton
                    disabled={!debtIsCurrent || !hasPayableInvoices}
                    reason={debtIsCurrent && !hasPayableInvoices ? 'No tiene cuotas pendientes.' : null}
                    onClick={() => navigate(`${accountBase}/facturacion/alumnos/${studentId}/cargar-comprobante`)}
                  />
                )}
                {canCreateCharge && billingMode === 'FULL' && (
                  <Button variant="outline" className="w-full sm:w-auto" onClick={() => navigate(`${accountBase}/facturacion/alumnos/${studentId}/nuevo-cargo`)}>
                    <FilePlus2 />
                    Nuevo cargo
                  </Button>
                )}
                <Button variant="outline" className="w-full sm:w-auto" onClick={backToList}>
                  Volver a la lista
                </Button>
              </div>
            </div>
          </div>
        </Card>
      ) : !studentFailed ? (
        <Skeleton className="h-20 w-full rounded-control" />
      ) : (
        <EmptyState
          title="No pudimos cargar al alumno"
          description="Volvé a la lista y elegilo de nuevo."
          action={
            <Button variant="outline" onClick={backToList}>
              Volver a la lista
            </Button>
          }
        />
      )}

      {overviewFailed && (
        <div role="alert" className="flex flex-col gap-2 rounded-card bg-danger-bg px-4 py-3 text-sm text-danger sm:flex-row sm:items-center sm:justify-between">
          <span>No pudimos actualizar la deuda del alumno. Hasta recargarla no se puede cobrar.</span>
          <Button variant="outline" onClick={() => refetchOverview()}>
            Reintentar
          </Button>
        </div>
      )}

      {selectedStudent && showCashPayment && (
        <CashPaymentDialog
          student={selectedStudent}
          currency={cashCurrencyOf(overview)}
          totalDebt={debt}
          onClose={() => setShowCashPayment(false)}
          onStudentGone={() => {
            setShowCashPayment(false);
            backToList();
          }}
        />
      )}

      {studentId && (
        <>
          <PendingAuthorizationBanner invoices={allInvoices} studentName={studentName} />
          {loadingOverview && (
            <div className="flex flex-col gap-3">
              <Skeleton className="h-16 w-full rounded-control" />
              <Skeleton className="h-16 w-full rounded-control" />
            </div>
          )}
          {!loadingOverview && (!overview || overview.length === 0) && (
            <EmptyState
              title="Sin inscripciones"
              description="Este alumno no tiene inscripciones a cursos ni carreras."
            />
          )}
          {!loadingOverview &&
            overview?.map((enrollment) => (
              <EnrollmentCard
                key={`${enrollment.enrollmentType}-${enrollment.enrollmentId}`}
                enrollment={enrollment}
                billing={billing}
                defaultExpanded={overview.length === 1}
              />
            ))}
          <StudentCreditNotesSection studentId={studentId} invoices={allInvoices} />
          <StudentPaymentsCard studentId={studentId} invoices={allInvoices} />
          <StudentCreditAllocationsCard studentId={studentId} />
        </>
      )}

      {cancelTarget && (
        <CancelInvoiceDialog key={cancelTarget.id} invoice={cancelTarget} studentId={studentId} onClose={() => setCancelTarget(null)} />
      )}
    </div>
  );
}

