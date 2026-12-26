import { useApplicableCampaignNotice } from '@/features/crm/hooks/useApplicableCampaign';
import { CampaignNoticeBody } from '@/features/crm/components/CampaignNoticeBody';

export function ProspectCampaignBanner({ programId, cohortId }) {
  const hasCohort = Boolean(cohortId);
  const notice = useApplicableCampaignNotice({ programId, cohortId: cohortId ?? undefined, enabled: programId != null });

  if (programId == null || !notice.visible) return null;

  return (
    <CampaignNoticeBody
      notice={notice}
      appliesText={`${hasCohort ? 'Aplica a esta carrera y cohorte' : 'Aplica a esta carrera'}; verla no la cuenta como alcanzada`}
      emptyText={hasCohort ? 'No hay campañas activas para esta carrera y cohorte.' : 'No hay campañas activas para esta carrera.'}
    />
  );
}
