import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { useProgramas } from '@/hooks/useCatalogo';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { useProgramCohorts } from '@/features/academic-structure';
import { useActivateCampaign, useCreateCampaign, useDiscountCatalog } from '@/features/crm/hooks/useCampaigns';
import { isCampaignDefinition } from '@/features/crm/lib/campaign';
import { campaignRequestOf, emptyCampaignDraft, validateCampaignDraft } from '@/features/crm/lib/campaignForm';

export function useCampaignCreation() {
  const navigate = useNavigate();
  const basePath = useReviewBasePath();
  const [draft, setDraft] = useState(emptyCampaignDraft);
  const [showErrors, setShowErrors] = useState(false);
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

  async function saveCampaign({ activateNow }) {
    setShowErrors(true);
    if (Object.keys(errors).length > 0) return;
    let campaign;
    try {
      campaign = await createCampaign.mutateAsync(campaignRequestOf(draft));
    } catch (error) {
      toast.error(describeError(error).message);
      return;
    }
    if (!activateNow) {
      toast.success('Borrador guardado.');
      goToDetail(campaign.id);
      return;
    }
    try {
      await activateCampaign.mutateAsync(campaign.id);
      toast.success('Campaña activada.');
    } catch (error) {
      toast.error(describeError(error).message);
    }
    goToDetail(campaign.id);
  }

  return {
    draft,
    errors: visibleErrors,
    programs: programs.data ?? [],
    cohorts: cohorts.data ?? [],
    campaignDefinitions,
    selectedDefinition,
    pending,
    updateDraft,
    changeProgram,
    changeScope,
    toggleChannel,
    saveDraft: () => saveCampaign({ activateNow: false }),
    saveAndActivate: () => saveCampaign({ activateNow: true }),
    cancel: () => navigate(`${basePath}/crm/campanias`),
  };
}
