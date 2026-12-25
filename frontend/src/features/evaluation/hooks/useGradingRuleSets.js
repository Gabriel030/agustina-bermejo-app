import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const GRADING_RULE_SETS_KEY = ['grading-rule-sets'];

export function useGradingRuleSets() {
  return useQuery({ queryKey: GRADING_RULE_SETS_KEY, queryFn: () => apiFetch('/grading-rule-sets') });
}

export function useGradingRuleSet(ruleSetId, enabled = true) {
  return useQuery({
    queryKey: [...GRADING_RULE_SETS_KEY, ruleSetId],
    queryFn: () => apiFetch(`/grading-rule-sets/${ruleSetId}`),
    enabled,
  });
}

function useGradingRuleSetMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: (detail) => {
      queryClient.setQueryData([...GRADING_RULE_SETS_KEY, detail.id], detail);
      return queryClient.invalidateQueries({ queryKey: GRADING_RULE_SETS_KEY });
    },
  });
}

export function useCreateGradingRuleSet() {
  return useGradingRuleSetMutation((body) => apiFetch('/grading-rule-sets', { method: 'POST', body: JSON.stringify(body) }));
}

export function useCopyGradingRuleSet() {
  return useGradingRuleSetMutation((ruleSetId) => apiFetch(`/grading-rule-sets/${ruleSetId}/copy`, { method: 'POST' }));
}

export function useSaveGradingRuleSetDraft() {
  return useGradingRuleSetMutation(({ ruleSetId, body }) =>
    apiFetch(`/grading-rule-sets/${ruleSetId}/draft`, { method: 'PUT', body: JSON.stringify(body) }),
  );
}

export function usePublishGradingRuleSet() {
  return useGradingRuleSetMutation((ruleSetId) => apiFetch(`/grading-rule-sets/${ruleSetId}/publish`, { method: 'POST' }));
}

export function useRetireGradingRuleSet() {
  return useGradingRuleSetMutation((ruleSetId) => apiFetch(`/grading-rule-sets/${ruleSetId}/retire`, { method: 'POST' }));
}
