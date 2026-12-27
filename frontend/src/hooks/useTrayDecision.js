import { toast } from '@/components/ui/toast-store';
import { decisionErrorMessage, isAlreadyDecided } from '@/lib/aprobaciones';

async function settleDecision(decide, successMessage) {
  try {
    await decide();
    toast.success(successMessage);
    return true;
  } catch (failure) {
    toast.error(decisionErrorMessage(failure));
    return isAlreadyDecided(failure);
  }
}

export function useTrayDecision({ approve, reject, approvedMessage, rejectedMessage }) {
  return {
    approve: (item) => settleDecision(() => approve(item), approvedMessage),
    reject: (item, reason) => settleDecision(() => reject(item, reason), rejectedMessage),
  };
}
