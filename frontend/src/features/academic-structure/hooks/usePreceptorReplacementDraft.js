import { useState } from 'react';
import { EMPTY_REPLACEMENT_DRAFT, toggleKey } from '@/features/academic-structure/lib/preceptorReplacementForm';

export function usePreceptorReplacementDraft() {
  const [draft, setDraft] = useState(EMPTY_REPLACEMENT_DRAFT);
  const [touched, setTouched] = useState({});

  function changeField(field, value) {
    setDraft((previous) => ({
      ...previous,
      [field]: value,
      ...(field === 'holderPersonId' ? { assignmentKeys: [] } : {}),
    }));
    setTouched((previous) => ({ ...previous, [field]: true }));
  }

  function toggleAssignment(key) {
    setDraft((previous) => ({ ...previous, assignmentKeys: toggleKey(previous.assignmentKeys, key) }));
    setTouched((previous) => ({ ...previous, assignmentKeys: true }));
  }

  return { draft, touched, changeField, toggleAssignment };
}
