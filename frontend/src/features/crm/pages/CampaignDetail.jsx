import { Play } from 'lucide-react';
import { Card } from '@/components/Card';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { DescriptionList } from '@/components/DescriptionList';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { useCampaignDetail } from '@/features/crm/hooks/useCampaignDetail';
import {
  CAMPAIGN_KIND_LABEL,
  CAMPAIGN_STATUS_LABEL,
  CAMPAIGN_STATUS_TONE,
  appliesToText,
  campaignPeriodText,
  channelsText,
  daysUntil,
  definitionWindowText,
  discountValueText,
} from '@/features/crm/lib/campaign';

function DefinitionCard({ definition }) {
  return (
    <Card className="flex flex-col gap-4 p-5">
      <h2 className="text-size-16 font-semibold text-ink">Definición de Facturación</h2>
      {definition ? (
        <DescriptionList
          labelWidth="9rem"
          items={[
            { label: 'Definición', value: definition.name },
            { label: 'Tipo', value: CAMPAIGN_KIND_LABEL[definition.discountType] },
            { label: 'Descuento', value: <span className="font-heading font-bold tabular-nums">{discountValueText(definition.calculation)}</span> },
            { label: 'Se aplica sobre', value: appliesToText(definition) },
            { label: 'Ventana', value: definitionWindowText(definition) },
          ]}
        />
      ) : (
        <p className="text-size-14 text-ink-soft">La definición ya no está en el catálogo de Facturación.</p>
      )}
    </Card>
  );
}

function ScopeCard({ campaign, programName, cohortLabel }) {
  const endsIn = campaign.status === 'ACTIVE' ? `${daysUntil(campaign.validTo)} días` : null;
  return (
    <Card className="flex flex-col gap-4 p-5">
      <h2 className="text-size-16 font-semibold text-ink">Alcance y difusión</h2>
      <DescriptionList
        labelWidth="9rem"
        items={[
          { label: 'Carrera', value: programName ?? '—' },
          { label: 'Cohorte', value: cohortLabel ?? '—' },
          { label: 'Vigencia', value: <span className="tabular-nums">{campaignPeriodText(campaign)}</span> },
          { label: endsIn ? 'Finaliza en' : 'Estado', value: endsIn ?? CAMPAIGN_STATUS_LABEL[campaign.status] },
          { label: 'Canales', value: channelsText(campaign.channels) },
        ]}
      />
    </Card>
  );
}

export function CampaignDetail() {
  const detail = useCampaignDetail();
  const { campaign } = detail;

  if (campaign.isError && !campaign.data) {
    return (
      <PageContainer title="Campaña">
        <LoadErrorState bare error={campaign.error} onRetry={campaign.refetch} resource="la campaña" />
      </PageContainer>
    );
  }
  if (!campaign.data) return <PageContainer title="Campaña" />;

  const isDraft = campaign.data.status === 'DRAFT';
  const activateButton = isDraft && detail.canManage && (
    <Button type="button" variant="primary" onClick={detail.openActivation}>
      <Play aria-hidden="true" />
      Activar campaña
    </Button>
  );

  return (
    <PageContainer title={campaign.data.name} action={activateButton || undefined}>
      <div className="flex flex-col gap-4">
        <StatusPill tone={CAMPAIGN_STATUS_TONE[campaign.data.status]}>{CAMPAIGN_STATUS_LABEL[campaign.data.status]}</StatusPill>
        {isDraft && (
          <Notice title="Todavía no se difundió" tone="neutral">
            Cuando la actives, los interesados del alcance la van a ver en los canales elegidos.
          </Notice>
        )}
        <div className="grid gap-4 lg:grid-cols-2">
          <DefinitionCard definition={detail.definition} />
          <ScopeCard campaign={campaign.data} programName={detail.programName} cohortLabel={detail.cohortLabel} />
        </div>
      </div>
      <ConfirmActionDialog
        open={detail.activationOpen}
        onOpenChange={(open) => (open ? detail.openActivation() : detail.closeActivation())}
        title="¿Activar la campaña?"
        description={`${campaign.data.name} empieza a difundirse hoy a los interesados del alcance, en los canales elegidos.`}
        confirmLabel="Activar campaña"
        confirmVariant="primary"
        pending={detail.activating}
        onConfirm={detail.activate}
      />
    </PageContainer>
  );
}
