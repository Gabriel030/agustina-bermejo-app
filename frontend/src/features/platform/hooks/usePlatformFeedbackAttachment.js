import { useEffect, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { apiFetchBlob } from '@/api/client';

export function usePlatformFeedbackAttachment(feedbackId, position, enabled) {
  const query = useQuery({
    queryKey: ['platform-feedback-attachment', feedbackId, position],
    enabled,
    queryFn: async () => (await apiFetchBlob(`/platform/feedback/${feedbackId}/attachments/${position}`)).blob,
    staleTime: Infinity,
    gcTime: 0,
    retry: false,
  });
  const blob = query.data ?? null;
  const [created, setCreated] = useState({ blob: null, url: null });

  useEffect(() => {
    if (!blob) return undefined;
    let active = true;
    const url = URL.createObjectURL(blob);
    queueMicrotask(() => {
      if (active) setCreated({ blob, url });
    });
    return () => {
      active = false;
      URL.revokeObjectURL(url);
    };
  }, [blob]);

  return { url: blob && created.blob === blob ? created.url : null, isError: query.isError };
}
