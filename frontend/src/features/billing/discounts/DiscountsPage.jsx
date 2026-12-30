import { useMemo, useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { inboxPath } from '../authorization/authorizationRequests';
import { useDiscountDefinitions } from '../hooks/useDiscountDefinitions';
import { useOfferNames } from '../hooks/useOfferNames';
import { DefinitionsSection } from './DefinitionsSection';
import { GrantedDiscountsTab } from './GrantedDiscountsTab';
import { LostBenefitsSection } from './LostBenefitsSection';
import { PendingRequestsNotice } from './PendingRequestsNotice';
import { buildCatalogColumns, buildPromotionColumns } from './definitionColumns';
import { CATALOG_DISCOUNT_TYPES, definitionStatusKey } from './discountLabels';
import { useCan } from '@/hooks/useCan';

const TABS = ['catalog', 'promotions', 'granted'];
const DEFAULT_TAB = 'catalog';

const CATALOG_TIP =
  'Un descuento no se acumula con otros: en cada cuota se aplica el que deja el menor precio. Si empatan, gana beca, después promoción de cohorte, después pago anual.';
const PROMOTIONS_TIP =
  'Se aplica sola al inscribirse dentro de la ventana de inscripción y mientras haya cupo. Cada alumno puede tener una sola promoción de cohorte; si cumple varias, se le asigna la que más ahorra.';

const CATALOG_GROUPS = [
  { id: 'all', label: 'Todos', match: () => true },
  { id: 'active', label: 'Vigentes', match: (entry) => definitionStatusKey(entry) === 'ACTIVE' },
  { id: 'closed', label: 'Cerrados', match: (entry) => definitionStatusKey(entry) === 'CLOSED' },
];

const PROMOTION_GROUPS = [
  { id: 'all', label: 'Todas', match: () => true },
  { id: 'open', label: 'Abiertas', match: (entry) => entry.cohortPromotionStatus === 'OPEN' },
  { id: 'closed', label: 'Cerradas', match: (entry) => entry.cohortPromotionStatus === 'CLOSED' },
];

function CreateButton({ to, label }) {
  return (
    <Button asChild variant="primary">
      <Link to={to}>
        <Plus />
        {label}
      </Link>
    </Button>
  );
}

export function DiscountsPage() {
  const { roleBase } = useActiveRole();
  const appliesDirectly = useCan('billing.apply_adjustments_without_approval');
  const basePath = `/${roleBase}/descuentos`;
  const navigate = useNavigate();
  const [closing, setClosing] = useState(null);
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get('tab');
  const tab = TABS.includes(requestedTab) ? requestedTab : DEFAULT_TAB;

  const definitionsQuery = useDiscountDefinitions();
  const names = useOfferNames({ enabled: tab === 'promotions' });
  const catalogEntries = useMemo(
    () => (definitionsQuery.data ?? []).filter((entry) => CATALOG_DISCOUNT_TYPES.includes(entry.discountType)),
    [definitionsQuery.data],
  );
  const promotionEntries = useMemo(
    () => (definitionsQuery.data ?? []).filter((entry) => entry.discountType === 'COHORT_PROMOTION'),
    [definitionsQuery.data],
  );
  const catalogColumns = useMemo(() => buildCatalogColumns({ basePath, appliesDirectly, onClose: setClosing }), [basePath, appliesDirectly]);
  const promotionColumns = useMemo(() => buildPromotionColumns({ basePath, names, appliesDirectly, onClose: setClosing }), [basePath, names, appliesDirectly]);

  function changeTab(next) {
    setSearchParams(next === DEFAULT_TAB ? {} : { tab: next }, { replace: true });
  }

  const createAction =
    tab === 'promotions' ? (
      <CreateButton to={`${basePath}/promociones/nueva`} label={appliesDirectly ? 'Nueva promoción' : 'Proponer promoción'} />
    ) : tab === 'catalog' ? (
      <CreateButton to={`${basePath}/nuevo`} label={appliesDirectly ? 'Nuevo descuento' : 'Proponer descuento'} />
    ) : undefined;

  return (
    <PageContainer
      title="Descuentos"
      description="Descuentos y promociones que se aplican al calcular la cuota."
      action={createAction}
    >
      <PendingRequestsNotice roleBase={roleBase} />
      <Tabs value={tab} onValueChange={changeTab} className="gap-4">
        <TabsList variant="line">
          <TabsTrigger value="catalog">Becas y pago anual</TabsTrigger>
          <TabsTrigger value="promotions">Promociones de cohorte</TabsTrigger>
          <TabsTrigger value="granted">Otorgados</TabsTrigger>
        </TabsList>

        <TabsContent value="catalog" className="flex flex-col gap-6">
          <DefinitionsSection
            title="Becas y pago anual"
            tip={CATALOG_TIP}
            searchLabel="Buscar descuento"
            emptyTitle="Todavía no hay descuentos"
            emptyDescription={appliesDirectly ? 'Creá el primero para ofrecerlo a los alumnos.' : 'Proponé el primero y el ADMIN lo aprueba.'}
            entries={catalogEntries}
            isLoading={definitionsQuery.isLoading}
            isError={definitionsQuery.isError}
            onRetry={() => definitionsQuery.refetch()}
            columns={catalogColumns}
            detailPath={(entry) => `${basePath}/${entry.id}`}
            mobileGroups={CATALOG_GROUPS}
            closing={closing}
            appliesDirectly={appliesDirectly}
            onCloseDialog={() => setClosing(null)}
            onSeeRequests={() => navigate(inboxPath(roleBase))}
          />
        </TabsContent>

        <TabsContent value="promotions" className="flex flex-col gap-6">
          <DefinitionsSection
            title="Promociones de cohorte"
            tip={PROMOTIONS_TIP}
            searchLabel="Buscar promoción"
            emptyTitle="Todavía no hay promociones"
            emptyDescription={appliesDirectly ? 'Creá una para una carrera, una cohorte o un curso.' : 'Proponé la primera y el ADMIN la aprueba.'}
            entries={promotionEntries}
            isLoading={definitionsQuery.isLoading || names.isLoading}
            isError={definitionsQuery.isError}
            onRetry={() => definitionsQuery.refetch()}
            columns={promotionColumns}
            detailPath={(entry) => `${basePath}/${entry.id}`}
            mobileGroups={PROMOTION_GROUPS}
            closing={closing}
            appliesDirectly={appliesDirectly}
            onCloseDialog={() => setClosing(null)}
            onSeeRequests={() => navigate(inboxPath(roleBase))}
          />
          {promotionEntries.length > 0 && <LostBenefitsSection roleBase={roleBase} promotions={promotionEntries} />}
        </TabsContent>

        <TabsContent value="granted">
          <GrantedDiscountsTab roleBase={roleBase} />
        </TabsContent>
      </Tabs>
    </PageContainer>
  );
}
