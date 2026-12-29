import { useCallback } from 'react';
import { useLocation } from 'react-router-dom';
import { useCan } from '@/hooks/useCan';

const ROLES_WITH_STUDENT_RECORD = ['preceptor', 'administrativo', 'director', 'subdirector'];

export function useStudentRecordPath() {
  const role = useLocation().pathname.split('/')[1];
  const allowed = useCan('identity.read_students') && ROLES_WITH_STUDENT_RECORD.includes(role);
  return useCallback(
    (studentId, view) => (allowed && studentId ? `/${role}/alumnos/${studentId}${view ? `?view=${view}` : ''}` : null),
    [allowed, role],
  );
}
