import { useState } from 'react';
import { ChangesBar } from '@/components/ChangesBar';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PreceptorMultiSelect } from '@/components/PreceptorMultiSelect';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { CourseEditionFields, LockedField } from '@/features/academic-structure/components/CourseEditionFields';
import { CourseEditionSectionFields } from '@/features/academic-structure/components/CourseEditionSectionFields';
import { FichaCard, FichaReview } from '@/features/academic-structure/components/OfferingFicha';
import { useCicloSecciones, useCycleOccupancy } from '@/features/academic-structure/hooks/useCiclos';
import { useClassrooms } from '@/features/academic-structure/hooks/useClassrooms';
import { useApplyEditionChanges, useSectionInstructorAssignments } from '@/features/academic-structure/hooks/useEditionEditing';
import { useInstructores } from '@/features/academic-structure/hooks/useInstructores';
import {
  EDITABLE_SCHEDULE_STATUSES,
  buildEditionChanges,
  currentEditionValues,
  hasEditionStarted,
  lockedDateReasons,
  needsDirectionForDates,
  validateEditionChanges,
} from '@/features/academic-structure/lib/courseEditionEdit';
import { useCourse } from '@/features/academic-structure/hooks/useCourses';
import { editionCode } from '@/features/academic-structure/lib/courseEditions';
import { COURSE_PRICE_REASON, coursePriceText } from '@/features/academic-structure/lib/courseOpening';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { usePreceptors } from '@/hooks/usePreceptors';

const byId = (items, name) => Object.fromEntries((items ?? []).map((item) => [item.id, name(item)]));

