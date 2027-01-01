import { TRANSFER_STEPS, methodSelectionPath, visitedUpTo } from '@/features/billing/paymentSteps';
import { useEffect, useRef, useState } from 'react';
import { Navigate, useLocation, useParams, useSearchParams } from 'react-router-dom';
import { API_BASE_URL } from '@/api/client';
import { usePaymentReturn } from '@/hooks/usePaymentReturn';
import { Copy, Check, Clock, CheckCircle, XCircle } from 'lucide-react';
import { Card } from '@/components/Card';
import { Stepper } from '@/components/Stepper';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { InvoiceSummary } from '@/features/billing/components/InvoiceSummary';
import { BankTransferReceiptForm } from '@/features/billing/components/BankTransferReceiptForm';
import { useAuth } from '@/context/AuthContext';
import { useMisSolicitudesCarrera } from '@/features/enrollment';
import { usePaymentConfig, useMisComprobantes, usePriceBreakdown, useMyOpenInvoices } from '@/hooks/useBilling';
import { isAcceptancePending, useCourseUpfrontTerms } from '@/features/billing/course-upfront/useCourseUpfrontTerms';
import { formatDate, formatMoney, invoiceConcept } from '@/lib/billing';
import {
  isPartialReceipt,
  latestReceiptCovering,
  orderedPayableInvoices,
  receiptTrackingRows,
} from '@/lib/bankTransferReceipt';
import { smoothScrollBehavior } from '@/lib/scrollBehavior';


function useCopied() {
  const [copiado, setCopiado] = useState(false);
  function copiar(texto) {
    navigator.clipboard.writeText(texto).then(() => {
      setCopiado(true);
      setTimeout(() => setCopiado(false), 2000);
    });
  }
  return { copiado, copiar };
}

function DatoField({ label, value }) {
  const { copiado, copiar } = useCopied();
  if (!value) return null;
  return (
    <div className="flex items-center justify-between gap-4 py-2.5">
      <div>
        <p className="text-size-11 font-semibold uppercase tracking-wide text-ink-faint">{label}</p>
        <p className="mt-0.5 font-mono font-semibold">{value}</p>
      </div>
      <Button
        variant="outline"
        size="icon"
        type="button"
        onClick={() => copiar(value)}
        className="min-h-11 shrink-0 text-ink-faint hover:border-primary hover:text-primary"
        title="Copiar"
        aria-label={`Copiar ${label}`}>
        {copiado ? <Check size={14} /> : <Copy size={14} />}
      </Button>
    </div>
  );
}

function PasoDatos({ config, amount, onNext, onChangeMethod }) {
  return (
    <div className="flex flex-col gap-6">
      <Card className="divide-y divide-border p-5">
        <DatoField label="Titular" value={config?.accountHolder} />
        <DatoField label="CBU" value={config?.bankCbu} />
        <DatoField label="Alias" value={config?.bankAlias} />
      </Card>

      {config?.qrImageUrl && (
        <Card className="flex flex-col items-center gap-3 p-5">
          <p className="text-sm font-semibold text-ink-faint">Código QR de pago</p>
          <img
            src={`${API_BASE_URL}${config.qrImageUrl}`}
            alt="QR de pago"
            className="h-48 w-48 rounded-card object-contain"
          />
        </Card>
      )}

      <p className="text-sm text-ink-faint">
        {amount != null
          ? `Transferí exactamente ${formatMoney(amount)} y luego subí el comprobante en el siguiente paso.`
          : 'Realizá la transferencia por el monto exacto de la cuota y luego subí el comprobante en el siguiente paso.'}
      </p>

      <Button className="min-h-11" variant="primary" onClick={onNext}>
        Ya transferí — subir comprobante
      </Button>
      <Button className="min-h-11" variant="outline" onClick={onChangeMethod}>
        Cambiar medio de pago
      </Button>
    </div>
  );
}

