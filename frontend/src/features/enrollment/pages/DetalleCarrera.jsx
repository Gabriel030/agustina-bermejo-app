import { useNavigate, useParams } from 'react-router-dom';
import { Card } from '@/components/Card';
import {
  usePrograma,
  useProgramaPricing,
  useOpenProgramCohorts,
  useProgramaPlanDeEstudio,
} from '@/features/enrollment/hooks/useCatalogo';
import { formatMoney } from '@/lib/utils';
import { useMyModules } from '@/hooks/useMyModules';
import { formatCredits, groupSubjectsByYear, isListedInCatalog, programSummary, subjectTag } from '@/lib/catalog';
import { useProgramViewerStatus } from '@/features/enrollment/hooks/useCatalogViewer';
import { OfferCampaignBanner } from '@/features/crm';
import { CatalogBlock } from '@/features/enrollment/components/CatalogBlock';
import { CatalogItemList } from '@/features/enrollment/components/CatalogItemList';
import { CatalogTextSection } from '@/features/enrollment/components/CatalogTextSection';
import {
  CatalogDetailLayout,
  CatalogDetailLoadError,
  CatalogDetailLoading,
  CatalogEnrollAction,
  CatalogViewerAction,
} from '@/features/enrollment/components/CatalogDetailLayout';

const CATALOG_PATH = '/catalogo?tab=carreras';

function enrollmentReason(cohortsQuery) {
  if (cohortsQuery.isError) return 'No pudimos verificar las cohortes abiertas.';
  if (cohortsQuery.data && cohortsQuery.data.length === 0) return 'Todavía no hay cohortes abiertas para esta carrera.';
  return null;
}

export function DetalleCarrera() {
  const { id } = useParams();
  const navigate = useNavigate();

  const programQuery = usePrograma(id);
  const { billingEnabled } = useMyModules();
  const pricingQuery = useProgramaPricing(id, { enabled: billingEnabled });
  const cohortsQuery = useOpenProgramCohorts(id);
  const planQuery = useProgramaPlanDeEstudio(id);
  const viewer = useProgramViewerStatus(id);
  const programa = programQuery.data;
  const usesCredits = programa?.usesCredits !== false;

  if (programQuery.isError) {
    return (
      <CatalogDetailLoadError
        error={programQuery.error}
        onRetry={programQuery.refetch}
        resource="la carrera"
        backTo={CATALOG_PATH}
      />
    );
  }
  if (programQuery.isLoading || !programa || viewer.loading) {
    return <CatalogDetailLoading />;
  }
  if (viewer.canApply && !isListedInCatalog(programa)) {
    return (
      <CatalogDetailLoadError
        error={{ status: 404 }}
        resource="la carrera"
        backTo={CATALOG_PATH}
      />
    );
  }

  const pricing = pricingQuery.data;

  return (
    <CatalogDetailLayout
      backTo={CATALOG_PATH}
      hiddenNotice={viewer.state === 'PREVIEW' && !isListedInCatalog(programa) ? 'Programa no visible en el catálogo' : null}
      title={programa.name}
      imageUrl={programa.imageUrl}
      summary={programSummary(programa)}
      action={
        <CatalogViewerAction
          viewer={viewer}
          previewText="Vista previa del catálogo"
          notices={{
            ENROLLED: { text: 'Ya cursás esta carrera.', to: '/alumno/mis-carreras', linkLabel: 'Ir a Mis carreras' },
            PENDING_APPLICATION: {
              text: 'Ya tenés una solicitud pendiente para esta carrera.',
              to: `/mis-solicitudes/${viewer.applicationId}`,
              linkLabel: 'Ver solicitud',
            },
          }}
          enrollAction={
            <CatalogEnrollAction
              onEnroll={() => navigate(`/catalogo/carreras/${id}/inscribirme`)}
              disabled={!cohortsQuery.data?.length}
              reason={enrollmentReason(cohortsQuery)}
              onRetry={cohortsQuery.isError ? cohortsQuery.refetch : undefined}
            />
          }
        />
      }
    >
      <OfferCampaignBanner programId={id} cohorts={cohortsQuery.data} cohortsPending={cohortsQuery.isPending} />
      {billingEnabled && (
        <CatalogBlock query={pricingQuery} resource="los precios">
          <Card className="flex flex-wrap gap-6 p-5">
            <div>
              <div className="text-size-12 text-ink-faint">Matrícula (1ª cohorte)</div>
              <div className="text-size-15 font-bold text-ink">{formatMoney(pricing?.matriculaCohorte1) || 'A definir'}</div>
            </div>
            <div>
              <div className="text-size-12 text-ink-faint">Matrícula (2ª cohorte)</div>
              <div className="text-size-15 font-bold text-ink">{formatMoney(pricing?.matriculaCohorte2) || 'A definir'}</div>
            </div>
            <div>
              <div className="text-size-12 text-ink-faint">Cuota mensual</div>
              <div className="text-size-15 font-bold text-ink">{formatMoney(pricing?.cuotaMensual) || 'A definir'}</div>
            </div>
          </Card>
        </CatalogBlock>
      )}

      <CatalogTextSection heading="Título que otorga" text={programa.awardedTitle} />
      <CatalogTextSection heading="Perfil del egresado" text={programa.graduationProfile} />
      <CatalogTextSection heading="Requisitos de ingreso" text={programa.admissionRequirements} />

      <h2 className="font-heading text-size-15 font-semibold text-ink-soft">Plan de estudio</h2>
      <CatalogBlock query={planQuery} resource="el plan de estudio" skeletonClassName="h-40">
        {planQuery.data?.length === 0 && (
          <Card className="p-6 text-size-14 text-ink-faint">Todavía no se cargó el plan de estudio de esta carrera.</Card>
        )}
        {groupSubjectsByYear(planQuery.data).map((group) => (
          <CatalogItemList
            key={group.year}
            heading={group.label}
            items={group.items.map((subject) => ({
              id: subject.id,
              title: subject.subjectName,
              detail: usesCredits ? formatCredits(subject.credits) : null,
              tag: subjectTag(subject),
            }))}
          />
        ))}
      </CatalogBlock>
    </CatalogDetailLayout>
  );
}
