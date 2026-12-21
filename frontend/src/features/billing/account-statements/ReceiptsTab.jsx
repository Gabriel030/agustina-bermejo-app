import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle, XCircle, Receipt, ReceiptText } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { ModalMotivo } from '@/components/ModalMotivo';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { useAuth } from '@/context/AuthContext';
import { FEE_TYPE_LABELS, formatDate, formatPeriod } from '@/lib/billing';
import { formatMoney } from '@/lib/utils';
import { useComprobantesAdmin, useAprobarComprobante, useRechazarComprobante } from '@/hooks/useBilling';
import { openReceiptFile } from './openReceiptFile';

const APPROVE_RECEIPT_ERRORS = {
  INVOICE_NOT_PAYABLE:
    'La cuota de este comprobante ya está saldada (por ejemplo, se cobró en mostrador). Rechazalo indicando el motivo.',
  INVALID_PAYMENT_RECEIPT_STATE: 'Este comprobante ya fue revisado. Actualizá la bandeja.',
};

const REJECT_RECEIPT_ERRORS = {
  PAYMENT_RECEIPT_ALREADY_REVIEWED: 'Este comprobante ya fue revisado. Actualizá la bandeja.',
  INVALID_PAYMENT_RECEIPT_STATE: 'Este comprobante ya fue revisado. Actualizá la bandeja.',
  PAYMENT_RECEIPT_NOT_FOUND: 'No encontramos el comprobante. Actualizá la bandeja.',
};

