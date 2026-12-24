import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { ModalMotivo } from '@/components/ModalMotivo';
import { ModalAprobacion } from '@/components/director/ModalAprobacion';
import { MIN_REJECTION_REASON_LENGTH } from '@/lib/aprobaciones';

export function TrayRowDecision({ itemName, summary, copy, confirming, onApprove, onReject }) {
  const [dialog, setDialog] = useState(null);

  async function confirmApprove() {
    const closed = await onApprove();
    if (closed) {
      setDialog(null);
    }
    return closed;
  }

  async function confirmReject(reason) {
    const closed = await onReject(reason);
    if (closed) {
      setDialog(null);
    }
    return closed;
  }

  return (
    <div className="flex justify-end gap-2" onClick={(event) => event.stopPropagation()}>
      <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" aria-label={`Rechazar ${itemName}`} onClick={() => setDialog('reject')}>
        Rechazar
      </Button>
      <Button variant="primary" size="sm" className="min-h-11 md:min-h-8" aria-label={`Aprobar ${itemName}`} onClick={() => setDialog('approve')}>
        Aprobar
      </Button>
      <ModalAprobacion
        open={dialog === 'approve'}
        onClose={() => setDialog(null)}
        confirmando={confirming}
        titulo={copy.approveTitle}
        resumen={summary}
        onConfirmar={confirmApprove}
      />
      <ModalMotivo
        open={dialog === 'reject'}
        onClose={() => setDialog(null)}
        onConfirmar={confirmReject}
        confirmando={confirming}
        requerido
        minLength={MIN_REJECTION_REASON_LENGTH}
        showCounter
        titulo={copy.rejectTitle}
        descripcion={copy.rejectDescription}
        placeholder={copy.rejectPlaceholder}
      />
    </div>
  );
}
