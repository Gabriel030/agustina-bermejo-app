import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { toQuery } from '@/features/crm/hooks/useProspectCrm';
import { OFFER_CATEGORY } from '@/features/crm/lib/offer';

const OFFER_KEY = ['crm', 'offers'];

export function useDiscountOffers(params) {
  return useQuery({
    queryKey: [...OFFER_KEY, 'list', params],
    queryFn: () => apiFetch(`/discount-offers?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useDiscountOfferFacets(params) {
  return useQuery({
    queryKey: [...OFFER_KEY, 'facets', params],
    queryFn: () => apiFetch(`/discount-offers/facets?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useDiscountOffer(offerId) {
  return useQuery({
    queryKey: [...OFFER_KEY, 'detail', offerId],
    queryFn: () => apiFetch(`/discount-offers/${offerId}`),
    enabled: Boolean(offerId),
    retry: false,
  });
}

export function useDiscountOfferCatalog(enabled) {
  return useQuery({
    queryKey: [...OFFER_KEY, 'catalog'],
    queryFn: () => apiFetch(`/discount-offers/catalog?${toQuery({ category: OFFER_CATEGORY })}`),
    enabled,
    staleTime: 60_000,
  });
}

export function useDiscountOfferEstimate(selection) {
  const body = selection && {
    category: OFFER_CATEGORY,
    discountDefinitionId: selection.discountDefinitionId,
    programId: selection.programId ?? null,
    courseId: selection.courseId ?? null,
  };
  return useQuery({
    queryKey: [...OFFER_KEY, 'estimate', body],
    queryFn: () => apiFetch('/discount-offers/estimate', { method: 'POST', body: JSON.stringify(body) }),
    enabled: Boolean(selection),
    retry: false,
  });
}

function useInvalidatingMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['crm'] }),
  });
}

export function useRequestDiscountOffer() {
  return useInvalidatingMutation((body) => apiFetch('/discount-offers', { method: 'POST', body: JSON.stringify(body) }));
}

export function useApproveDiscountOffer(offerId) {
  return useInvalidatingMutation((body) => apiFetch(`/discount-offers/${offerId}/approve`, { method: 'POST', body: JSON.stringify(body) }));
}

export function useApproveDiscountOfferException(offerId) {
  return useInvalidatingMutation((body) => apiFetch(`/discount-offers/${offerId}/approve-exception`, { method: 'POST', body: JSON.stringify(body) }));
}

export function useRejectDiscountOffer(offerId) {
  return useInvalidatingMutation((body) => apiFetch(`/discount-offers/${offerId}/reject`, { method: 'POST', body: JSON.stringify(body) }));
}

export function useReloadOffers() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: ['crm'] });
}
