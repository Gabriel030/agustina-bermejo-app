import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { ASSIGNABLE_ROLES } from '@/features/crm/lib/prospectCrm';

export const CRM_PAGE_SIZE = 20;
const CRM_KEY = ['crm'];

function toQuery(params) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') query.set(key, String(value));
  });
  return query.toString();
}

export function useCrmProspects({ search, stage, source, assignedPersonId, page = 0 }) {
  const params = { search, stage, source, assignedPersonId, page, size: CRM_PAGE_SIZE };
  return useQuery({
    queryKey: [...CRM_KEY, 'prospects', params],
    queryFn: () => apiFetch(`/prospects?${toQuery(params)}`),
    placeholderData: (previous) => previous,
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

export function useMyProspectTasks({ filter, page = 0 }) {
  return useQuery({
    queryKey: [...CRM_KEY, 'my-tasks', filter, page],
    queryFn: () => apiFetch(`/prospect-tasks/mine?${toQuery({ filter, page, size: CRM_PAGE_SIZE })}`),
    placeholderData: (previous) => previous,
  });
}

export function useAssignableStaff() {
  return useQuery({
    queryKey: [...CRM_KEY, 'assignable-staff'],
    queryFn: async () => {
      const staff = await apiFetch('/staff?status=ACTIVE');
      return staff.filter((person) => ASSIGNABLE_ROLES.includes(person.role));
    },
    staleTime: 5 * 60 * 1000,
    retry: false,
  });
}

function useInvalidatingMutation(mutationFn) {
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
