import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { FEEDBACK_PAGE_SIZE, feedbackFilterParams } from '@/features/platform/lib/feedbackInbox';

export const FEEDBACK_LIST_KEY = ['platform-feedback-list'];
export const FEEDBACK_NEW_COUNT_KEY = ['platform-feedback-new-count'];

const retryUnlessForbidden = (count, error) => error?.status !== 403 && count < 2;

export function usePlatformFeedback(filters, sort, page) {
  return useQuery({
    queryKey: [...FEEDBACK_LIST_KEY, filters, sort, page],
    queryFn: () => {
      const params = feedbackFilterParams(filters);
      params.set('page', String(page - 1));
      params.set('size', String(FEEDBACK_PAGE_SIZE));
      if (sort) params.set('sort', sort);
      return apiFetch(`/platform/feedback?${params}`);
    },
    placeholderData: keepPreviousData,
    retry: retryUnlessForbidden,
  });
}

export function useNewFeedbackCount() {
  return useQuery({
    queryKey: FEEDBACK_NEW_COUNT_KEY,
    queryFn: () => apiFetch('/platform/feedback?size=1'),
    select: (page) => page.counts?.NEW ?? 0,
    retry: retryUnlessForbidden,
  });
}
