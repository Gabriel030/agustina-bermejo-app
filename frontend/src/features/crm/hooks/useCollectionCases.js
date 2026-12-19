import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { toQuery, useInvalidatingMutation } from '@/features/crm/hooks/useProspectCrm';

const COLLECTION_KEY = ['crm', 'collection'];
const CONTACTS_PAGE_SIZE = 5;

export function useCollectionCases(params) {
  return useQuery({
    queryKey: [...COLLECTION_KEY, 'cases', params],
    queryFn: () => apiFetch(`/collection-cases?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useCollectionFacets(params) {
  return useQuery({
    queryKey: [...COLLECTION_KEY, 'facets', params],
    queryFn: () => apiFetch(`/collection-cases/facets?${toQuery(params)}`),
    placeholderData: (previous) => previous,
  });
}

export function useCollectionCase(studentId) {
  return useQuery({
    queryKey: [...COLLECTION_KEY, 'case', studentId],
    queryFn: () => apiFetch(`/collection-cases/${studentId}`),
    enabled: Boolean(studentId),
    retry: false,
  });
}

export function useCollectionContacts(studentId, page = 0) {
  return useQuery({
    queryKey: [...COLLECTION_KEY, 'contacts', studentId, page],
    queryFn: () => apiFetch(`/collection-cases/${studentId}/contacts?${toQuery({ page, size: CONTACTS_PAGE_SIZE })}`),
    enabled: Boolean(studentId),
    placeholderData: (previous) => previous,
  });
}

export function useCollectionTasks(studentId, page = 0) {
  return useQuery({
    queryKey: [...COLLECTION_KEY, 'tasks', studentId, page],
    queryFn: () => apiFetch(`/collection-cases/${studentId}/tasks?${toQuery({ page, size: CONTACTS_PAGE_SIZE })}`),
    enabled: Boolean(studentId),
    placeholderData: (previous) => previous,
  });
}

export function useTakeCollectionCase(studentId) {
  return useInvalidatingMutation(() => apiFetch(`/collection-cases/${studentId}/take`, { method: 'POST' }));
}

export function useReassignCollectionCase(studentId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/collection-cases/${studentId}/assignee`, { method: 'PUT', body: JSON.stringify(body) }),
  );
}

export function useRegisterCollectionContact(studentId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/collection-cases/${studentId}/contacts`, { method: 'POST', body: JSON.stringify(body) }),
  );
}

export function useCreateCollectionTask(studentId) {
  return useInvalidatingMutation((body) =>
    apiFetch(`/collection-cases/${studentId}/tasks`, { method: 'POST', body: JSON.stringify(body) }),
  );
}
