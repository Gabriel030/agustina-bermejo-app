import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

function invalidatePlanData(queryClient, programId) {
  queryClient.invalidateQueries({ queryKey: ['curriculum-plans', programId] });
  queryClient.invalidateQueries({ queryKey: ['curriculum-plan-subjects'] });
  queryClient.invalidateQueries({ queryKey: ['program-subjects'] });
  queryClient.invalidateQueries({ queryKey: ['programs'] });
}

export function useCurriculumPlans(programId) {
  return useQuery({
    queryKey: ['curriculum-plans', programId],
    queryFn: () => apiFetch(`/programs/${programId}/curriculum-plans`),
    enabled: !!programId,
  });
}

function planSubjectsQuery(planId) {
  return {
    queryKey: ['curriculum-plan-subjects', planId],
    queryFn: () => apiFetch(`/curriculum-plans/${planId}/subjects`),
    enabled: !!planId,
  };
}

export function useCurriculumPlanSubjects(planId) {
  return useQuery(planSubjectsQuery(planId));
}

export function useAddCurriculumPlanSubject(planId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(`/curriculum-plans/${planId}/subjects`, { method: 'POST', body: JSON.stringify(body) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['curriculum-plan-subjects'] });
      queryClient.invalidateQueries({ queryKey: ['curriculum-plans'] });
    },
  });
}

export function useCreateCurriculumPlan(programId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => apiFetch(`/programs/${programId}/curriculum-plans`, { method: 'POST', body: JSON.stringify(body) }),
    onSuccess: () => invalidatePlanData(queryClient, programId),
  });
}

export function useActivateCurriculumPlan(programId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ planId, previousExpiresOn, previousGraduationDeadline }) => {
      const body = {};
      if (previousExpiresOn) body.previousExpiresOn = previousExpiresOn;
      if (previousGraduationDeadline) body.previousGraduationDeadline = previousGraduationDeadline;
      return apiFetch(`/curriculum-plans/${planId}/activate`, { method: 'POST', body: JSON.stringify(body) });
    },
    onSuccess: () => invalidatePlanData(queryClient, programId),
  });
}

export function useExpireCurriculumPlan(programId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ planId, expiresOn, graduationDeadline }) => {
      const body = { expiresOn };
      if (graduationDeadline) body.graduationDeadline = graduationDeadline;
      return apiFetch(`/curriculum-plans/${planId}/expire`, { method: 'POST', body: JSON.stringify(body) });
    },
    onSuccess: () => invalidatePlanData(queryClient, programId),
  });
}

export function useUpdateCurriculumPlan(programId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ planId, ...body }) => apiFetch(`/curriculum-plans/${planId}`, { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: () => invalidatePlanData(queryClient, programId),
  });
}
