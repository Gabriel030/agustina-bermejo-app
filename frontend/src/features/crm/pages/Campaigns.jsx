import { useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { Lock, Megaphone, Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { useCampaignListing } from '@/features/crm/hooks/useCampaignListing';
import {
  CAMPAIGN_SEGMENTS,
  CAMPAIGN_STATUS_LABEL,
  CAMPAIGN_STATUS_TONE,
  CAMPAIGN_KIND_LABEL,
  campaignPeriodText,
  cohortLabelOf,
} from '@/features/crm/lib/campaign';
import { totalPagesOf } from '@/features/crm/lib/prospectCrm';

const READ_PERMISSION = 'crm.read_campaign';
const MANAGE_PERMISSION = 'crm.manage_campaign';

function buildColumns({ programNames, definitionNames, cohortLabels }) {
  return [
    {
      id: 'name',
      header: 'Campaña',
      enableSorting: false,
      accessorFn: (campaign) => campaign.name,
      meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[200px]' },
      cell: ({ row }) => (
        <div className="flex flex-col gap-0.5">
          <span className="text-size-14 font-semibold text-ink">{row.original.name}</span>
          <span className="text-size-12 text-ink-soft">{CAMPAIGN_KIND_LABEL[row.original.kind]}</span>
        </div>
      ),
    },
    {
      id: 'definition',
      header: 'Definición de Facturación',
      enableSorting: false,
      accessorFn: (campaign) => definitionNames.get(campaign.discountDefinitionId) ?? '',
      cell: ({ row }) => (
        <span className="text-size-13 text-ink">{definitionNames.get(row.original.discountDefinitionId) ?? '—'}</span>
      ),
    },
    {
      id: 'career',
      header: 'Carrera y cohorte',
      enableSorting: false,
      accessorFn: (campaign) => programNames.get(campaign.programId) ?? '',
      cell: ({ row }) => (
        <div className="flex flex-col">
          <span className="text-size-13 font-semibold text-ink">{programNames.get(row.original.programId) ?? '—'}</span>
          <span className="text-size-12 text-ink-soft">{cohortLabelOf(row.original, cohortLabels)}</span>
        </div>
      ),
    },
    {
      id: 'period',
      header: 'Vigencia',
      enableSorting: false,
      accessorFn: (campaign) => campaign.validFrom,
      cell: ({ row }) => <span className="text-size-13 text-ink tabular-nums">{campaignPeriodText(row.original)}</span>,
    },
    {
      id: 'status',
      header: 'Estado',
      enableSorting: false,
      accessorFn: (campaign) => CAMPAIGN_STATUS_LABEL[campaign.status],
      cell: ({ row }) => (
        <StatusPill tone={CAMPAIGN_STATUS_TONE[row.original.status]}>{CAMPAIGN_STATUS_LABEL[row.original.status]}</StatusPill>
      ),
    },
  ];
}

export function Campaigns() {
  const { permissionCodes } = useMyPermissions();
  const canRead = permissionCodes?.has(READ_PERMISSION) ?? true;
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const basePath = useReviewBasePath();
  const navigate = useNavigate();
  const listing = useCampaignListing();
  const { segment, campaigns, page, setPage, changeSegment, programNames, definitionNames, cohortLabels } = listing;
  const columns = useMemo(
    () => buildColumns({ programNames, definitionNames, cohortLabels }),
    [programNames, definitionNames, cohortLabels],
  );

  const forbidden = !canRead || (campaigns.isError && !campaigns.data && campaigns.error?.status === 403);
  const failed = campaigns.isError && !campaigns.data && !forbidden;
  const newCampaignButton = canManage && (
    <Button type="button" className="h-11 max-md:w-full md:h-10" onClick={() => navigate(`${basePath}/crm/campanias/nueva`)}>
      <Plus aria-hidden="true" />
      Nueva campaña
    </Button>
  );

  const emptyState =
    segment.key === 'all' ? (
      <EmptyState
        icon={Megaphone}
        title="Todavía no hay campañas"
        description="Una campaña difunde a los interesados una promoción de Facturación. Creá la primera."
        action={newCampaignButton || undefined}
      />
    ) : (
      <EmptyState icon={Megaphone} title="No hay campañas en este estado" description="Probá con otro estado." />
    );

  return (
    <PageContainer
      title="Campañas"
      titleHelp={
        <InfoTip label="Cómo funcionan las campañas">
          Una campaña apunta a una promoción de Facturación y la muestra a los interesados de una carrera o cohorte. El descuento lo define y lo aplica Facturación.
        </InfoTip>
      }
      action={!forbidden && newCampaignButton}
    >
      {forbidden ? (
        <EmptyState icon={Lock} title="No tenés acceso a las campañas" description="Pedile a Dirección que te dé acceso." />
      ) : (
        <div className="flex flex-col gap-3">
          {!canManage && <ReadOnlyNotice>Tu rol puede ver las campañas, pero las gestiona Dirección.</ReadOnlyNotice>}
          <KpiSegmentedGroup label="Estado de la campaña">
            {CAMPAIGN_SEGMENTS.map((item) => (
              <KpiFilterChip
                key={item.key}
                variant="segmented"
                label={item.label}
                pressed={segment.key === item.key}
                onClick={() => changeSegment(item.key)}
              />
            ))}
          </KpiSegmentedGroup>
          {failed ? (
            <LoadErrorState bare error={campaigns.error} onRetry={campaigns.refetch} resource="las campañas" />
          ) : (
            <DataTable
              manual
              compact
              className="w-full"
              caption="Campañas"
              columns={columns}
              data={campaigns.data?.items}
              getRowId={(campaign) => String(campaign.id)}
              minWidth={900}
              isLoading={campaigns.isLoading}
              isFetching={campaigns.isFetching && !campaigns.isLoading}
              isError={campaigns.isError}
              onRetry={campaigns.refetch}
              errorMessage="No pudimos cargar las campañas"
              pagination={{ page, totalPages: totalPagesOf(campaigns.data), totalCount: campaigns.data?.totalElements }}
              onPageChange={setPage}
              onRowClick={(campaign) => navigate(`${basePath}/crm/campanias/${campaign.id}`)}
              emptyState={emptyState}
              filteredEmptyState={emptyState}
            />
          )}
        </div>
      )}
    </PageContainer>
  );
}