function PasoComprobante({ invoiceId, breakdown, breakdownQuery, onSuccess, onViewReceipt }) {
  const { usuario } = useAuth();
  const { invoices, isLoading } = useMyOpenInvoices();

  if (breakdownQuery.isError && !breakdown) {
    return <LoadErrorState bare error={breakdownQuery.error} resource="los datos de la cuota" onRetry={breakdownQuery.refetch} />;
  }
  if (isLoading || !breakdown) return <Skeleton className="h-64" />;

  const { selectable, underReview } = orderedPayableInvoices(invoices);
  const position = selectable.findIndex((invoice) => invoice.id === Number(invoiceId));
  const fallback = [
    {
      id: Number(invoiceId),
      title: invoiceConcept(breakdown.feeType, breakdown.period),
      dueDate: null,
      outstanding: breakdown.remainingBalance,
      paymentStatus: breakdown.status,
    },
  ];
  const usingList = position >= 0;
  const holder = usuario ? `${usuario.nombre ?? ''} ${usuario.apellido ?? ''}`.trim() : '';

  return (
    <BankTransferReceiptForm
      invoices={usingList ? selectable : fallback}
      underReview={usingList ? underReview : []}
      initialCount={usingList ? position + 1 : 1}
      defaultHolderName={holder}
      onSubmitted={onSuccess}
      onViewReceipt={onViewReceipt}
    />
  );
}

const RECEIPT_STATUS = {
  PENDING_REVIEW: {
    label: 'Comprobante en revisión',
    icon: Clock,
    tone: 'warning',
    text: 'Lo estamos revisando. Te avisamos apenas esté listo.',
  },
  PARTIAL: {
    label: 'Revisamos parte de tu transferencia',
    icon: Clock,
    tone: 'warning',
    text: 'El monto que transferiste cubre solo las primeras cuotas. Las otras siguen pendientes.',
  },
  APPROVED: { label: 'Comprobante aprobado', icon: CheckCircle, tone: 'success', text: null },
  APPLIED_TO_DEBT: { label: 'Aprobado, aplicado a deuda anterior', icon: Clock, tone: 'warning', text: null },
  DATE_MISMATCH: {
    label: 'La fecha de la transferencia no coincide',
    icon: XCircle,
    tone: 'danger',
    text: 'La fecha que figura en el banco es distinta de la del día en que subiste el comprobante, así que no lo pudimos aprobar.',
  },
  REJECTED: {
    label: 'Comprobante rechazado',
    icon: XCircle,
    tone: 'danger',
    text: 'Revisó tu comprobante una persona de Secretaría y no lo pudo aprobar.',
  },
};

const TRACKING_PILL = {
  review: { tone: 'warning', label: 'En revisión' },
  paid: { tone: 'success', label: 'Pagada' },
  pending: { tone: 'neutral', label: 'Pendiente' },
};

const TRACKING_NOTE = {
  review: 'Incluida en tu comprobante en revisión',
  paid: 'Acreditada con tu comprobante',
  pending: 'Sigue pendiente de pago',
};

const TONE_CLASS = { warning: 'text-warning', success: 'text-success', danger: 'text-danger', neutral: 'text-ink-faint' };

function trackingKey(receipt) {
  if (receipt.status === 'REJECTED') return receipt.rejectionCode === 'TRANSFER_DATE_MISMATCH' ? 'DATE_MISMATCH' : 'REJECTED';
  if (receipt.status === 'PENDING_REVIEW' && isPartialReceipt(receipt)) return 'PARTIAL';
  return receipt.status;
}

function textoDePagoAprobado(solicitud) {
  if (!solicitud) return 'Registramos tu pago. Ya podés ver el detalle en Pagos.';
  if (solicitud.admissionInvoice?.paymentStatus !== 'PAID') {
    return 'Aprobamos tu comprobante, pero el monto acreditado todavía no alcanza a cubrir la matrícula de ingreso completa. Revisá el detalle en Mis pagos.';
  }
  if (solicitud.programEnrollmentId) return `Tu pago fue confirmado. Ya estás inscripto en ${solicitud.programName}.`;
  return `Tu pago fue confirmado. Estamos confirmando tu inscripción en ${solicitud.programName}.`;
}

const UNDER_REVIEW = ['PENDING_REVIEW', 'PARTIAL'];

function summaryLabels(status) {
  if (UNDER_REVIEW.includes(status)) return { eyebrow: 'Tu pago', totalLabel: 'Importe en revisión' };
  if (status === 'APPLIED_TO_DEBT') return { eyebrow: 'Tu pago', totalLabel: 'Importe pendiente' };
  return {};
}

