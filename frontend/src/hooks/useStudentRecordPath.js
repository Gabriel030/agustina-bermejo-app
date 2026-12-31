import { useCallback } from 'react';
import { useCan } from '@/hooks/useCan';
import { useActiveRole } from '@/hooks/useActiveRole';

const ROLES_WITH_STUDENT_RECORD = ['preceptor', 'administrativo', 'director', 'subdirector'];

export function useStudentRecordPath() {
  const { roleBase: role } = useActiveRole();
  const allowed = useCan('identity.read_students') && ROLES_WITH_STUDENT_RECORD.includes(role);
  return useCallback(
    (studentId, view) => (allowed && studentId ? `/alumnos/${studentId}${view ? `?view=${view}` : ''}` : null),
    [allowed],
  );
}
