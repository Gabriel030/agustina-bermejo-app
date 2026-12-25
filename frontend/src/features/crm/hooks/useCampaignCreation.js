import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { useProgramas } from '@/hooks/useCatalogo';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { useProgramCohorts } from '@/features/academic-structure';
import { useActivateCampaign, useCreateCampaign, useDiscountCatalog } from '@/features/crm/hooks/useCampaigns';
import { CAMPAIGN_ACTIVATION_SUCCESS, isCampaignDefinition, serverActivationMessage } from '@/features/crm/lib/campaign';
import { campaignRequestOf, emptyCampaignDraft, validateCampaignDraft } from '@/features/crm/lib/campaignForm';

export function useCampaignCreation() {
  const navigate = useNavigate();
  const basePath = useReviewBasePath();
  const [draft, setDraft] = useState(emptyCampaignDraft);
  const [showErrors, setShowErrors] = useState(false);
  const [createdCampaignId, setCreatedCampaignId] = useState(null);
  const [serverNotice, setServerNotice] = useState(null);
  const programs = useProgramas();
  const definitions = useDiscountCatalog();
  const cohorts = useProgramCohorts(draft.programId);
  const createCampaign = useCreateCampaign();
  const activateCampaign = useActivateCampaign();

  const campaignDefinitions = useMemo(() => (definitions.data ?? []).filter(isCampaignDefinition), [definitions.data]);
  const selectedDefinition = campaignDefinitions.find((definition) => String(definition.id) === draft.discountDefinitionId);
  const errors = validateCampaignDraft(draft, selectedDefinition);
  const visibleErrors = showErrors ? errors : {};
  const pending = createCampaign.isPending || activateCampaign.isPending;

  function updateDraft(changes) {
    setDraft((current) => ({ ...current, ...changes }));
  }

  function changeProgram(programId) {
    updateDraft({ programId, programCohortId: '' });
  }

  function changeScope(scope) {
    updateDraft({ scope, programCohortId: '' });
  }

  function toggleChannel(channel, checked) {
    updateDraft({ channels: checked ? [...draft.channels, channel] : draft.channels.filter((item) => item !== channel) });
  }

  function goToDetail(campaignId) {
    navigate(`${basePath}/crm/campanias/${campaignId}`);
  }

  async function ensureDraft() {
    if (createdCampaignId) return createdCampaignId;
    const campaign = await createCampaign.mutateAsync(campaignRequestOf(draft));
    setCreatedCampaignId(campaign.id);
    return campaign.id;
  }

  async function saveDraft() {
    setShowErrors(true);
    if (Object.keys(errors).length > 0) return;
    try {
      const campaignId = await ensureDraft();
      toast.success('Borrador guardado.');
      goToDetail(campaignId);
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  async function saveAndActivate() {
    setShowErrors(true);
    if (Object.keys(errors).length > 0) return;
    setServerNotice(null);
    let campaignId;
    try {
      campaignId = await ensureDraft();
    } catch (error) {
      toast.error(describeError(error).message);
      return;
    }
    try {
      await activateCampaign.mutateAsync(campaignId);
      toast.success(CAMPAIGN_ACTIVATION_SUCCESS);
      goToDetail(campaignId);
    } catch (error) {
      setServerNotice(serverActivationMessage(error, { definition: selectedDefinition }));
    }
  }

  return {
    draft,
    errors: visibleErrors,
    serverNotice,
    programs: programs.data ?? [],
    cohorts: cohorts.data ?? [],
    campaignDefinitions,
    selectedDefinition,
    pending,
    updateDraft,
    changeProgram,
    changeScope,
    toggleChannel,
    saveDraft,
    saveAndActivate,
    cancel: () => navigate(`${basePath}/crm/campanias`),
  };
}
