import { Link, useSearchParams } from 'react-router-dom';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { useProgramCampaignBadges } from '@/features/crm';
import { CatalogHero } from '@/features/enrollment/components/CatalogHero';
import { OfferingResults } from '@/features/enrollment/components/OfferingResults';
import { TabMisSolicitudes } from '@/features/enrollment/components/TabMisSolicitudes';
import { useCatalogOffering, useProgramAdmissionBadges } from '@/features/enrollment/hooks/useCatalogOffering';
import {
  CATALOG_PATH,
  describeOfferingView,
  filterOfferingByQuery,
  hasOfferingFilters,
  parseOfferingFilters,
} from '@/features/enrollment/lib/catalogOffering';

const MY_APPLICATIONS_TAB = 'mis-solicitudes';

function MyApplicationsView() {
  return (
    <PageContainer title="Mis solicitudes" breadcrumb={[{ label: 'Oferta académica', to: CATALOG_PATH }, { label: 'Mis solicitudes' }]}>
      <TabMisSolicitudes />
    </PageContainer>
  );
}

function OfferingView({ filters }) {
  const offering = useCatalogOffering(filters);
  const items = filterOfferingByQuery(offering.items, filters.q);
  const badges = useProgramAdmissionBadges(items);
  const campaigns = useProgramCampaignBadges(items);
  const filtered = hasOfferingFilters(filters);
  const { title, crumbs } = describeOfferingView(filters);
  let status = 'ready';
  if (offering.isLoading) status = 'loading';
  else if (offering.isError) status = 'error';

  return (
    <PageContainer
      title={title}
      description={!filtered ? 'Elegí una carrera o un curso para ver el detalle e inscribirte.' : undefined}
      action={
        <Button asChild variant="outline" className="min-h-11 sm:min-h-9">
          <Link to={`${CATALOG_PATH}?tab=${MY_APPLICATIONS_TAB}`}>Mis solicitudes</Link>
        </Button>
      }
      breadcrumb={filtered ? crumbs : undefined}
    >
      {!filtered && status === 'ready' && <CatalogHero items={items} />}
      {campaigns.isError && (
        <Notice tone="neutral" className="flex flex-wrap items-center justify-between gap-2">
          <span>No pudimos cargar las campañas.</span>
          <Button variant="outline" size="sm" onClick={campaigns.retry}>
            Reintentar
          </Button>
        </Notice>
      )}
      <OfferingResults
        status={status}
        items={items}
        badges={badges}
        campaigns={campaigns}
        filtered={filtered}
        error={offering.error}
        onRetry={offering.refetch}
      />
    </PageContainer>
  );
}

export function Catalogo() {
  const [searchParams] = useSearchParams();
  if (searchParams.get('tab') === MY_APPLICATIONS_TAB) return <MyApplicationsView />;
  return <OfferingView filters={parseOfferingFilters(searchParams)} />;
}
