import { useCallback } from 'react';
import { useCanDoAction } from '@/hooks/useCanDoAction';

export function useStudentRecordPath() {
  const allowed = useCanDoAction('openStudentRecord');
  return useCallback(
    (studentId, view) => (allowed && studentId ? `/alumnos/${studentId}${view ? `?view=${view}` : ''}` : null),
    [allowed],
  );
}
