import { useState } from 'react';
import { Megaphone, TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { formatearFecha } from '@/lib/comisiones';
import { useApplicableCampaignNotice } from '@/features/crm/hooks/useApplicableCampaign';

const COHORT_SELECT_ID = 'offer-campaign-cohort';

export function OfferCampaignBanner({ programId, cohorts, cohortsPending = false }) {
  const [chosenCohortId, setChosenCohortId] = useState(null);
  const cohortId = chosenCohortId ?? cohorts?.[0]?.id ?? null;
  const notice = useApplicableCampaignNotice({ programId, cohortId: cohortId ?? undefined, enabled: !cohortsPending });

  if (!notice.visible) return null;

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
      <CampaignNoticeBody notice={notice} hasCohort={cohortId !== null} />
    </div>
  );
}

function CampaignNoticeBody({ notice, hasCohort }) {
  if (notice.status === 'loading') {
    return (
      <div role="status" aria-label="Cargando campaña">
        <Skeleton className="h-16" />
      </div>
    );
  }
  if (notice.status === 'error') {
    return (
      <Notice tone="danger" role="alert" icon={TriangleAlert} title="No pudimos consultar las campañas">
        <Button variant="outline" size="sm" onClick={notice.retry}>
          Reintentar
        </Button>
      </Notice>
    );
  }
  if (notice.status === 'empty') {
    return (
      <p className="text-size-13 text-ink-soft">
        {hasCohort ? 'No hay campañas activas para esta carrera y cohorte.' : 'No hay campañas activas para esta carrera.'}
      </p>
    );
  }
  return (
    <Notice tone="accent" role="status" icon={Megaphone} title={`Campaña de mayor beneficio: ${notice.campaign.name}`}>
      {`${hasCohort ? 'Aplica a esta cohorte' : 'Aplica a esta carrera'}. Vigente hasta el ${formatearFecha(notice.campaign.validTo)}.`}
    </Notice>
  );
}
