import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function useFinancialDashboard({ enabled = true } = {}) {
  return useQuery({
    queryKey: ['financial-dashboard'],
    queryFn: () => apiFetch('/financial-dashboard'),
    enabled,
  });
}

export const DEBTORS_PAGE_SIZE = 10;

export function useDebtors({ sortBy = 'DEBT_AGE', page = 0, size = DEBTORS_PAGE_SIZE, search = '', enabled = true } = {}) {
  const query = new URLSearchParams({ sortBy, page, size });
  if (search) query.set('q', search);
  return useQuery({
    queryKey: ['financial-dashboard', 'debtors', { sortBy, page, size, search }],
    queryFn: () => apiFetch(`/financial-dashboard/debtors/page?${query}`),
    placeholderData: (previous) => previous,
    enabled,
  });
}

export function useFirstBillingMonth() {
  return useQuery({
    queryKey: ['billing-metrics', 'first-month'],
    queryFn: () => apiFetch('/billing/metrics/first-month'),
  });
}
