import { useNavigate, useParams } from 'react-router-dom';
import { Card } from '@/components/Card';
import { useCurso, useCursoPricing, useCursoTemario } from '@/features/enrollment/hooks/useCatalogo';
import { formatMoney } from '@/lib/utils';
import { useMyModules } from '@/hooks/useMyModules';
import { courseSummary, formatWeeklyWorkload, isListedInCatalog } from '@/lib/catalog';
import { useCourseViewerStatus } from '@/features/enrollment/hooks/useCatalogViewer';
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

const CATALOG_PATH = '/catalogo?tab=cursos';

function enrollmentReason(course) {
  if (!course.registrationOpen) return { text: 'La inscripción a este curso está cerrada. Consultá en Secretaría cuándo se abre.', tone: 'muted' };
  if (course.full) {
    return { text: 'El cupo está completo: si te inscribís, quedás en lista de espera.', tone: 'warning' };
  }
  return { text: null, tone: 'muted' };
}

export function DetalleCurso() {
  const { id } = useParams();
  const navigate = useNavigate();

  const courseQuery = useCurso(id);
  const { billingEnabled } = useMyModules();
  const pricingQuery = useCursoPricing(id, { enabled: billingEnabled });
  const syllabusQuery = useCursoTemario(id);
  const viewer = useCourseViewerStatus(id);
  const curso = courseQuery.data;

  if (courseQuery.isError) {
    return (
      <CatalogDetailLoadError
        error={courseQuery.error}
        onRetry={courseQuery.refetch}
        resource="el curso"
        backTo={CATALOG_PATH}
      />
    );
  }
  if (courseQuery.isLoading || !curso || viewer.loading) {
    return <CatalogDetailLoading />;
  }
  if (viewer.canApply && !isListedInCatalog(curso)) {
    return (
      <CatalogDetailLoadError
        error={{ status: 404 }}
        resource="el curso"
        backTo={CATALOG_PATH}
      />
    );
  }

  const reason = enrollmentReason(curso);

  return (
    <CatalogDetailLayout
      backTo={CATALOG_PATH}
      hiddenNotice={viewer.state === 'PREVIEW' && !isListedInCatalog(curso) ? 'Curso no visible en el catálogo' : null}
      title={curso.name}
      imageUrl={curso.imageUrl}
      summary={courseSummary(curso)}
      action={
        <CatalogViewerAction
          viewer={viewer}
          previewText="Vista previa del catálogo"
          notices={{
            ENROLLED: { text: 'Ya estás inscripto en este curso.', to: '/alumno/mis-cursos', linkLabel: 'Ir a Mis cursos' },
            WAITLISTED: { text: 'Estás en la lista de espera de este curso.', to: '/alumno/mis-cursos', linkLabel: 'Ir a Mis cursos' },
            PENDING_APPLICATION: {
              text: 'Tu comprobante de pago de este curso está en revisión.',
              to: '/catalogo?tab=mis-solicitudes',
              linkLabel: 'Ver mis solicitudes',
            },
          }}
          enrollAction={
            <CatalogEnrollAction
              onEnroll={() => navigate(`/catalogo/cursos/${id}/inscribirme`)}
              disabled={!curso.registrationOpen}
              reason={reason.text}
              reasonTone={reason.tone}
            />
          }
        />
      }
    >
      {billingEnabled && (
        <CatalogBlock query={pricingQuery} resource="los precios">
          <Card className="flex flex-wrap gap-6 p-5">
            <div>
              <div className="text-size-12 text-ink-faint">Cuota mensual</div>
              <div className="text-size-15 font-bold text-ink">{formatMoney(pricingQuery.data?.cuotaMensual) || 'A definir'}</div>
            </div>
          </Card>
        </CatalogBlock>
      )}

      <CatalogTextSection heading="Título que otorga" text={curso.awardedTitle} />
      <CatalogTextSection heading="A quién va dirigido y qué se aprende" text={curso.audienceAndOutcomes} />
      <CatalogTextSection heading="Requisitos de ingreso" text={curso.admissionRequirements} />

      <h2 className="font-heading text-size-15 font-semibold text-ink-soft">Temario</h2>
      <CatalogBlock query={syllabusQuery} resource="el temario" skeletonClassName="h-40">
        {syllabusQuery.data?.length === 0 && (
          <Card className="p-6 text-size-14 text-ink-faint">Todavía no se cargó el temario de este curso.</Card>
        )}
        {syllabusQuery.data?.length > 0 && (
          <CatalogItemList
            items={syllabusQuery.data.map((module) => ({
              id: module.id,
              title: module.name,
              detail: module.weeklyWorkload ? formatWeeklyWorkload(module.weeklyWorkload) : null,
            }))}
          />
        )}
      </CatalogBlock>
    </CatalogDetailLayout>
  );
}
