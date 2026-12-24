import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { DebtBlockExceptionDialog } from '@/components/DebtBlockExceptionDialog';
import { DebtBlockExceptionNotice } from '@/components/DebtBlockExceptionNotice';
import { toast } from '@/components/ui/toast-store';
import { useDebtBlockExceptionRequest } from '@/hooks/useDebtBlockExceptionRequest';
import { useRequestDebtBlockException } from '@/hooks/useRequestDebtBlockException';

export function DebtBlockExceptionPanel({ context, termId, blockedByDebt, usage }) {
  const [dialogOpen, setDialogOpen] = useState(false);
  const { data: request } = useDebtBlockExceptionRequest(context, termId);
  const requestException = useRequestDebtBlockException();

  function openDialog() {
    setDialogOpen(true);
  }

  function closeDialog() {
    setDialogOpen(false);
    requestException.reset();
  }

  function sendRequest(reason) {
    requestException.mutate(
      { context, termId, reason },
      {
        onSuccess: () => {
          setDialogOpen(false);
          toast.success('Pedimos la habilitación a Dirección.');
        },
      },
    );
  }

  return (
    <>
      <DebtBlockExceptionNotice
        status={request?.status ?? 'NONE'}
        blockedByDebt={blockedByDebt}
        expiresAt={request?.expiresAt}
        decisionReason={request?.decisionReason}
        usage={usage}
        onRequest={openDialog}
      />
      {dialogOpen && (
        <DebtBlockExceptionDialog
          pending={requestException.isPending}
          errorMessage={requestException.isError ? describeError(requestException.error).message : null}
          onSubmit={sendRequest}
          onClose={closeDialog}
        />
      )}
    </>
  );
}
