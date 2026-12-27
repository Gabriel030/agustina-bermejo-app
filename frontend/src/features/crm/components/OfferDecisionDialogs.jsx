import { useState } from 'react';
import { TriangleAlert } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { NetworkError } from '@/api/client';
import { describeError } from '@/api/describeError';
import { BudgetChangesTable } from '@/features/crm/components/BudgetChangesTable';
import { CrmNotice } from '@/features/crm/components/CrmNotice';
import {
  useApproveDiscountOffer,
  useApproveDiscountOfferException,
  useRejectDiscountOffer,
  useReloadOffers,
} from '@/features/crm/hooks/useDiscountOffers';
import { offerStudentName, offerTerms } from '@/features/crm/lib/offer';
import { formatMoney } from '@/lib/utils';

const CHANGED_CODES = ['DISCOUNT_OFFER_STALE', 'DISCOUNT_OFFER_NOT_REQUESTED'];

function DecisionError({ error, onReload }) {
  if (!error) return null;
  if (error.network) {
    return (
      <CrmNotice icon={TriangleAlert} tone="warning">
        <span><b>No pudimos conectarnos.</b> No se guardó nada. Revisá tu conexión y volvé a intentar.</span>
      </CrmNotice>
    );
  }
  if (error.changed) {
    return (
      <CrmNotice icon={TriangleAlert} tone="warning">
        <span><b>La oferta cambió.</b> Otra persona ya la resolvió. Actualizá la lista para ver su estado.</span>
        <Button type="button" variant="outline" size="sm" className="w-fit" onClick={onReload}>Actualizar lista</Button>
      </CrmNotice>
    );
  }
  return (
    <CrmNotice icon={TriangleAlert} tone="warning">
      <span>{error.message}</span>
    </CrmNotice>
  );
}

function toDecisionError(failure) {
  const described = describeError(failure);
  return {
    network: failure instanceof NetworkError,
    changed: CHANGED_CODES.includes(failure?.code),
    message: described.message,
  };
}

function useDecision({ offer, mutation, success, onDone }) {
  const [error, setError] = useState(null);
  const [reason, setReason] = useState('');
  const [reasonMissing, setReasonMissing] = useState(false);
  const reload = useReloadOffers();

  async function submit({ reasonRequired }) {
    const trimmed = reason.trim();
    if (reasonRequired && !trimmed) {
      setReasonMissing(true);
      return;
    }
    setError(null);
    try {
      await mutation.mutateAsync({ version: offer.version, reason: trimmed || null });
      toast.success(success);
      onDone();
    } catch (failure) {
      setError(toDecisionError(failure));
    }
  }

  function changeReason(value) {
    setReason(value);
    setReasonMissing(false);
  }

  return { error, reason, reasonMissing, changeReason, submit, reload };
}

function confirmLabel({ pending, error, idle, busy }) {
  if (pending) return busy;
  return error?.network ? 'Reintentar' : idle;
}


function ReasonField({ id, label, placeholder, missingMessage, value, missing, onChange }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      <Textarea id={id} rows={3} maxLength={500} value={value} placeholder={placeholder} aria-invalid={missing || undefined} onChange={(event) => onChange(event.target.value)} />
      {missing && <FieldError>{missingMessage}</FieldError>}
    </div>
  );
}

export function ApproveOfferDialog({ offer, onClose }) {
  const mutation = useApproveDiscountOffer(offer.id);
  const decision = useDecision({ offer, mutation, success: 'Oferta aprobada', onDone: onClose });
  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && onClose()}
      title="Aprobar oferta"
      description={`${offerStudentName(offer)} · ${offerTerms(offer)}. Se reserva el costo hasta que se inscriba.`}
      confirmLabel={confirmLabel({ pending: mutation.isPending, error: decision.error, idle: 'Aprobar', busy: 'Aprobando…' })}
      confirmVariant="default"
      pending={mutation.isPending}
      onConfirm={() => decision.submit({ reasonRequired: false })}
    >
      <DecisionError error={decision.error} onReload={() => { decision.reload(); onClose(); }} />
      <BudgetChangesTable offer={offer} />
    </ConfirmActionDialog>
  );
}

export function ApproveExceptionDialog({ offer, onClose }) {
  const mutation = useApproveDiscountOfferException(offer.id);
  const decision = useDecision({ offer, mutation, success: 'Oferta aprobada como excepción', onDone: onClose });
  const gap = Number(offer.estimatedCost.amount) - Number(offer.categoryBalance?.amount ?? 0);
  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && onClose()}
      title="Aprobar como excepción sobre el tope"
      description={`${offerStudentName(offer)} · ${offerTerms(offer)}`}
      confirmLabel={confirmLabel({ pending: mutation.isPending, error: decision.error, idle: 'Aprobar como excepción', busy: 'Aprobando…' })}
      confirmVariant="default"
      pending={mutation.isPending}
      onConfirm={() => decision.submit({ reasonRequired: true })}
    >
      <DecisionError error={decision.error} onReload={() => { decision.reload(); onClose(); }} />
      <CrmNotice icon={TriangleAlert} tone="warning">
        <span><b>Fuera del tope por {formatMoney({ amount: gap.toFixed(2), currency: offer.estimatedCost.currency })}.</b> Queda registrada como gasto fuera de presupuesto.</span>
      </CrmNotice>
      <BudgetChangesTable offer={offer} exception />
      <ReasonField
        id="offer-exception-reason"
        label="Motivo"
        placeholder="Por qué se justifica pasarse del tope"
        missingMessage="Escribí el motivo para aprobar la excepción."
        value={decision.reason}
        missing={decision.reasonMissing}
        onChange={decision.changeReason}
      />
    </ConfirmActionDialog>
  );
}

export function RejectOfferDialog({ offer, onClose }) {
  const mutation = useRejectDiscountOffer(offer.id);
  const decision = useDecision({ offer, mutation, success: 'Oferta rechazada', onDone: onClose });
  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && onClose()}
      title="Rechazar oferta"
      description={`${offerStudentName(offer)} · ${offerTerms(offer)}`}
      confirmLabel={confirmLabel({ pending: mutation.isPending, error: decision.error, idle: 'Rechazar', busy: 'Rechazando…' })}
      pending={mutation.isPending}
      onConfirm={() => decision.submit({ reasonRequired: true })}
    >
      <DecisionError error={decision.error} onReload={() => { decision.reload(); onClose(); }} />
      <ReasonField
        id="offer-reject-reason"
        label="Motivo"
        placeholder="Quien la pidió va a ver este motivo"
        missingMessage="Escribí el motivo del rechazo."
        value={decision.reason}
        missing={decision.reasonMissing}
        onChange={decision.changeReason}
      />
    </ConfirmActionDialog>
  );
}