function ReceiptDetails({ receipt }) {
  const entries = [
    ['Número de operación', receipt.operationNumber],
    ['Monto', receipt.declaredAmount ? formatMoney(receipt.declaredAmount) : null],
    ['Fecha', receipt.transferDate ? formatDate(receipt.transferDate) : null],
  ].filter(([, value]) => value);
  if (entries.length === 0) return null;
  return (
    <dl className="grid grid-cols-[auto_minmax(0,1fr)] gap-x-4 gap-y-1.5 border-t border-border pt-3 text-sm">
      {entries.map(([label, value]) => (
        <div key={label} className="contents">
          <dt className="text-ink-faint">{label}</dt>
          <dd className="text-right font-semibold text-ink">{value}</dd>
        </div>
      ))}
    </dl>
  );
}

function PasoEstado({ invoiceId, onResend }) {
  const { originLabel, goToOrigin } = usePaymentReturn();
  const { data: comprobantes, isLoading, isFetching, isError, error, refetch } = useMisComprobantes();
  const comprobante = latestReceiptCovering(comprobantes, Number(invoiceId));
  const { data: solicitudes } = useMisSolicitudesCarrera();
  const solicitudDeMatricula = (solicitudes ?? []).find((s) => s.admissionInvoice?.id === parseInt(invoiceId, 10));

  if (isLoading || (isFetching && !comprobante)) return <Skeleton className="h-32" />;

  if (isError && !comprobante) {
    return <LoadErrorState bare error={error} resource="el comprobante" onRetry={refetch} />;
  }

  if (!comprobante) {
    return (
      <Card className="p-6 text-center text-sm text-ink-faint">
        No se encontró el comprobante. Intentá recargar la página.
      </Card>
    );
  }

  const key = trackingKey(comprobante);
  const info = RECEIPT_STATUS[key] ?? { label: comprobante.status, icon: Clock, tone: 'neutral', text: null };
  const Icon = info.icon;
  const rejected = comprobante.status === 'REJECTED';
  const rows = receiptTrackingRows(comprobante);
  const description = key === 'APPROVED' ? textoDePagoAprobado(solicitudDeMatricula) : info.text;

  return (
    <div className="flex flex-col gap-4">
      <Card className="flex flex-col items-center gap-4 p-8 text-center">
        <Icon size={48} className={TONE_CLASS[info.tone]} aria-hidden="true" />
        <div>
          <p className="text-lg font-bold">{info.label}</p>
          {description && <p className="mt-1 text-sm text-ink-faint">{description}</p>}
          {key === 'REJECTED' && comprobante.rejectionReason && (
            <p className="mt-3 rounded-card bg-danger-bg px-4 py-2 text-sm font-semibold text-danger">{comprobante.rejectionReason}</p>
          )}
        </div>
      </Card>

      {(rows.length > 0 || comprobante.operationNumber) && (
        <Card className="flex flex-col gap-3 p-5">
          {rows.length > 0 && (
            <>
              <h2 className="font-heading text-base font-bold text-ink">Tus cuotas</h2>
              <ul className="flex flex-col gap-1.5">
                {rows.map((row) => {
                  const pill = TRACKING_PILL[row.status];
                  const noteId = `tracking-note-${row.id}`;
                  return (
                    <li
                      key={row.id}
                      aria-describedby={noteId}
                      className="flex items-center justify-between gap-3 rounded-control border border-border px-4 py-3"
                    >
                      <span className="flex min-w-0 flex-col gap-0.5">
                        <span className="truncate text-sm font-semibold text-ink">{row.title}</span>
                        <span id={noteId} className="text-xs text-ink-faint">
                          {TRACKING_NOTE[row.status]}
                        </span>
                      </span>
                      <span className="flex shrink-0 items-center gap-3">
                        <span className="text-sm font-semibold tabular-nums text-ink">{formatMoney(row.outstanding)}</span>
                        <StatusPill tone={pill.tone}>{pill.label}</StatusPill>
                      </span>
                    </li>
                  );
                })}
              </ul>
            </>
          )}
          <ReceiptDetails receipt={comprobante} />
        </Card>
      )}

      {rejected && (
        <div role="note" className="rounded-card border border-warning/40 bg-warning-bg p-4 text-sm text-ink">
          <p className="font-bold">Tus cuotas siguen pendientes</p>
          <p className="mt-0.5 text-ink-soft">
            {key === 'DATE_MISMATCH'
              ? 'Si hiciste la transferencia otro día, avisale a Secretaría para que la carguen.'
              : 'Podés corregir los datos y volver a enviar el comprobante.'}
          </p>
        </div>
      )}

      {rejected ? (
        <div className="flex flex-col gap-2 sm:flex-row-reverse">
          <Button className="min-h-11" variant="primary" onClick={onResend}>
            Corregir y reenviar
          </Button>
          <Button className="min-h-11" variant="outline" onClick={goToOrigin}>
            {originLabel}
          </Button>
        </div>
      ) : (
        <Button className="min-h-11" variant="primary" onClick={goToOrigin}>
          {originLabel}
        </Button>
      )}
    </div>
  );
}

