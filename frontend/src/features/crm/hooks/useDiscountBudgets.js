import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { toQuery } from '@/features/crm/hooks/useProspectCrm';

const BUDGET_KEY = ['crm', 'budgets'];

function listQuery(path, params) {
  return {
    queryFn: () => apiFetch(`${path}?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  };
}

export function useDiscountBudgets(params) {
  return useQuery({ queryKey: [...BUDGET_KEY, 'list', params], ...listQuery('/discount-budgets', params) });
}

export function useDiscountBudgetFacets(params) {
  return useQuery({ queryKey: [...BUDGET_KEY, 'facets', params], ...listQuery('/discount-budgets/facets', params) });
}

export function useDiscountBudget(budgetId) {
  return useQuery({
    queryKey: [...BUDGET_KEY, 'detail', budgetId],
    queryFn: () => apiFetch(`/discount-budgets/${budgetId}`),
    enabled: Boolean(budgetId),
  });
}

export function useBudgetEntries(budgetId, params) {
  return useQuery({
    queryKey: [...BUDGET_KEY, 'entries', budgetId, params],
    enabled: Boolean(budgetId),
    ...listQuery(`/discount-budgets/${budgetId}/entries`, params),
  });
}

export function useBudgetEntryFacets(budgetId, params) {
  return useQuery({
    queryKey: [...BUDGET_KEY, 'entry-facets', budgetId, params],
    enabled: Boolean(budgetId),
    ...listQuery(`/discount-budgets/${budgetId}/entries/facets`, params),
  });
}

function useInvalidatingMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: BUDGET_KEY }),
  });
}

export function useCreateDiscountBudget() {
  return useInvalidatingMutation((body) => apiFetch('/discount-budgets', { method: 'POST', body: JSON.stringify(body) }));
}

export function useChangeBudgetLimit(budgetId) {
  return useInvalidatingMutation((body) => apiFetch(`/discount-budgets/${budgetId}`, { method: 'PUT', body: JSON.stringify(body) }));
}

export function useReloadBudgets() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: BUDGET_KEY });
}
