import { useMemo, useState } from 'react';
import { countDraftChanges, draftFromRecipient, validateBillingDraft } from './billingRecipient';

export function useBillingRecipientDraft(recipient) {
  const saved = useMemo(() => draftFromRecipient(recipient), [recipient]);
  const [edited, setEdited] = useState(null);
  const [showRequiredErrors, setShowRequiredErrors] = useState(false);
  const draft = edited ?? saved;
  const errors = useMemo(() => validateBillingDraft(draft), [draft]);
  const changeCount = countDraftChanges(saved, draft);
  const isValid = Object.keys(errors).length === 0;

  function change(patch) {
    setEdited({ ...draft, ...patch });
  }

  function discard() {
    setEdited(null);
    setShowRequiredErrors(false);
  }

  function revealErrors() {
    setShowRequiredErrors(true);
  }

  return { saved, draft, errors, changeCount, isValid, showRequiredErrors, change, discard, revealErrors };
}
