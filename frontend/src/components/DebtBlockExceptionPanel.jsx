import { useEffect, useRef, useState } from 'react';
import { describeError } from '@/api/describeError';
import { DebtBlockExceptionDialog } from '@/components/DebtBlockExceptionDialog';
import { DebtBlockExceptionNotice } from '@/components/DebtBlockExceptionNotice';
import { toast } from '@/components/ui/toast-store';
import { useDebtBlockExceptionRequest } from '@/hooks/useDebtBlockExceptionRequest';
import { useRequestDebtBlockException } from '@/hooks/useRequestDebtBlockException';

export function DebtBlockExceptionPanel({ context, termId, blockedByDebt, usage, hasRegistrationNotice = false, allowRequest = true }) {
  const [dialogOpen, setDialogOpen] = useState(false);
  const focusPendingRef = useRef(false);
  const sentRef = useRef(false);
  const noticeRef = useRef(null);
  const { data: request } = useDebtBlockExceptionRequest(context, termId);
  const requestException = useRequestDebtBlockException();

  useEffect(() => {
    if (focusPendingRef.current && request?.status === 'PENDING') {
      focusPendingRef.current = false;
      noticeRef.current?.focus();
    }
  }, [request?.status]);

  function openDialog() {
    sentRef.current = false;
    setDialogOpen(true);
  }

  function closeDialog() {
    setDialogOpen(false);
    requestException.reset();
  }

  function keepFocusAfterSend(event) {
    if (sentRef.current) event.preventDefault();
  }

  function sendRequest(reason) {
    requestException.mutate(
      { context, termId, reason },
      {
        onSuccess: () => {
          sentRef.current = true;
          focusPendingRef.current = true;
          setDialogOpen(false);
          toast.success('Pedimos la habilitación a Dirección.');
        },
      },
    );
  }

  return (
    <>
      <DebtBlockExceptionNotice
        noticeRef={noticeRef}
        status={request?.status ?? 'NONE'}
        blockedByDebt={blockedByDebt}
        expiresAt={request?.expiresAt}
        decisionReason={request?.decisionReason}
        usage={usage}
        hasRegistrationNotice={hasRegistrationNotice}
        onRequest={allowRequest ? openDialog : undefined}
      />
      {dialogOpen && (
        <DebtBlockExceptionDialog
          pending={requestException.isPending}
          errorMessage={requestException.isError ? describeError(requestException.error).message : null}
          onSubmit={sendRequest}
          onClose={closeDialog}
          onCloseAutoFocus={keepFocusAfterSend}
        />
      )}
    </>
  );
}
