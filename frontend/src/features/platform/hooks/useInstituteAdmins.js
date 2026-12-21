import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

const POLL_WHILE_PENDING_MS = 30_000;

export const instituteAdminsKey = (instituteId) => ['platform', 'institutes', instituteId, 'admins'];

export function useInstituteAdmins(instituteId) {
  return useQuery({
    queryKey: instituteAdminsKey(instituteId),
    queryFn: () => apiFetch(`/platform/institutes/${instituteId}/admins`),
    refetchInterval: (query) => (query.state.data?.commands.some((command) => command.status === 'PENDING') ? POLL_WHILE_PENDING_MS : false),
  });
}

function useAdminMutation(instituteId, path, toBody = (value) => value) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (value) => apiFetch(`/platform/institutes/${instituteId}/admins${path}`, { method: 'POST', body: JSON.stringify(toBody(value)) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: instituteAdminsKey(instituteId) }),
  });
}

export function useCreateInstituteAdmin(instituteId) {
  return useAdminMutation(instituteId, '');
}

export function useDeactivateInstituteAdmin(instituteId) {
  return useAdminMutation(instituteId, '/deactivation', (email) => ({ email }));
}

export function useResendInstituteAdminAccess(instituteId) {
  return useAdminMutation(instituteId, '/access-resend', (email) => ({ email }));
}
