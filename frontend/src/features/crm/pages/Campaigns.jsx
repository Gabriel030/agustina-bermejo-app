import { useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { Lock, Megaphone, Plus, Search } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Button } from '@/components/ui/button';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { useCampaignListing } from '@/features/crm/hooks/useCampaignListing';
import {
  CAMPAIGN_KIND_LABEL,
  CAMPAIGN_SEGMENTS,
  CAMPAIGN_STATUS_LABEL,
  CAMPAIGN_STATUS_TONE,
  campaignPeriodText,
  cohortLabelOf,
} from '@/features/crm/lib/campaign';
import { totalPagesOf } from '@/features/crm/lib/prospectCrm';

const READ_PERMISSION = 'crm.read_campaign';
const MANAGE_PERMISSION = 'crm.manage_campaign';
const LIST_INFO = 'Una campaña apunta a una definición del catálogo de Facturación. El CRM la muestra a los interesados y cuenta las inscripciones. El descuento lo define y lo aplica Facturación.';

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
      header: 'Definición de facturación',
      enableSorting: false,
      accessorFn: (campaign) => definitionNames.get(campaign.discountDefinitionId) ?? '',
      cell: ({ row }) => (
        <span className="text-size-13 text-ink">{definitionNames.get(row.original.discountDefinitionId) ?? '—'}</span>
      ),
    },
    {
      id: 'career',
      header: 'Carrera / cohorte',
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

function NewCampaignAction({ canManage, onCreate }) {
  if (canManage) {
    return (
      <Button type="button" className="h-11 max-md:w-full md:h-10" onClick={onCreate}>
        <Plus aria-hidden="true" />
        Nueva campaña
      </Button>
    );
  }
  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild>
          <Button type="button" variant="outline" aria-disabled="true" className="h-11 cursor-not-allowed max-md:w-full md:h-10">
            <Lock aria-hidden="true" />
            Nueva campaña
          </Button>
        </TooltipTrigger>
        <TooltipContent>Las campañas las gestiona Dirección.</TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}

export function Campaigns() {
  const { permissionCodes } = useMyPermissions();
  const canRead = permissionCodes?.has(READ_PERMISSION) ?? true;
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const basePath = useReviewBasePath();
  const navigate = useNavigate();
  const listing = useCampaignListing();
  const { segment, campaigns, counts, visibleItems, search, setSearch, page, setPage, changeSegment } = listing;
  const { programNames, definitionNames, cohortLabels } = listing;
  const columns = useMemo(
    () => buildColumns({ programNames, definitionNames, cohortLabels }),
    [programNames, definitionNames, cohortLabels],
  );

  const forbidden = !canRead || (campaigns.isError && !campaigns.data && campaigns.error?.status === 403);
  const failed = campaigns.isError && !campaigns.data && !forbidden;
  const newCampaignAction = <NewCampaignAction canManage={canManage} onCreate={() => navigate(`${basePath}/crm/campanias/nueva`)} />;
  const isFiltered = Boolean(search.trim());
  const clearSearch = () => setSearch('');

  let emptyState = (
    <EmptyState
      icon={Megaphone}
      title="Todavía no hay campañas"
      description={
        canManage
          ? 'Una campaña difunde a los interesados una promoción de facturación y mide cuántos se inscriben. Creá la primera.'
          : 'Cuando Dirección cree campañas van a aparecer acá.'
      }
      action={canManage ? <Button type="button" variant="primary" onClick={() => navigate(`${basePath}/crm/campanias/nueva`)}><Plus aria-hidden="true" />Nueva campaña</Button> : undefined}
    />
  );
  if (isFiltered) {
    emptyState = (
      <EmptyState
        icon={Search}
        title="Ninguna campaña coincide"
        description="Probá con otra búsqueda o con otros filtros."
        action={<Button type="button" variant="outline" onClick={clearSearch}>Limpiar todos los filtros</Button>}
      />
    );
  }

  return (
    <PageContainer
      title="Campañas"
      description="Difundí una promoción de facturación a los interesados y medí cuántos se inscriben."
      titleHelp={<InfoTip label="Cómo funcionan las campañas">{LIST_INFO}</InfoTip>}
      action={!forbidden && newCampaignAction}
      breadcrumb={[{ label: 'CRM', to: `${basePath}/crm/resumen` }, { label: 'Campañas' }]}
    >
      {forbidden ? (
        <EmptyState
          icon={Lock}
          title="No tenés acceso a las campañas"
          description="Tu rol no tiene permiso para ver las campañas del CRM. Pedile acceso a Dirección."
        />
      ) : (
        <div className="flex flex-col gap-3">
          <KpiSegmentedGroup label="Estado de la campaña">
            {CAMPAIGN_SEGMENTS.map((item) => (
              <KpiFilterChip
                key={item.key}
                variant="segmented"
                label={item.label}
                count={counts[item.key]}
                pressed={segment.key === item.key}
                onClick={() => changeSegment(item.key)}
              />
            ))}
          </KpiSegmentedGroup>
          <TableToolbar
            search={search}
            onSearchChange={setSearch}
            searchLabel="Buscar por campaña o carrera"
            searchPlaceholder="Buscar por campaña o carrera"
            activeFilters={0}
            onClearFilters={clearSearch}
          />
          {failed ? (
            <LoadErrorState bare error={campaigns.error} onRetry={campaigns.refetch} resource="las campañas" />
          ) : (
            <DataTable
              manual
              compact
              className="w-full"
              caption="Campañas"
              columns={columns}
              data={visibleItems}
              getRowId={(campaign) => String(campaign.id)}
              minWidth={900}
              isLoading={campaigns.isLoading}
              isFetching={campaigns.isFetching && !campaigns.isLoading}
              isError={campaigns.isError}
              onRetry={campaigns.refetch}
              errorMessage="No pudimos cargar las campañas. Probá de nuevo en unos segundos."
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
