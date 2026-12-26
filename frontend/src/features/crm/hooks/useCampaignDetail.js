import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useProgramas } from '@/hooks/useCatalogo';
import { useProgramCohorts } from '@/features/academic-structure';
import { useActivateCampaign, useCampaign, useDiscountCatalog } from '@/features/crm/hooks/useCampaigns';
import { CAMPAIGN_ACTIVATION_SUCCESS, WHOLE_CAREER_LABEL } from '@/features/crm/lib/campaign';

const MANAGE_PERMISSION = 'crm.manage_campaign';

export function useCampaignDetail() {
  const { campaignId } = useParams();
  const { permissionCodes } = useMyPermissions();
  const campaign = useCampaign(campaignId);
  const definitions = useDiscountCatalog();
  const programs = useProgramas();
  const cohorts = useProgramCohorts(campaign.data?.programId);
  const activateCampaign = useActivateCampaign();
  const [activationOpen, setActivationOpen] = useState(false);

  const definition = (definitions.data ?? []).find((item) => item.id === campaign.data?.discountDefinitionId);
  const programName = (programs.data ?? []).find((program) => program.id === campaign.data?.programId)?.name;
  const cohortLabel =
    campaign.data?.programCohortId == null
      ? WHOLE_CAREER_LABEL
      : (cohorts.data ?? []).find((cohort) => cohort.id === campaign.data?.programCohortId)?.label;

  async function activate() {
    try {
      await activateCampaign.mutateAsync(campaign.data.id);
      toast.success(CAMPAIGN_ACTIVATION_SUCCESS);
      setActivationOpen(false);
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  return {
    campaign,
    forbidden: campaign.error?.status === 403,
    definition,
    programName,
    cohortLabel,
    canManage: permissionCodes?.has(MANAGE_PERMISSION) ?? false,
    activationOpen,
    openActivation: () => setActivationOpen(true),
    closeActivation: () => setActivationOpen(false),
    activating: activateCampaign.isPending,
    activate,
  };
}
