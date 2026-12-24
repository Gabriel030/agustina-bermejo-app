import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { sectionConfigKind, sectionConfigSectionId } from '../lib/sectionConfigKey';

export function useEvaluationSchemes() {
  return useQuery({ queryKey: ['evaluation-schemes'], queryFn: () => apiFetch('/evaluation-schemes') });
}

export function useCrearEsquema() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) => apiFetch('/evaluation-schemes', { method: 'POST', body: JSON.stringify(payload) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['evaluation-schemes'] }),
  });
}

export function useEditarEsquema() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }) => apiFetch(`/evaluation-schemes/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['evaluation-schemes'] }),
  });
}

export function useConfigsPendientes() {
  return useQuery({
    queryKey: ['section-evaluation-configs', 'PENDING_APPROVAL'],
    queryFn: () => apiFetch('/section-evaluation-configs?status=PENDING_APPROVAL'),
  });
}

export function useHistorialAprobaciones() {
  const aprobadas = useQuery({
    queryKey: ['section-evaluation-configs', 'APPROVED'],
    queryFn: () => apiFetch('/section-evaluation-configs?status=APPROVED'),
  });
  const rechazadas = useQuery({
    queryKey: ['section-evaluation-configs', 'REJECTED'],
    queryFn: () => apiFetch('/section-evaluation-configs?status=REJECTED'),
  });
  const cargando = aprobadas.isLoading || rechazadas.isLoading;
  const historial = [...(aprobadas.data ?? []), ...(rechazadas.data ?? [])].sort(
    (a, b) => new Date(b.reviewedAt ?? 0) - new Date(a.reviewedAt ?? 0),
  );
  return { data: historial, isLoading: cargando, isError: aprobadas.isError || rechazadas.isError };
}

export function useConfiguracionComisionStaff(sectionId) {
  return useQuery({
    queryKey: ['section-evaluation-configs', sectionId],
    queryFn: () => apiFetch(`/section-evaluation-configs/${sectionId}`),
    enabled: !!sectionId,
  });
}

function evaluationConfigDecisionPath(config, decision) {
  const base = sectionConfigKind(config) === 'COURSE' ? '/course-section-evaluation-configs' : '/section-evaluation-configs';
  return `${base}/${sectionConfigSectionId(config)}/${decision}`;
}

export function useApproveEvaluationConfig() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ config }) => apiFetch(evaluationConfigDecisionPath(config, 'approve'), { method: 'POST' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['section-evaluation-configs'] });
    },
  });
}

export function useRejectEvaluationConfig() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ config, reason }) =>
      apiFetch(evaluationConfigDecisionPath(config, 'reject'), { method: 'POST', body: JSON.stringify({ reason }) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['section-evaluation-configs'] });
    },
  });
}


export function useConfiguracionComision(sectionId) {
  return useQuery({
    queryKey: ['me', 'section-evaluation-configs', sectionId],
    queryFn: () => apiFetch(`/me/section-evaluation-configs/${sectionId}`),
    enabled: !!sectionId,
  });
}

export function useGuardarBorradorComision(sectionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload) =>
      apiFetch(`/me/section-evaluation-configs/${sectionId}`, { method: 'PUT', body: JSON.stringify(payload) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['me', 'section-evaluation-configs', sectionId] });
      queryClient.invalidateQueries({ queryKey: ['me', 'section-evaluation-configs'] });
    },
  });
}

export function useEnviarComisionAAprobacion(sectionId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => apiFetch(`/me/section-evaluation-configs/${sectionId}/submit`, { method: 'POST' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['me', 'section-evaluation-configs', sectionId] });
      queryClient.invalidateQueries({ queryKey: ['me', 'section-evaluation-configs'] });
    },
  });
}

export function useHolidays() {
  return useQuery({ queryKey: ['holidays'], queryFn: () => apiFetch('/holidays'), staleTime: 1000 * 60 * 60 });
}

export function useMisComisiones() {
  return useQuery({ queryKey: ['me', 'section-evaluation-configs'], queryFn: () => apiFetch('/me/section-evaluation-configs') });
}

export function useTeachingSectionProgress() {
  return useQuery({
    queryKey: ['me', 'teaching-sections', 'progress'],
    queryFn: () => apiFetch('/me/teaching-sections/progress'),
    retry: false,
  });
}
