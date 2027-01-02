import { useState } from 'react';
import { useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useQueryClient } from '@tanstack/react-query';
import { BackLink } from '@/components/BackLink';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { CourseCycleCard } from '@/features/academic-structure/components/CourseCycleCard';
import { CourseEditionsTable } from '@/features/academic-structure/components/CourseEditionsTable';
import { CoursePublicationCard } from '@/features/academic-structure/components/CoursePublicationCard';
import { CourseSyllabusCard } from '@/features/academic-structure/components/CourseSyllabusCard';
import { CourseWebContentCard } from '@/features/academic-structure/components/CourseWebContentCard';
import {
  EditingStatus,
  FichaChangesBar,
  FichaHeaderActions,
  FichaReview,
  FichaSections,
} from '@/features/academic-structure/components/OfferingFicha';
import { PriceApprovalNotice, PriceStartField } from '@/features/academic-structure/components/PriceStartField';
import { PriceStatusNotices, PriceStatusPill } from '@/features/academic-structure/components/PriceStatus';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';
import { useCourse, useUpdateCourse } from '@/features/academic-structure/hooks/useCourses';
import { usePriceStatus } from '@/features/academic-structure/hooks/useOfferingPrices';
import { useFichaDraft } from '@/features/academic-structure/hooks/useFichaDraft';
import { categoryLabel } from '@/features/academic-structure/lib/categoryOptions';
import { EDIT_LOCK_HINT_ID } from '@/features/academic-structure/lib/editLock';
import {
  COURSE_SECTIONS,
  buildChangeRows,
  changedFields,
  toCourseDraft,
  toCoursePayload,
  validateCourseDraft,
} from '@/features/academic-structure/lib/offeringDraft';
import { isAwaitingPrice, priceStartError } from '@/features/academic-structure/lib/priceStart';
import { describeSaveError } from '@/features/academic-structure/lib/offeringForm';
import { CourseRequestsAndWaitlistCard } from '@/features/enrollment';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { formatDate, formatMoney } from '@/lib/billing';
import { formatCourseDuration } from '@/lib/courseDuration';
import { canDoAction } from '@/lib/actionAccess';
import { isScreenGranted } from '@/routes/permissionGating';

const EDIT_PERMISSIONS = [
  'academicstructure.manage_courses',
  'academicstructure.change_course_status',
  'academicstructure.change_catalog_visibility',
];
const SECTIONS_BEFORE_SYLLABUS = COURSE_SECTIONS.slice(0, -1);
const SECTIONS_AFTER_SYLLABUS = COURSE_SECTIONS.slice(-1);

export function CourseSheetPage() {
  const { id, cursoId } = useParams();
  const courseId = id ?? cursoId;
  const { roleBase } = useActiveRole();
  const location = useLocation();
  const fromOffer = location.pathname.includes('/oferta-academica/');
  const listBack = fromOffer
    ? { to: '/oferta-academica?tab=cursos', label: 'Oferta académica' }
    : { to: '/gestion-academica?section=cursos', label: 'Cursos' };
  const back = location.state?.from ?? listBack;
  const { data: course, isLoading, isError, error, refetch } = useCourse(courseId);

  if (!course && (isLoading || !isError)) {
    return (
      <PageContainer>
        <Skeleton className="h-8 w-64 rounded-card" />
      </PageContainer>
    );
  }

  if (!course) {
    return (
      <PageContainer>
        <LoadErrorState
          error={error}
          onRetry={refetch}
          resource="el curso"
          backTo={listBack.to}
          backLabel={fromOffer ? 'la oferta académica' : 'cursos'}
        />
      </PageContainer>
    );
  }

  return <CourseSheet key={courseId} courseId={courseId} course={course} roleBase={roleBase} back={back} />;
}

