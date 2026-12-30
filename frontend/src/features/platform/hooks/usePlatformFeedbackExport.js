import { useState } from 'react';
import { apiFetchBlob } from '@/api/client';
import { feedbackFilterParams } from '@/features/platform/lib/feedbackInbox';

export function usePlatformFeedbackExport(filters) {
  const [state, setState] = useState({ pending: false, truncated: false, failure: null });

  const exportCsv = async () => {
    setState({ pending: true, truncated: false, failure: null });
    try {
      const { blob, filename, headers } = await apiFetchBlob(`/platform/feedback/export?${feedbackFilterParams(filters)}`);
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = filename;
      link.click();
      URL.revokeObjectURL(url);
      setState({ pending: false, truncated: headers.get('X-Export-Truncated') === 'true', failure: null });
    } catch (failure) {
      setState({ pending: false, truncated: false, failure });
    }
  };

  return { ...state, exportCsv };
}
