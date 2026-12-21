import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const CRM_PAGE_SIZE = 20;
const CRM_KEY = ['crm'];

export function toQuery(params) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (Array.isArray(value)) value.forEach((item) => query.append(key, String(item)));
    else if (value !== undefined && value !== null && value !== '') query.set(key, String(value));
  });
  return query.toString();
}

export function useCrmProspects(params) {
  return useQuery({
    queryKey: [...CRM_KEY, 'prospects', params],
    queryFn: () => apiFetch(`/prospects?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useCrmProspectFacets(params) {
  return useQuery({
    queryKey: [...CRM_KEY, 'prospect-facets', params],
    queryFn: () => apiFetch(`/prospects/facets?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useCrmSummary() {
  return useQuery({
    queryKey: [...CRM_KEY, 'summary'],
    queryFn: () => apiFetch('/prospects/summary'),
  });
}

export function useProspectFollowUp(prospectId) {
  return useQuery({
    queryKey: [...CRM_KEY, 'follow-up', prospectId],
    queryFn: () => apiFetch(`/prospects/${prospectId}/follow-up`),
    enabled: Boolean(prospectId),
  });
}

export function useProspectContacts(prospectId, page = 0) {
  return useQuery({
    queryKey: [...CRM_KEY, 'contacts', prospectId, page],
    queryFn: () => apiFetch(`/prospects/${prospectId}/contacts?${toQuery({ page, size: 5 })}`),
    enabled: Boolean(prospectId),
    placeholderData: (previous) => previous,
  });
}

export function useProspectTasks(prospectId, page = 0) {
  return useQuery({
    queryKey: [...CRM_KEY, 'tasks', prospectId, page],
    queryFn: () => apiFetch(`/prospects/${prospectId}/tasks?${toQuery({ page, size: 5 })}`),
    enabled: Boolean(prospectId),
    placeholderData: (previous) => previous,
  });
}

export function useMyProspectTasks(params) {
  return useQuery({
    queryKey: [...CRM_KEY, 'my-tasks', params],
    queryFn: () => apiFetch(`/prospect-tasks/mine?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useMyProspectTaskFacets(params) {
  return useQuery({
    queryKey: [...CRM_KEY, 'my-task-facets', params],
    queryFn: () => apiFetch(`/prospect-tasks/mine/facets?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useCrmContacts(params) {
  return useQuery({
    queryKey: [...CRM_KEY, 'contacts-grid', params],
    queryFn: () => apiFetch(`/prospect-contacts?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useCrmContactFacets(params) {
  return useQuery({
    queryKey: [...CRM_KEY, 'contact-facets', params],
    queryFn: () => apiFetch(`/prospect-contacts/facets?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useAssignableStaff() {
  return useQuery({
    queryKey: [...CRM_KEY, 'assignable-staff'],
    queryFn: () => apiFetch('/prospects/assignable-staff'),
    staleTime: 5 * 60 * 1000,
    retry: false,
  });
}

export function useInvalidatingMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: CRM_KEY }),
  });
}

export function useChangeFollowUp(prospectId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/prospects/${prospectId}/follow-up`, { method: 'PUT', body: JSON.stringify(body) }),
  );
}

export function useClaimProspect(prospectId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/prospects/${prospectId}/follow-up/claim`, { method: 'POST', body: JSON.stringify(body) }),
  );
}

export function useRegisterContact(prospectId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/prospects/${prospectId}/contacts`, { method: 'POST', body: JSON.stringify(body) }),
  );
}

export function useCreateProspectTask(prospectId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/prospects/${prospectId}/tasks`, { method: 'POST', body: JSON.stringify(body) }),
  );
}

export function useCompleteProspectTask() {
  return useInvalidatingMutation((taskId) =>
    apiFetch(`/prospect-tasks/${taskId}/completion`, { method: 'POST' }),
  );
}

export function useStartApplication(prospectId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/prospects/${prospectId}/applications`, { method: 'POST', body: JSON.stringify(body) }),
  );
}
