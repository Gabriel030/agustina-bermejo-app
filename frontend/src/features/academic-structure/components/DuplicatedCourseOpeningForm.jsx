import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { CourseOpeningForm } from '@/features/academic-structure/components/CourseOpeningForm';
import { useCicloSecciones, useCiclos } from '@/features/academic-structure/hooks/useCiclos';
import { useCursoTemario } from '@/features/academic-structure/hooks/useCourses';
import { useSectionInstructorAssignments } from '@/features/academic-structure/hooks/useEditionEditing';
import { duplicatedEdition } from '@/features/academic-structure/lib/duplicatedEdition';

export function DuplicatedCourseOpeningForm({ courseId, coursePath, sourceCycleId }) {
  const cycles = useCiclos({ courseId });
  const sections = useCicloSecciones(Number(sourceCycleId));
  const subjects = useCursoTemario(courseId);
  const assignments = useSectionInstructorAssignments((sections.data ?? []).map((section) => section.id));

  const queries = [cycles, sections, subjects, ...assignments];
  if (queries.some((query) => query.isError)) {
    return <LoadErrorState onRetry={() => queries.forEach((query) => query.isError && query.refetch())} resource="la comisión a duplicar" />;
  }
  if (queries.some((query) => query.isLoading)) return <Skeleton className="h-[320px] w-full rounded-control" />;

  const cycle = cycles.data.find((candidate) => String(candidate.id) === String(sourceCycleId));
  const initial = cycle && duplicatedEdition({
    cycle,
    sections: sections.data,
    assignmentsBySection: Object.fromEntries(sections.data.map((section, index) => [section.id, assignments[index].data ?? []])),
    subjects: subjects.data,
  });

  return (
    <div className="flex flex-col gap-4">
      <Notice tone="info">
        {initial
          ? 'Copiamos la configuración. Elegí el período y las fechas: no se copian inscriptos ni fechas.'
          : 'No encontramos la comisión a duplicar. Podés cargarla desde cero.'}
      </Notice>
      <CourseOpeningForm courseId={courseId} coursePath={coursePath} initial={initial} />
    </div>
  );
}
