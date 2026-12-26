import { useState } from 'react';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { useApplicableCampaignNotice } from '@/features/crm/hooks/useApplicableCampaign';
import { CampaignNoticeBody } from '@/features/crm/components/CampaignNoticeBody';

const COHORT_SELECT_ID = 'offer-campaign-cohort';

export function OfferCampaignBanner({ programId, cohorts, cohortsPending = false }) {
  const [chosenCohortId, setChosenCohortId] = useState(null);
  const cohortId = chosenCohortId ?? cohorts?.[0]?.id ?? null;
  const notice = useApplicableCampaignNotice({ programId, cohortId: cohortId ?? undefined, enabled: !cohortsPending });

  if (!notice.visible) return null;

  const hasCohort = cohortId !== null;

  return (
    <div className="flex flex-col gap-3">
      {cohorts?.length > 0 && (
        <div className="flex max-w-xs flex-col gap-1.5">
          <Label htmlFor={COHORT_SELECT_ID}>Cohorte</Label>
          <NativeSelect id={COHORT_SELECT_ID} value={cohortId ?? ''} onChange={(event) => setChosenCohortId(Number(event.target.value))}>
            {cohorts.map((cohort) => (
              <NativeSelectOption key={cohort.id} value={cohort.id}>
                {cohort.label}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
      )}
      <CampaignNoticeBody
        notice={notice}
        appliesText={hasCohort ? 'Aplica a esta cohorte' : 'Aplica a esta carrera'}
        emptyText={hasCohort ? 'No hay campañas activas para esta carrera y cohorte.' : 'No hay campañas activas para esta carrera.'}
      />
    </div>
  );
}
