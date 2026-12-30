import { useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { PageContainer } from '@/components/PageContainer';
import { toast } from '@/components/ui/toast-store';
import {
  EditingStatus,
  ElsewhereCard,
  FichaChangesBar,
  FichaHeaderActions,
  FichaReview,
  FichaSections,
} from '@/features/academic-structure/components/OfferingFicha';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';
import { useCourseSubjects, useUpdateCourse } from '@/features/academic-structure/hooks/useCourses';
import { useFichaDraft } from '@/features/academic-structure/hooks/useFichaDraft';
import { categoryLabel } from '@/features/academic-structure/lib/categoryOptions';
import {
  COURSE_SECTIONS,
  buildChangeRows,
  changedFields,
  toCourseDraft,
  toCoursePayload,
  validateCourseDraft,
} from '@/features/academic-structure/lib/offeringDraft';
import { describeSaveError } from '@/features/academic-structure/lib/offeringForm';
import { formatCourseDuration } from '@/lib/courseDuration';

const OTHER_EDITORS = 'Lo cambia Administrativo o Subdirector';

function elsewhereRows({ course, basePath, subjects }) {
  const modules = subjects.data?.length ?? 0;
  return [
    {
      label: 'Temario',
      value: subjects.isError ? 'No disponible' : subjects.isPending ? 'Cargando…' : `${modules} ${modules === 1 ? 'módulo' : 'módulos'}`,
      note: OTHER_EDITORS,
    },
    {
      label: 'Estado y catálogo',
      value: `${course.status === 'INACTIVE' ? 'Inactivo' : 'Activo'} · ${course.visibleInCatalog ? 'En catálogo' : 'No publicado'}`,
      note: OTHER_EDITORS,
    },
    {
      label: 'Reglas de aprobación',
      value: 'No son por curso: se asignan al temario o a la comisión',
      ...(basePath === '/director' ? { to: '/director/reglas-de-aprobacion' } : { note: 'Las define Dirección' }),
    },
    { label: 'Comisión y preceptores', value: 'Del ciclo vigente', below: true },
  ];
}

export function CourseFicha({ courseId, course, basePath, canEdit, actions, back, children }) {
  const queryClient = useQueryClient();
  const subjects = useCourseSubjects(courseId);
  const updateCourse = useUpdateCourse(courseId);
  const [failure, setFailure] = useState(null);

  const base = toCourseDraft(course);
  const ficha = useFichaDraft(base);
  const { draft, editing } = ficha;
  const fields = changedFields(COURSE_SECTIONS, base, draft);
  const errors = fields.length > 0 ? validateCourseDraft(draft, course) : {};
  const { guardDialog } = useUnsavedChangesGuard(editing && fields.length > 0);

  async function apply() {
    setFailure(null);
    try {
      const updated = await updateCourse.mutateAsync(toCoursePayload(draft, course.price?.currency));
      if (updated?.id) queryClient.setQueryData(['admin-course', courseId], updated);
      ficha.stop();
      toast.success('Cambios aplicados');
    } catch (error) {
      setFailure({ title: 'No pudimos aplicar los cambios', message: describeSaveError(error, 'Probá de nuevo.').message });
    }
  }

  return (
    <PageContainer
      title={course.name}
      description={
        <span className="flex flex-wrap items-center gap-2">
          {`${formatCourseDuration(course.durationMonths)} · ${categoryLabel(course.area)}`}
          <EditingStatus editing={editing} readOnly={!canEdit} />
        </span>
      }
      back={back}
      action={!ficha.step && (canEdit || actions) && (
        <div className="flex flex-wrap gap-2 max-sm:w-full">
          {canEdit && <FichaHeaderActions ficha={ficha} hasChanges={fields.length > 0} />}
          {actions}
        </div>
      )}
    >
      <div className="flex flex-col gap-4">
        {ficha.step ? (
          <FichaReview
            ficha={{ ...ficha, setStep: (step) => { setFailure(null); ficha.setStep(step); } }}
            rows={buildChangeRows(fields, base, draft)}
            consequence="Los datos nuevos quedan vigentes al aplicar."
            failure={failure}
            applying={updateCourse.isPending}
            onApply={apply}
          />
        ) : (
          <>
            <FichaSections sections={COURSE_SECTIONS} base={base} draft={draft} editing={editing} errors={errors} onChange={ficha.change} />
            <ElsewhereCard editing={editing} rows={elsewhereRows({ course, basePath, subjects })} />
            {children}
            <FichaChangesBar ficha={ficha} changeCount={fields.length} errors={errors} />
          </>
        )}
        {guardDialog}
      </div>
    </PageContainer>
  );
}