export function CourseEditionEditor({ cycle, onClose }) {
  const { roleBase } = useActiveRole();
  const { permissionCodes } = useMyPermissions();
  const canAssignPreceptors = !!permissionCodes?.has('academicstructure.manage_preceptor_assignments');
  const canChangeInstructor = !!permissionCodes?.has('academicstructure.assign_section_instructor')
    && !!permissionCodes?.has('academicstructure.remove_section_instructor');
  const sectionsQuery = useCicloSecciones(cycle.id);
  const occupancy = useCycleOccupancy(cycle.id);
  const classrooms = useClassrooms();
  const instructors = useInstructores();
  const preceptors = usePreceptors();
  const course = useCourse(cycle.courseId);
  const sections = sectionsQuery.data ?? [];
  const assignmentQueries = useSectionInstructorAssignments(sections.map((section) => section.id));
  const apply = useApplyEditionChanges();

  const [overrides, setOverrides] = useState({});
  const [sectionDrafts, setSectionDrafts] = useState({});
  const [preceptorIds, setPreceptorIds] = useState(null);
  const [step, setStep] = useState(null);
  const [failure, setFailure] = useState(null);

  const queries = [sectionsQuery, occupancy, classrooms, instructors, course, ...assignmentQueries];
  const failed = queries.find((query) => query.isError);
  const title = `Editar comisión ${editionCode(cycle)}`;
  const closeButton = <Button variant="outline" className="min-h-11 w-fit" onClick={onClose}>Salir de la edición</Button>;

  if (failed) {
    return (
      <FichaCard title={title}>
        <LoadErrorState error={failed.error} onRetry={() => queries.forEach((query) => query.isError && query.refetch())} resource="la comisión" />
        {closeButton}
      </FichaCard>
    );
  }
  if (queries.some((query) => query.isLoading)) return <Skeleton className="h-[320px] w-full rounded-control" />;

  const values = { ...currentEditionValues(cycle), ...overrides };
  const enrolled = Math.max(0, ...(occupancy.data?.sections ?? []).map((section) => section.enrolled));
  const assignments = Object.fromEntries(sections.map((section, index) => [section.id, assignmentQueries[index]?.data ?? []]));
  const lookups = {
    assignments,
    classrooms: byId(classrooms.data, (room) => room.name),
    instructors: byId(instructors.data, (instructor) => instructor.name),
    preceptors: byId(preceptors.data, (person) => `${person.nombre} ${person.apellido}`),
  };
  const { rows, steps } = buildEditionChanges({ cycle, values, sections, sectionDrafts, preceptorIds, lookups });
  const invalid = validateEditionChanges(values, enrolled, Object.fromEntries(
    Object.entries(sectionDrafts).filter(([, draft]) => draft.slots).map(([id, draft]) => [id, draft.slots]),
  ));
  const assignedPreceptorIds = [...new Set(sections.flatMap((s) => (s.preceptors ?? []).map((p) => p.personId)))];
  const datesLocked = needsDirectionForDates(cycle, permissionCodes);
  const editsSchedule = EDITABLE_SCHEDULE_STATUSES.includes(cycle.status);

  function reset() {
    setOverrides({});
    setSectionDrafts({});
    setPreceptorIds(null);
    setStep(null);
    setFailure(null);
  }

  async function applyChanges() {
    setFailure(null);
    try {
      await apply.mutateAsync(steps);
      toast.success('Cambios aplicados');
      onClose();
    } catch (error) {
      setFailure({ title: 'No pudimos aplicar todos los cambios', message: describeError(error).message });
    }
  }

  if (step) {
    return (
      <FichaReview
        ficha={{ step, setStep: (next) => { setFailure(null); setStep(next); } }}
        rows={rows}
        consequence="Los datos nuevos quedan vigentes al aplicar."
        failure={failure}
        applying={apply.isPending}
        onApply={applyChanges}
      />
    );
  }

  return (
    <div className="flex flex-col gap-4">
      <FichaCard title={title}>
        {hasEditionStarted(cycle) && <Notice tone="warning">La comisión ya empezó: el inicio no se puede cambiar.</Notice>}
        {datesLocked && <Notice tone="info">Solo Dirección puede cambiar las fechas de una comisión aprobada.</Notice>}
        <CourseEditionFields
          values={values}
          course={{}}
          lockedReasons={lockedDateReasons(cycle, datesLocked)}
          minCapacity={Math.max(1, enrolled)}
          onChange={(field, value) => setOverrides((current) => ({ ...current, [field]: value }))}
        >
          <LockedField label="Período académico" value={cycle.termName} reason="El período se elige al abrir la comisión." />
          <LockedField label="Nombre de la comisión" value={[...new Set(sections.map((section) => section.name))].join(', ')} reason="El nombre se define al abrir la comisión." />
          <LockedField label="Cuota mensual" value={coursePriceText(course.data)} reason={COURSE_PRICE_REASON} />
        </CourseEditionFields>
        <p className="text-size-12 text-ink-faint">{`El cupo no puede ser menor que los ${enrolled} inscriptos.`}</p>
        {canAssignPreceptors ? (
          <PreceptorMultiSelect label="Preceptores" value={preceptorIds ?? assignedPreceptorIds} onChange={setPreceptorIds} />
        ) : (
          <p className="text-size-13 text-ink">
            {`Preceptores: ${[...new Set(sections.flatMap((s) => (s.preceptors ?? []).map((p) => p.personName)))].join(', ') || 'Sin preceptor'}`}
          </p>
        )}
      </FichaCard>
      <FichaCard title="Docentes, aulas y horarios">
        {sections.map((section) => (
          <CourseEditionSectionFields
            key={section.id}
            section={section}
            cycle={cycle}
            draft={sectionDrafts[section.id] ?? {}}
            assignments={assignments[section.id]}
            instructors={instructors.data ?? []}
            classrooms={classrooms.data ?? []}
            canChangeInstructor={canChangeInstructor}
            editsSchedule={editsSchedule}
            requestsSchedule={roleBase !== 'director'}
            onChange={(draft) => setSectionDrafts((current) => ({ ...current, [section.id]: draft }))}
          />
        ))}
      </FichaCard>
      {closeButton}
      <ChangesBar
        changeCount={rows.length}
        blockedReason={rows.length ? invalid : null}
        onDiscard={reset}
        onReview={invalid ? undefined : () => setStep('changes')}
      />
    </div>
  );
}
