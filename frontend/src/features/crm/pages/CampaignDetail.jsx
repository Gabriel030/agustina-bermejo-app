import { Lock, Play, Send } from 'lucide-react';
import { Card } from '@/components/Card';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { DescriptionList } from '@/components/DescriptionList';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { useCampaignDetail } from '@/features/crm/hooks/useCampaignDetail';
import {
  CAMPAIGN_KIND_LABEL,
  CAMPAIGN_STATUS_LABEL,
  CAMPAIGN_STATUS_TONE,
  WHOLE_CAREER_LABEL,
  appliesToText,
  campaignPeriodText,
  channelsText,
  daysUntil,
  definitionWindowText,
  discountValueText,
  formatCampaignDate,
} from '@/features/crm/lib/campaign';

const TERMINATION_INFO = 'La campaña finaliza sola al vencer su vigencia. No se finaliza a mano.';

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
            { label: 'Ventana de la definición', value: definitionWindowText(definition) },
          ]}
        />
      ) : (
        <p className="text-size-14 text-ink-soft">La definición ya no está en el catálogo de Facturación.</p>
      )}
    </Card>
  );
}

function statusLine(campaign) {
  if (campaign.status === 'ACTIVE') return { label: 'Finaliza en', value: `${daysUntil(campaign.validTo)} días` };
  if (campaign.status === 'ENDED') return { label: 'Estado', value: `Finalizó el ${formatCampaignDate(campaign.validTo)}` };
  return { label: 'Estado', value: 'Sin activar' };
}

function ScopeCard({ campaign, programName, cohortLabel }) {
  const status = statusLine(campaign);
  const cohortText = campaign.programCohortId == null ? 'Todas' : cohortLabel ?? '—';
  return (
    <Card className="flex flex-col gap-4 p-5">
      <div className="flex items-center gap-2">
        <h2 className="text-size-16 font-semibold text-ink">Alcance y difusión</h2>
        <InfoTip label="Cómo termina una campaña">{TERMINATION_INFO}</InfoTip>
      </div>
      <DescriptionList
        labelWidth="9rem"
        items={[
          { label: 'Carrera', value: programName ?? '—' },
          { label: 'Cohorte', value: cohortText },
          { label: 'Vigencia', value: <span className="tabular-nums">{campaignPeriodText(campaign)}</span> },
          { label: status.label, value: status.value },
          { label: 'Canales', value: channelsText(campaign.channels) },
        ]}
      />
    </Card>
  );
}

function DetailLoading() {
  return (
    <div className="flex flex-col gap-4" aria-busy="true">
      <Skeleton className="h-8 w-72 max-w-full" />
      <Skeleton className="h-4 w-96 max-w-full" />
      <div className="grid gap-4 lg:grid-cols-2">
        <Skeleton className="h-48" />
        <Skeleton className="h-48" />
      </div>
    </div>
  );
}

export function CampaignDetail() {
  const detail = useCampaignDetail();
  const basePath = useReviewBasePath();
  const { campaign } = detail;
  const breadcrumb = [{ label: 'CRM', to: `${basePath}/crm/resumen` }, { label: 'Campañas', to: `${basePath}/crm/campanias` }, { label: campaign.data?.name ?? 'Campaña' }];

  if (detail.forbidden) {
    return (
      <PageContainer title="Campaña" breadcrumb={breadcrumb}>
        <EmptyState icon={Lock} title="No tenés acceso a las campañas" description="Tu rol no tiene permiso para ver las campañas del CRM. Pedile acceso a Dirección." />
      </PageContainer>
    );
  }
  if (campaign.isError && !campaign.data) {
    return (
      <PageContainer title="Campaña" breadcrumb={breadcrumb}>
        <LoadErrorState bare error={campaign.error} onRetry={campaign.refetch} resource="la campaña" />
      </PageContainer>
    );
  }
  if (!campaign.data) {
    return (
      <PageContainer title="Campaña" breadcrumb={breadcrumb}>
        <DetailLoading />
      </PageContainer>
    );
  }

  const data = campaign.data;
  const isDraft = data.status === 'DRAFT';
  const subtitle = `${detail.definition ? CAMPAIGN_KIND_LABEL[detail.definition.discountType] : CAMPAIGN_KIND_LABEL[data.kind]} · ${detail.programName ?? '—'} · ${data.programCohortId == null ? WHOLE_CAREER_LABEL : `Cohorte ${detail.cohortLabel ?? ''}`}`;

  return (
    <PageContainer
      title={data.name}
      titleHelp={<StatusPill tone={CAMPAIGN_STATUS_TONE[data.status]}>{CAMPAIGN_STATUS_LABEL[data.status]}</StatusPill>}
      description={subtitle}
      breadcrumb={breadcrumb}
    >
      <div className="flex flex-col gap-4">
        {!detail.canManage && (
          <Notice tone="neutral" icon={Lock}>
            <b>Solo lectura.</b> Tu rol puede ver las campañas pero no gestionarlas: las gestiona Dirección.
          </Notice>
        )}
        {data.status === 'ENDED' && (
          <Notice tone="neutral" icon={Lock}>
            Esta campaña finalizó el {formatCampaignDate(data.validTo)}.
          </Notice>
        )}
        {isDraft ? (
          <Card className="p-5">
            <EmptyState
              icon={Send}
              title="Todavía no se difundió"
              description={
                detail.canManage
                  ? 'Cuando actives la campaña, los interesados del alcance la van a ver en los canales elegidos y vas a ver acá cuántos se inscriben.'
                  : 'Cuando Dirección la active, vas a ver acá cuántos interesados alcanzó y cuántos se inscribieron.'
              }
              action={
                detail.canManage ? (
                  <Button type="button" variant="primary" onClick={detail.openActivation}>
                    <Play aria-hidden="true" />
                    Activar campaña
                  </Button>
                ) : undefined
              }
            />
          </Card>
        ) : null}
        <div className="grid gap-4 lg:grid-cols-2">
          <DefinitionCard definition={detail.definition} />
          <ScopeCard campaign={data} programName={detail.programName} cohortLabel={detail.cohortLabel} />
        </div>
      </div>
      <ConfirmActionDialog
        open={detail.activationOpen}
        onOpenChange={(open) => (open ? detail.openActivation() : detail.closeActivation())}
        title="¿Activar la campaña?"
        description={`${data.name} empieza a difundirse hoy a los interesados del alcance, en los canales elegidos.`}
        confirmLabel="Activar campaña"
        confirmVariant="primary"
        pending={detail.activating}
        onConfirm={detail.activate}
      />
    </PageContainer>
  );
}