function RejectReceiptDialog({ receipt, onClose }) {
  const { mutateAsync, isPending } = useRechazarComprobante();

  async function handleConfirm(rejectionReason) {
    try {
      await mutateAsync({ id: receipt.id, rejectionReason });
    } catch (error) {
      toast.error(REJECT_RECEIPT_ERRORS[error?.code] ?? 'No pudimos rechazar el comprobante.');
      return false;
    }
    toast.success('Comprobante rechazado.');
    onClose();
    return true;
  }

  return (
    <ModalMotivo
      open
      onClose={onClose}
      onConfirmar={handleConfirm}
      confirmando={isPending}
      requerido
      titulo="Rechazar comprobante"
      descripcion={`${receipt.studentName ?? `Comprobante #${receipt.id}`}, subido el ${formatDate(receipt.uploadedAt)}. Indicá por qué se rechaza: el alumno lo va a ver.`}
      placeholder="Indicá por qué se rechaza el comprobante…"
      confirmarVariant="destructive"
    />
  );
}

function ReceiptInstallments({ invoices }) {
  if (!invoices || invoices.length === 0) return null;
  return (
    <ul aria-label="Cuotas que cubre el comprobante" className="mt-1.5 flex flex-col gap-0.5 text-sm text-ink-soft">
      {invoices.map((invoice) => (
        <li key={invoice.invoiceId}>
          {FEE_TYPE_LABELS[invoice.feeType] ?? invoice.feeType} {formatPeriod(invoice.period)} · total {formatMoney(invoice.totalAmount)} · pendiente al enviar {formatMoney(invoice.outstandingAtSubmission)}
        </li>
      ))}
    </ul>
  );
}

function ReceiptOrigin({ uploadedBy, currentPersonId }) {
  if (!uploadedBy) return null;
  if (!uploadedBy.internal) return <StatusPill tone="neutral">Subido por el alumno</StatusPill>;
  const who = uploadedBy.personId === currentPersonId ? 'vos' : uploadedBy.name;
  return <StatusPill tone="accent">Carga interna · {who}</StatusPill>;
}

export function ReceiptsTab() {
  const { usuario } = useAuth();
  const { data: comprobantes, isLoading, isError, refetch } = useComprobantesAdmin();
  const { mutate: aprobar, isPending: aprobando } = useAprobarComprobante();
  const [pendingApproveId, setPendingApproveId] = useState(null);
  const [rechazarModal, setRechazarModal] = useState(null);
  const [approveCandidate, setApproveCandidate] = useState(null);

  if (isLoading) {
    return (
      <div className="flex flex-col gap-3">
        {[1, 2, 3].map((i) => <Skeleton key={i} className="h-20 w-full rounded-control" />)}
      </div>
    );
  }

  if (isError) {
    return <LoadErrorState resource="los comprobantes" onRetry={() => refetch()} />;
  }

  if (!comprobantes || comprobantes.length === 0) {
    return (
      <EmptyState
        title="Sin comprobantes pendientes"
        description="Cuando un alumno suba un comprobante, aparecerá acá para revisión."
      />
    );
  }

  return (
    <div className="flex flex-col gap-3">
      {comprobantes.map((receipt) => (
        <Card key={receipt.id} className="p-4">
          <div className="flex items-start gap-4">
            <div className="flex-1 min-w-0">
              <p className="font-semibold text-ink">{receipt.studentName ?? `Comprobante #${receipt.id}`}</p>
              {receipt.studentDni && (
                <p className="text-sm text-ink-faint">DNI {receipt.studentDni}</p>
              )}
              {receipt.studentId != null && (
                <Link
                  to={{ pathname: '.', search: `?alumno=${receipt.studentId}` }}
                  className="mt-0.5 inline-flex items-center gap-1 text-sm text-primary hover:underline"
                >
                  <ReceiptText size={13} />
                  Ver estado de cuenta
                </Link>
              )}
              {receipt.productName && <p className="text-sm text-ink-soft">{receipt.productName}</p>}
              <div className="mt-1.5">
                <ReceiptOrigin uploadedBy={receipt.uploadedBy} currentPersonId={usuario?.id} />
              </div>
              {receipt.uploadedBy?.internal && receipt.uploadedBy.personId === usuario?.id && (
                <p role="note" className="mt-2 text-xs text-ink-faint">
                  Lo cargaste vos. Podés aprobarlo; queda registrado quién lo cargó y quién lo aprobó.
                </p>
              )}
              <div className="mt-1 flex flex-wrap gap-x-4 gap-y-0.5 text-sm text-ink-faint">
                {receipt.invoiceFeeType && (
                  <span>{FEE_TYPE_LABELS[receipt.invoiceFeeType] ?? receipt.invoiceFeeType}</span>
                )}
                {receipt.invoicePeriod && <span>{formatPeriod(receipt.invoicePeriod)}</span>}
                <span>Subido {formatDate(receipt.uploadedAt)}</span>
              </div>
              {(receipt.declaredAmount || receipt.operationNumber || receipt.transferDate) && (
                <div className="mt-1 flex flex-wrap gap-x-4 gap-y-0.5 text-sm text-ink-soft">
                  {receipt.declaredAmount && <span>Monto declarado {formatMoney(receipt.declaredAmount)}</span>}
                  {receipt.operationNumber && <span>Operación {receipt.operationNumber}</span>}
                  {receipt.transferDate && <span>Transferido {formatDate(receipt.transferDate)}</span>}
                </div>
              )}
              <ReceiptInstallments invoices={receipt.invoices} />
              {receipt.filePath && (
                <Button
                  variant="link"
                  size="inline"
                  type="button"
                  onClick={() => openReceiptFile(receipt.id)}
                  className="mt-1.5 inline-flex items-center gap-1 text-sm text-primary"
                  >
                  <Receipt size={13} />
                  Ver comprobante
                </Button>
              )}
            </div>
            <div className="flex shrink-0 gap-2">
              <Button
                variant="outline"
                className="border-success text-success hover:bg-success-bg"
                onClick={() => setApproveCandidate(receipt)}
                disabled={aprobando && pendingApproveId === receipt.id}
              >
                <CheckCircle size={14} className="mr-1" />
                Aprobar
              </Button>
              <Button
                variant="outline"
                className="border-danger text-danger hover:bg-danger-bg"
                onClick={() => setRechazarModal(receipt)}
              >
                <XCircle size={14} className="mr-1" />
                Rechazar
              </Button>
            </div>
          </div>
        </Card>
      ))}

      {rechazarModal && (
        <RejectReceiptDialog receipt={rechazarModal} onClose={() => setRechazarModal(null)} />
      )}

      <ConfirmActionDialog
        open={approveCandidate !== null}
        onOpenChange={(open) => !open && setApproveCandidate(null)}
        title="¿Aprobar el comprobante?"
        description={
          approveCandidate
            ? `${approveCandidate.studentName ?? `Comprobante #${approveCandidate.id}`}${
                approveCandidate.declaredAmount ? ` · ${formatMoney(approveCandidate.declaredAmount)}` : ''
              }${approveCandidate.operationNumber ? ` · operación ${approveCandidate.operationNumber}` : ''}. El pago queda acreditado.`
            : ''
        }
        confirmLabel="Aprobar comprobante"
        confirmVariant="default"
        pending={aprobando}
        onConfirm={() => {
          const receipt = approveCandidate;
          setPendingApproveId(receipt.id);
          aprobar(receipt.id, {
            onSuccess: () => {
              setPendingApproveId(null);
              setApproveCandidate(null);
              toast.success('Comprobante aprobado. El pago quedó acreditado.');
            },
            onError: (error) => {
              setPendingApproveId(null);
              setApproveCandidate(null);
              toast.error(APPROVE_RECEIPT_ERRORS[error?.code] ?? error?.message ?? 'No pudimos aprobar el comprobante.');
            },
          });
        }}
      />
    </div>
  );
}

