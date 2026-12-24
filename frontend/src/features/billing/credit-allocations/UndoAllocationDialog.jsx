import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { formatDate, formatMoney } from '@/lib/billing';
import { useUndoCreditAllocation } from '../hooks/useCreditAllocations';
import {
  ALLOCATION_ALREADY_UNDONE_CODE,
  ALLOCATION_NOT_FOUND_CODE,
  UNDO_MESSAGES,
  UNDO_REASON_MAX_LENGTH,
  validateUndoReason,
} from './creditAllocations';

function AllocationIdentity({ allocation }) {
  return (
    <dl className="flex flex-col gap-1.5 rounded-card bg-neutral-bg px-4 py-3 text-sm">
      <div className="flex items-baseline justify-between gap-4">
        <dt className="shrink-0 text-xs text-ink-faint">Imputación #{allocation.allocationId}</dt>
        <dd className="text-ink">{formatDate(allocation.allocatedOn)}</dd>
      </div>
      <div className="flex items-baseline justify-between gap-4">
        <dt className="shrink-0 text-xs text-ink-faint">Factura</dt>
        <dd className="min-w-0 text-right text-ink">
          {allocation.invoiceNumber} · {allocation.invoiceConcept}
        </dd>
      </div>
      <div className="flex items-baseline justify-between gap-4">
        <dt className="shrink-0 text-xs text-ink-faint">Importe imputado</dt>
        <dd className="font-semibold tabular-nums text-ink">{formatMoney(allocation.amount)}</dd>
      </div>
    </dl>
  );
}

function AllocationImpact({ allocation }) {
  const amount = formatMoney(allocation.amount);
  return (
    <div className="flex flex-col gap-1.5 rounded-card border border-border px-4 py-3 text-sm">
      <h4 className="text-xs font-semibold text-ink">Qué va a pasar</h4>
      <ul className="flex list-disc flex-col gap-1 pl-4 text-ink-soft">
        <li>
          La factura {allocation.invoiceNumber} vuelve a quedar pendiente por {amount}.
        </li>
        <li>Los {amount} vuelven al saldo a favor sin imputar.</li>
        <li>No se vuelve a imputar solo: después podés usar «Imputar saldo a favor».</li>
      </ul>
    </div>
  );
}

export function UndoAllocationDialog({ allocation, studentId, onClose, onRefresh }) {
  const undo = useUndoCreditAllocation(studentId);
  const [reason, setReason] = useState('');
  const [reasonError, setReasonError] = useState(null);
  const [failure, setFailure] = useState(null);

  function changeReason(value) {
    setReason(value);
    if (value.trim()) setReasonError(null);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    const error = validateUndoReason(reason);
    setReasonError(error);
    if (error) return;
    setFailure(null);
    try {
      await undo.mutateAsync({ allocationId: allocation.allocationId, reason: reason.trim() });
      toast.success(UNDO_MESSAGES.done, { description: UNDO_MESSAGES.doneHint });
      onClose();
    } catch (caught) {
      handleError(caught?.code);
    }
  }

  function handleError(code) {
    if (code === ALLOCATION_NOT_FOUND_CODE) {
      toast.error(UNDO_MESSAGES.notFound);
      onRefresh();
      onClose();
      return;
    }
    setFailure(code === ALLOCATION_ALREADY_UNDONE_CODE ? 'alreadyUndone' : 'failed');
  }

  function handleOpenChange(open) {
    if (!open && !undo.isPending) onClose();
  }

  return (
    <Dialog open onOpenChange={handleOpenChange}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Deshacer imputación</DialogTitle>
          <DialogDescription>Dejás sin efecto esta imputación del saldo a favor. Queda registrada con tu nombre y el motivo.</DialogDescription>
        </DialogHeader>
        <form onSubmit={handleSubmit} className="flex flex-col gap-4" noValidate>
          {failure && (
            <div role="alert" className="flex items-center justify-between gap-3 rounded-card bg-danger-bg px-4 py-3 text-sm text-danger">
              <span>{UNDO_MESSAGES[failure]}</span>
              {failure === 'alreadyUndone' && (
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() => {
                    onRefresh();
                    onClose();
                  }}
                >
                  Actualizar lista
                </Button>
              )}
            </div>
          )}
          <AllocationIdentity allocation={allocation} />
          <AllocationImpact allocation={allocation} />
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between">
              <Label htmlFor="undo-allocation-reason">
                Motivo <span className="font-normal text-ink-faint">(obligatorio)</span>
              </Label>
              <span className="text-xs text-ink-faint">
                {reason.length} / {UNDO_REASON_MAX_LENGTH}
              </span>
            </div>
            <Textarea
              id="undo-allocation-reason"
              rows={3}
              value={reason}
              maxLength={UNDO_REASON_MAX_LENGTH}
              placeholder="Ej.: se imputó a la cuota equivocada"
              disabled={undo.isPending}
              onChange={(event) => changeReason(event.target.value)}
              aria-invalid={!!reasonError}
              aria-describedby={reasonError ? 'undo-allocation-reason-error' : undefined}
            />
            {reasonError && (
              <p id="undo-allocation-reason-error" className="text-xs text-danger">
                {reasonError}
              </p>
            )}
          </div>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose} disabled={undo.isPending}>
              Cancelar
            </Button>
            <Button type="submit" variant="destructive" loading={undo.isPending}>
              {undo.isPending ? 'Deshaciendo…' : 'Deshacer imputación'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
