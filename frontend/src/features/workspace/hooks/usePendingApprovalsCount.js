import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { useMyModules } from '@/hooks/useMyModules';

const SHORTCUT_KEY = 'approvals-shortcut';

function useCountQuery(name, path, enabled = true) {
  return useQuery({ queryKey: [SHORTCUT_KEY, name], queryFn: () => apiFetch(path), enabled });
}

const lengthOf = (data) => (Array.isArray(data) ? data.length : (data?.totalElements ?? data?.items?.length ?? 0));

export function usePendingApprovalsCount() {
  const modules = useMyModules();
  const graduations = useCountQuery('graduations', '/graduation-requests?status=ADMIN_VERIFIED');
  const offers = useCountQuery('offers', '/academic-offering-cycles?status=PENDING_APPROVAL');
  const configs = useCountQuery('configs', '/section-evaluation-configs?status=PENDING_APPROVAL');
  const exceptions = useCountQuery('exceptions', '/director-approval-requests');
  const gradeInbox = useCountQuery('grades', '/grade-publication/inbox/summary');
  const authorizations = useCountQuery('authorizations', '/authorization-requests?status=PENDING&page=0&size=1', modules.billingEnabled === true);

  return (
    lengthOf(graduations.data) +
    lengthOf(offers.data) +
    lengthOf(configs.data) +
    lengthOf(exceptions.data) +
    (gradeInbox.data?.enabled === true ? (gradeInbox.data.pendingCount ?? 0) : 0) +
    (modules.billingEnabled === true ? lengthOf(authorizations.data) : 0)
  );
}
