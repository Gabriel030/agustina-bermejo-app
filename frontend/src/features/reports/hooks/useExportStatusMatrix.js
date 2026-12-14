import { useMutation } from '@tanstack/react-query';
import { apiFetchBlob } from '@/api/client';
import { saveBlob } from '@/lib/saveBlob';
import { statusMatrixSearchParams } from '@/features/reports/lib/statusMatrix';

export function useExportStatusMatrix(filters, search) {
  return useMutation({
    meta: { handlesOwnError: true },
    mutationFn: async (format) => {
      const query = statusMatrixSearchParams(filters, search);
      query.set('format', format);
      const { blob, filename } = await apiFetchBlob(`/reports/status-matrix/export?${query}`);
      saveBlob(blob, filename);
      return filename;
    },
  });
}