function CourseSheet({ courseId, course, roleBase, back }) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { permissionCodes } = useMyPermissions();
  const updateCourse = useUpdateCourse(courseId);
  const [failure, setFailure] = useState(null);
  const [webDirty, setWebDirty] = useState(false);

  const canEdit = permissionCodes?.has('academicstructure.manage_courses') ?? false;
  const readOnly = !!permissionCodes && !EDIT_PERMISSIONS.some((code) => permissionCodes.has(code));
  const base = toCourseDraft(course);
  const ficha = useFichaDraft(base);
  const { draft } = ficha;
  const editing = ficha.editing && canEdit;
  const fields = changedFields(COURSE_SECTIONS, base, draft);
  const priceStatus = usePriceStatus('courses', courseId, { enabled: canEdit }).data;
  const tuition = priceStatus?.tuition;
  const awaitingPrice = isAwaitingPrice(tuition);
  const needsStartDate = !!priceStatus?.approvalRequired && !course.price && !awaitingPrice && draft.price !== '';
  const startError = needsStartDate ? priceStartError(draft.priceEffectiveFrom) : null;
  const errors = fields.length > 0
    ? { ...validateCourseDraft(draft, course), ...(startError && { priceEffectiveFrom: startError }) }
    : {};
  const priceOverride = {
    disabled: awaitingPrice,
    hint: awaitingPrice
      ? tuition.status === 'SCHEDULED'
        ? `Ya hay un precio aprobado que rige desde el ${formatDate(tuition.effectiveFrom)}.`
        : 'Hay un precio esperando aprobación. Vas a poder cambiarlo cuando el director decida.'
      : undefined,
    readValue: awaitingPrice && tuition.amount
      ? `${formatMoney(tuition.amount)} · ${tuition.status === 'SCHEDULED' ? 'aprobado' : 'pendiente'}`
      : undefined,
    after: needsStartDate ? (
      <div className="flex flex-col gap-3.5">
        <PriceStartField
          id="course-price-start"
          value={draft.priceEffectiveFrom}
          error={errors.priceEffectiveFrom}
          onChange={(value) => ficha.change('priceEffectiveFrom', value)}
        />
        <PriceApprovalNotice />
      </div>
    ) : null,
  };
  const sendsForApproval = needsStartDate && fields.some((field) => field.key === 'price');
  const { guardDialog } = useUnsavedChangesGuard((editing && fields.length > 0) || webDirty);
  const startsCycle = canDoAction('openCourse', roleBase, permissionCodes);
  const selectedCycleId = useSearchParams()[0].get('comision');

  async function apply() {
    setFailure(null);
    try {
      const updated = await updateCourse.mutateAsync(
        toCoursePayload(draft, course.price?.currency, { needsStartDate }),
      );
      if (updated?.id) queryClient.setQueryData(['admin-course', courseId], updated);
      ficha.stop();
      toast.success('Cambios aplicados');
    } catch (error) {
      setFailure({ title: 'No pudimos aplicar los cambios', message: describeSaveError(error, 'Probá de nuevo.').message });
    }
  }

  const sectionProps = { base, draft, editing, errors, onChange: ficha.change, overrides: { price: priceOverride } };

  return (
    <PageContainer
      title={course.name}
      description={
        <span className="flex flex-wrap items-center gap-2">
          {`${formatCourseDuration(course.durationMonths)} · ${categoryLabel(course.area)}`}
          <StatusPill tone={course.status === 'INACTIVE' ? 'neutral' : 'success'}>
            {course.status === 'INACTIVE' ? 'Inactivo' : 'Activo'}
          </StatusPill>
          <StatusPill tone={course.visibleInCatalog ? 'success' : 'neutral'}>
            {course.visibleInCatalog ? 'En catálogo' : 'No publicado'}
          </StatusPill>
          <PriceStatusPill status={priceStatus} />
          <EditingStatus editing={editing} />
        </span>
      }
      back={back}
      action={(startsCycle || (canEdit && !ficha.step)) && (
        <div className="flex flex-wrap gap-2 max-sm:w-full">
          {startsCycle && (
            <Button
              variant="primary"
              disabled={editing}
              aria-describedby={editing ? EDIT_LOCK_HINT_ID : undefined}
              onClick={() => navigate(`/oferta-academica/nuevo-ciclo?courseId=${courseId}`)}
            >
              Abrir comisión
            </Button>
          )}
          {canEdit && <FichaHeaderActions ficha={ficha} hasChanges={fields.length > 0} />}
        </div>
      )}
    >
      <div className="flex flex-col gap-4">
        {ficha.step ? (
          <FichaReview
            ficha={{ ...ficha, setStep: (step) => { setFailure(null); ficha.setStep(step); } }}
            rows={[
              ...buildChangeRows(fields, base, draft),
              ...(sendsForApproval ? [{ key: 'priceEffectiveFrom', label: 'Rige desde', today: '—', next: formatDate(draft.priceEffectiveFrom) }] : []),
            ]}
            consequence={sendsForApproval
              ? 'La cuota se envía al director para aprobar. El resto de los cambios queda vigente al aplicar.'
              : 'Los datos nuevos quedan vigentes al aplicar.'}
            failure={failure}
            applying={updateCourse.isPending}
            onApply={apply}
          />
        ) : (
          <>
            {readOnly && (
              <ReadOnlyNotice>Los datos, el temario y la publicación los cambia quien tiene permiso sobre cursos.</ReadOnlyNotice>
            )}
            {editing && (
              <p id={EDIT_LOCK_HINT_ID} className="text-size-12 text-ink-faint">
                Terminá o salí de la edición para usar las demás acciones.
              </p>
            )}
            <PriceStatusNotices
              status={priceStatus}
              approvalsPath={isScreenGranted(roleBase, 'aprobaciones/facturacion', permissionCodes) ? '/aprobaciones/facturacion' : null}
              retry="Cargá uno nuevo desde «Editar»."
            />
            {selectedCycleId ? (
              <div className="flex flex-col gap-2">
                <BackLink to={{ search: '' }} label="Volver a las comisiones" />
                <CourseCycleCard courseId={courseId} cycleId={selectedCycleId} locked={editing} />
              </div>
            ) : (
              <CourseEditionsTable courseId={courseId} locked={editing} />
            )}
            <CourseRequestsAndWaitlistCard courseId={courseId} />
            <FichaSections sections={SECTIONS_BEFORE_SYLLABUS} {...sectionProps} />
            <CourseSyllabusCard courseId={courseId} locked={editing} />
            <FichaSections sections={SECTIONS_AFTER_SYLLABUS} {...sectionProps} />
            {canEdit && <CourseWebContentCard courseId={courseId} course={course} locked={editing} onDirtyChange={setWebDirty} />}
            <CoursePublicationCard courseId={courseId} course={course} locked={editing} />
            <FichaChangesBar ficha={ficha} changeCount={fields.length} errors={errors} />
          </>
        )}
        {guardDialog}
      </div>
    </PageContainer>
  );
}
