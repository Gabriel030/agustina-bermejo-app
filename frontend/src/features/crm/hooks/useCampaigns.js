import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { toQuery } from '@/features/crm/hooks/useProspectCrm';

const CAMPAIGN_KEY = ['crm', 'campaigns'];

export function useCampaigns(params) {
  return useQuery({
    queryKey: [...CAMPAIGN_KEY, 'list', params],
    queryFn: () => apiFetch(`/campaigns?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useCampaign(campaignId) {
  return useQuery({
    queryKey: [...CAMPAIGN_KEY, 'detail', campaignId],
    queryFn: () => apiFetch(`/campaigns/${campaignId}`),
    enabled: Boolean(campaignId),
  });
}

export function useDiscountCatalog() {
  return useQuery({
    queryKey: ['crm', 'discount-catalog'],
    queryFn: () => apiFetch('/discount-definitions'),
  });
}

export function useCreateCampaign() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch('/campaigns', { method: 'POST', body: JSON.stringify(body) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: CAMPAIGN_KEY }),
  });
}

export function useActivateCampaign() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (campaignId) => apiFetch(`/campaigns/${campaignId}/activate`, { method: 'POST' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: CAMPAIGN_KEY }),
  });
}

export function useCampaignStatusCounts() {
  const counts = useQueries({
    queries: [undefined, 'DRAFT', 'ACTIVE', 'ENDED'].map((status) => ({
      queryKey: [...CAMPAIGN_KEY, 'count', status ?? 'all'],
      queryFn: () => apiFetch(`/campaigns?${toQuery({ statuses: status ? [status] : [], page: 0, size: 1 })}`),
    })),
  });
  const [all, draft, active, ended] = counts.map((query) => query.data?.totalElements);
  return { all, DRAFT: draft, ACTIVE: active, ENDED: ended };
}
