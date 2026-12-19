import { toast } from '@/components/ui/toast-store';
import { SessionCancelDialog } from '@/features/informative-sessions/components/SessionCancelDialog';
import { useCancelInformativeSession } from '@/features/informative-sessions/hooks/useSessionMutations';
import { CANCEL_FAILED_MESSAGE, describeMutationFailure } from '@/features/informative-sessions/lib/sessionErrors';

export function SessionCancelPrompt({ session, onClose }) {
  const cancel = useCancelInformativeSession(session.id);

  function confirm(reason) {
    cancel.mutate(reason, {
      onSuccess: () => {
        toast.success('Reunión cancelada');
        onClose();
      },
    });
  }

  return (
    <SessionCancelDialog
      session={session}
      hasUnsavedChanges={false}
      pending={cancel.isPending}
      errorMessage={cancel.isError ? describeMutationFailure(cancel.error, CANCEL_FAILED_MESSAGE) : null}
      onConfirm={confirm}
      onClose={onClose}
    />
  );
}
