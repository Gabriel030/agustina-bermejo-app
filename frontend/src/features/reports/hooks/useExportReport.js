import { useMutation } from '@tanstack/react-query';
import { apiFetchBlob } from '@/api/client';
import { saveBlob } from '@/lib/saveBlob';

export function useExportReport({ reportPath, query }) {
  return useMutation({
    meta: { handlesOwnError: true },
    mutationFn: async (format) => {
      const exportQuery = new URLSearchParams(query);
      exportQuery.set('format', format);
      const { blob, filename } = await apiFetchBlob(`/reports/${reportPath}/export?${exportQuery}`);
      saveBlob(blob, filename);
      return filename;
    },
  });
}
