import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const ACCOUNT_STATEMENTS_PAGE_SIZE = 10;

export function useAccountStatements({ status, search, career, sortBy, sortDir, page = 0, size = ACCOUNT_STATEMENTS_PAGE_SIZE } = {}) {
  return useQuery({
    queryKey: ['account-statements', 'page', { status, search, career, sortBy, sortDir, page, size }],
    queryFn: () => {
      const params = new URLSearchParams();
      if (status) params.set('status', status);
      if (search) params.set('search', search);
      if (career) params.set('career', career);
      if (sortBy) params.set('sortBy', sortBy);
      if (sortDir) params.set('sortDir', sortDir);
      params.set('page', String(page));
      params.set('size', String(size));
      return apiFetch(`/billing/account-statements?${params.toString()}`);
    },
    placeholderData: (previous) => previous,
  });
}

export function useAccountStatementsSummary({ enabled = true } = {}) {
  return useQuery({
    enabled,
    queryKey: ['account-statements', 'summary'],
    queryFn: () => apiFetch('/billing/account-statements/summary'),
  });
}
