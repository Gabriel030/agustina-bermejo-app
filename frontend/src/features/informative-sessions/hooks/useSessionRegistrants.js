import { useQuery } from '@tanstack/react-query';
import { apiFetch, apiFetchBlob } from '@/api/client';

export const sessionRegistrantsKey = (sessionId) => ['informative-sessions', sessionId, 'registrants'];

export function useSessionRegistrants(sessionId) {
  return useQuery({
    queryKey: sessionRegistrantsKey(sessionId),
    queryFn: () => apiFetch(`/informative-sessions/${sessionId}/registrants`),
  });
}

export async function downloadSessionRegistrantsCsv(sessionId) {
  const { blob, filename } = await apiFetchBlob(`/informative-sessions/${sessionId}/registrants.csv`);
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
  return filename;
}
