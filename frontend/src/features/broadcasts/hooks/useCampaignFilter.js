import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import {
  CAMPAIGN_FILTER_EMPTY_REASON,
  CAMPAIGN_FILTER_ERROR_REASON,
  CAMPAIGN_FILTER_LOADING_REASON,
  campaignFilterOptions,
} from '../lib/broadcastWizard';

const READ_CAMPAIGN_PERMISSION = 'crm.read_campaign';
const FILTERABLE_CAMPAIGNS_PATH = '/campaigns?statuses=ACTIVE&statuses=DRAFT&size=100';

export function useCampaignFilter({ catalogHasCampaigns }) {
  const { permissionCodes } = useMyPermissions();
  const visible = catalogHasCampaigns && permissionCodes?.has(READ_CAMPAIGN_PERMISSION) === true;
  const query = useQuery({
    queryKey: ['broadcasts', 'campaign-filter'],
    queryFn: () => apiFetch(FILTERABLE_CAMPAIGNS_PATH),
    enabled: visible,
    select: (page) => campaignFilterOptions(page.items),
  });
  const options = query.data ?? [];

  return { visible, options, disabledReason: disabledReasonOf(query, options) };
}

function disabledReasonOf(query, options) {
  if (query.isError) return CAMPAIGN_FILTER_ERROR_REASON;
  if (query.isPending) return CAMPAIGN_FILTER_LOADING_REASON;
  return options.length === 0 ? CAMPAIGN_FILTER_EMPTY_REASON : null;
}
