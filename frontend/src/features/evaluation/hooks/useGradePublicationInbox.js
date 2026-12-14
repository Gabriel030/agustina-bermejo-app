import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const INBOX_KEY = 'grade-publication-inbox';
const SECTION_PATH = { PROGRAM: 'program-sections', COURSE: 'course-sections' };

function queryString(params) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value));
  });
  const text = search.toString();
  return text ? `?${text}` : '';
}

export function useGradePublicationInbox(filters) {
  return useQuery({
    queryKey: [INBOX_KEY, 'list', filters],
    queryFn: () => apiFetch(`/grade-publication/inbox${queryString(filters)}`),
  });
}

export function useGradePublicationSummary() {
  return useQuery({
    queryKey: [INBOX_KEY, 'summary'],
    queryFn: () => apiFetch('/grade-publication/inbox/summary'),
  });
}

function slotParams(slot) {
  return { sectionKind: slot.sectionKind, sectionId: slot.sectionId, gradeType: slot.gradeType, sequenceNumber: slot.sequenceNumber };
}

export function useGradePublicationDetail(slot) {
  return useQuery({
    queryKey: [INBOX_KEY, 'detail', slot ? slotParams(slot) : null],
    queryFn: () => apiFetch(`/grade-publication/inbox/detail${queryString(slotParams(slot))}`),
    enabled: Boolean(slot),
  });
}

export function useGradePublicationHistory(slot) {
  return useQuery({
    queryKey: [INBOX_KEY, 'history', slot ? slotParams(slot) : null],
    queryFn: () => apiFetch(`/grade-publication/inbox/history${queryString(slotParams(slot))}`),
    enabled: Boolean(slot),
  });
}

export function useAuthorizeGradeItems() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (slots) => apiFetch('/grade-publication/inbox/authorize', { method: 'POST', body: JSON.stringify({ items: slots.map(slotParams) }) }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: [INBOX_KEY] }),
  });
}

export function useReturnGradeItem() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ slot, reason }) =>
      apiFetch(`/${SECTION_PATH[slot.sectionKind]}/${slot.sectionId}/grade-items/return`, {
        method: 'POST',
        body: JSON.stringify({ gradeType: slot.gradeType, sequenceNumber: slot.sequenceNumber, reason }),
      }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: [INBOX_KEY] }),
  });
}
