import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { toQuery } from '@/features/crm/hooks/useProspectCrm';

const READ_CAMPAIGN_PERMISSION = 'crm.read_campaign';

export function useCanReadCampaigns() {
  const { permissionCodes } = useMyPermissions();
  return permissionCodes?.has(READ_CAMPAIGN_PERMISSION) === true;
}

export function useApplicableCampaign({ programId, cohortId, enabled }) {
  return useQuery({
    queryKey: ['crm', 'campaigns', 'applicable', programId, cohortId ?? null],
    queryFn: () => apiFetch(`/campaigns/applicable?${toQuery({ programId, cohortId })}`),
    enabled: enabled && Boolean(programId),
    retry: false,
  });
}

export function useApplicableCampaignNotice({ programId, cohortId, enabled = true }) {
  const canReadCampaigns = useCanReadCampaigns();
  const query = useApplicableCampaign({ programId, cohortId, enabled: enabled && canReadCampaigns });
  const forbidden = query.error?.status === 403;

  return {
    visible: canReadCampaigns && !forbidden,
    status: noticeStatusOf(query),
    campaign: query.data ?? null,
    retry: query.refetch,
  };
}

export function useProgramCampaignBadges(items) {
  const canReadCampaigns = useCanReadCampaigns();
  const programIds = items.filter((item) => item.kind === 'program').map((item) => item.id);
  const hasPrograms = canReadCampaigns && programIds.length > 0;
  const query = useQuery({
    queryKey: ['crm', 'campaigns', 'applicable-by-programs', programIds],
    queryFn: () => apiFetch(`/campaigns/applicable/by-programs?${toQuery({ programIds })}`),
    enabled: hasPrograms,
    retry: false,
  });

  return {
    pending: hasPrograms && query.isPending,
    isError: hasPrograms && query.isError,
    retry: query.refetch,
    byKey: campaignsByKeyOf(query.data ?? []),
  };
}

function campaignsByKeyOf(rows) {
  return Object.fromEntries(rows.map((row) => [`program-${row.programId}`, row.campaign]));
}

function noticeStatusOf(query) {
  if (query.isError) return 'error';
  if (query.isPending) return 'loading';
  return query.data ? 'ready' : 'empty';
}