export function AlumnoPagarTransferencia() {
  const { invoiceId } = useParams();
  const { goTo } = usePaymentReturn();
  const { state } = useLocation();
  const [params, setParams] = useSearchParams();
  const { data: config, isLoading, isError: configFailed, error: configError, refetch: refetchConfig } = usePaymentConfig();
  const breakdownQuery = usePriceBreakdown(invoiceId);
  const { data: upfrontTerms } = useCourseUpfrontTerms(invoiceId);
  const breakdown = breakdownQuery.data;
  const { data: receipts } = useMisComprobantes();
  const latestReceipt = latestReceiptCovering(receipts, Number(invoiceId));
  const hasReceiptToFollow = ['PENDING_REVIEW', 'REJECTED'].includes(latestReceipt?.status);
  const requestedStep = ['datos', 'comprobante', 'estado'].includes(params.get('paso')) ? params.get('paso') : null;
  const pasoActual = requestedStep ?? (hasReceiptToFollow ? 'estado' : 'datos');
  const stepperRef = useRef(null);
  const previousStep = useRef(pasoActual);

  useEffect(() => {
    if (previousStep.current === pasoActual) return;
    previousStep.current = pasoActual;
    stepperRef.current?.scrollIntoView?.({ block: 'start', behavior: smoothScrollBehavior() });
  }, [pasoActual]);

  function irAPaso(paso) {
    if (paso === 'medio') {
      goTo(methodSelectionPath(invoiceId));
      return;
    }
    setParams({ paso }, { state });
  }

  if (isAcceptancePending(upfrontTerms)) {
    return <Navigate to={methodSelectionPath(invoiceId)} state={state} replace />;
  }

  const trackingStatus = pasoActual === 'estado' && latestReceipt ? trackingKey(latestReceipt) : null;

  return (
    <>
      {breakdown && trackingStatus !== 'APPROVED' && (
        <InvoiceSummary breakdown={breakdown} {...summaryLabels(trackingStatus)} />
      )}

      <div ref={stepperRef} className="scroll-mt-4">
        <Stepper
          pasos={TRANSFER_STEPS}
          pasoActual={pasoActual}
          pasosVisitados={visitedUpTo(TRANSFER_STEPS, pasoActual)}
          onStepClick={pasoActual === 'estado' ? undefined : irAPaso}
          completed={trackingStatus === 'APPROVED'}
        />
      </div>

      {isLoading && <Skeleton className="h-48" />}

      {configFailed && pasoActual === 'datos' && (
        <LoadErrorState bare error={configError} resource="los datos bancarios" onRetry={refetchConfig} />
      )}

      {!isLoading && !configFailed && pasoActual === 'datos' && (
        <PasoDatos
          config={config}
          amount={breakdown?.remainingBalance}
          onNext={() => irAPaso('comprobante')}
          onChangeMethod={() => irAPaso('medio')}
        />
      )}
      {pasoActual === 'comprobante' && (
        <PasoComprobante
          invoiceId={invoiceId}
          breakdown={breakdown}
          breakdownQuery={breakdownQuery}
          onSuccess={() => irAPaso('estado')}
          onViewReceipt={() => irAPaso('estado')}
        />
      )}
      {pasoActual === 'estado' && <PasoEstado invoiceId={invoiceId} onResend={() => irAPaso('comprobante')} />}
    </>
  );
}
