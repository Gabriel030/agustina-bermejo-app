import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Notice } from '@/components/Notice';
import {
  useCancelPreceptorReplacement,
  useEndPreceptorReplacement,
} from '@/features/academic-structure/hooks/usePreceptorReplacements';
import {
  CLOSE_TOAST_OPTIONS,
  replacementDescription,
  replacementSuccessMessage,
} from '@/features/academic-structure/lib/preceptorReplacement';

const GONE_STATUSES = [404, 409];

const CONFIRM_LABELS = {
  end: 'Finalizar reemplazo',
  cancel: 'Cancelar reemplazo',
};

function confirmationTitle(coverage, action) {
  return action === 'end'
    ? `¿Finalizar el reemplazo de ${coverage.holderName}?`
    : `¿Cancelar el reemplazo de ${coverage.holderName}?`;
}

const FAILURE_TITLES = {
  end: 'No pudimos finalizar el reemplazo',
  cancel: 'No pudimos cancelar el reemplazo',
};

function alreadyClosedNotice(action) {
  if (action === 'end') {
    return <Notice tone="warning" role="alert" title="Este reemplazo ya fue finalizado">Actualizá la lista para ver el estado actual.</Notice>;
  }
  return <Notice tone="warning" role="alert" title="Este reemplazo ya no se puede cancelar">Actualizá la lista para ver el estado actual.</Notice>;
}

export function PreceptorReplacementActionDialog({ coverage, action, onClose }) {
  const [failure, setFailure] = useState(null);
  const endReplacement = useEndPreceptorReplacement();
  const cancelReplacement = useCancelPreceptorReplacement();
  const mutation = action === 'end' ? endReplacement : cancelReplacement;
  const alreadyClosed = failure && GONE_STATUSES.includes(failure.status);
  const confirmLabel = failure && !alreadyClosed ? 'Reintentar' : CONFIRM_LABELS[action];

  async function confirm() {
    setFailure(null);
    try {
      await mutation.mutateAsync(coverage.id);
      toast.success(replacementSuccessMessage(coverage, action), CLOSE_TOAST_OPTIONS);
      onClose();
    } catch (error) {
      setFailure(error);
    }
  }

  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={confirmationTitle(coverage, action)}
      description={replacementDescription(coverage, action)}
      confirmLabel={confirmLabel}
      confirmVariant="destructive"
      hideConfirm={Boolean(alreadyClosed)}
      cancelLabel={alreadyClosed ? 'Cerrar' : 'Volver'}
      pending={mutation.isPending}
      onConfirm={confirm}
    >
      {alreadyClosed && alreadyClosedNotice(action)}
      {failure && !alreadyClosed && (
        <Notice tone="danger" role="alert" title={FAILURE_TITLES[action]}>
          Revisá tu conexión y volvé a intentar.
        </Notice>
      )}
    </ConfirmActionDialog>
  );
}
