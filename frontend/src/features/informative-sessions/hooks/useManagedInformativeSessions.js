import { useMemo } from 'react';
import { useInformativeSessions } from '@/features/enrollment';
import { SESSIONS_FROM, partitionSessions } from '@/features/informative-sessions/lib/sessionSchedule';

export function useManagedInformativeSessions() {
  const scheduled = useInformativeSessions({ status: 'SCHEDULED', from: SESSIONS_FROM });
  const cancelled = useInformativeSessions({ status: 'CANCELLED', from: SESSIONS_FROM });
  const buckets = useMemo(
    () => partitionSessions(scheduled.data, cancelled.data),
    [scheduled.data, cancelled.data],
  );
  return {
    ...buckets,
    isLoading: scheduled.isLoading || cancelled.isLoading,
    isError: scheduled.isError || cancelled.isError,
    error: scheduled.error ?? cancelled.error,
    refetch: () => Promise.all([scheduled.refetch(), cancelled.refetch()]),
  };
}
