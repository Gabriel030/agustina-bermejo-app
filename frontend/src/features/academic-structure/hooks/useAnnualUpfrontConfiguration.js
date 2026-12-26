import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import {
  annualBaselineOf,
  deadlineChanged,
  percentChanged,
  replacementPayloadOf,
  settingsChangePayloadOf,
  termsPayloadOf,
} from '@/features/academic-structure/lib/annualUpfrontConfiguration';

const CONFIGURATION_KEY = 'annual-upfront-configuration';
const ANNUAL_UPFRONT_BILLING_PATH = '/billing-configuration/ANNUAL_UPFRONT';

function settingsPathOf(programId, termId) {
  return `${ANNUAL_UPFRONT_BILLING_PATH}/programs/${programId}/terms/${termId}`;
}

export function useAnnualUpfrontConfiguration({ programId, termId, lectiveYear }) {
  const hasScope = programId != null && termId != null && lectiveYear != null;
  const definitions = useQuery({
    queryKey: [CONFIGURATION_KEY, 'definitions', lectiveYear],
    queryFn: () => apiFetch(`/discount-definitions?type=ANNUAL_UPFRONT&status=ACTIVE&lectiveYear=${lectiveYear}`),
    enabled: hasScope,
  });
  const versions = useQuery({
    queryKey: [CONFIGURATION_KEY, 'versions', programId, termId],
    queryFn: () => apiFetch(`${settingsPathOf(programId, termId)}/versions`),
    enabled: hasScope,
  });
  const listPrice = useQuery({
    queryKey: [CONFIGURATION_KEY, 'list-price', programId, termId],
    queryFn: () => apiFetch(`${settingsPathOf(programId, termId)}/list-price`),
    enabled: hasScope,
  });
  const terms = useQuery({
    queryKey: [CONFIGURATION_KEY, 'current-terms'],
    queryFn: () => apiFetch(`${ANNUAL_UPFRONT_BILLING_PATH}/current-terms`),
  });
  const queries = [definitions, versions, listPrice, terms];

  return {
    isLoading: queries.some((query) => query.isLoading),
    isError: queries.some((query) => query.isError),
    error: queries.find((query) => query.error)?.error ?? null,
    refetch: () => Promise.all(queries.map((query) => query.refetch())),
    baseline: annualBaselineOf({ definitions: definitions.data, versions: versions.data, programId }),
    listPrice: listPrice.data ?? null,
    terms: terms.data ?? null,
  };
}

async function saveAnnualUpfrontChanges({ programId, termId, baseline, form, reason, today }) {
  if (deadlineChanged(baseline, form)) {
    await apiFetch(`${settingsPathOf(programId, termId)}/changes`, {
      method: 'POST',
      body: JSON.stringify(settingsChangePayloadOf({ baseline, form, reason, today })),
    });
  }
  if (!form.enabled) {
    await apiFetch(`/discount-definitions/${baseline.definition.id}/closure`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    });
    return;
  }
  if (percentChanged(baseline, form)) {
    await apiFetch(`/discount-definitions/${baseline.definition.id}/annual-upfront-replacement`, {
      method: 'POST',
      body: JSON.stringify({
        closeReason: reason,
        replacement: replacementPayloadOf({ baseline, form, today }),
        ...termsPayloadOf({ baseline, form }),
      }),
    });
  }
}

export function useSaveAnnualUpfrontChanges() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: saveAnnualUpfrontChanges,
    onSettled: () => queryClient.invalidateQueries({ queryKey: [CONFIGURATION_KEY] }),
  });
}
