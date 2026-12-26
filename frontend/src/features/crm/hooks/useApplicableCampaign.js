import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { toQuery } from '@/features/crm/hooks/useProspectCrm';

const READ_CAMPAIGN_PERMISSION = 'crm.read_campaign';

export function useApplicableCampaign({ programId, cohortId, enabled }) {
  return useQuery({
    queryKey: ['crm', 'campaigns', 'applicable', programId, cohortId ?? null],
    queryFn: () => apiFetch(`/campaigns/applicable?${toQuery({ programId, cohortId })}`),
    enabled: enabled && Boolean(programId),
    retry: false,
  });
}

export function useApplicableCampaignNotice({ programId, cohortId, enabled = true }) {
  const { permissionCodes } = useMyPermissions();
  const canReadCampaigns = permissionCodes?.has(READ_CAMPAIGN_PERMISSION) === true;
  const query = useApplicableCampaign({ programId, cohortId, enabled: enabled && canReadCampaigns });
  const forbidden = query.error?.status === 403;

  return {
    visible: canReadCampaigns && !forbidden,
    status: noticeStatusOf(query),
    campaign: query.data ?? null,
    retry: query.refetch,
  };
}

function noticeStatusOf(query) {
  if (query.isError) return 'error';
  if (query.isPending) return 'loading';
  return query.data ? 'ready' : 'empty';
}
