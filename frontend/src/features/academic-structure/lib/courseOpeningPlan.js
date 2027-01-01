import { courseEditionBody, validateCourseEdition } from '@/features/academic-structure/lib/courseOpening';
import { formatSlot } from '@/features/academic-structure/lib/sectionScheduleRequest';
import { formatearFecha } from '@/lib/comisiones';
import { TEACHING_MODE_LABELS } from '@/lib/teachingMode';

const withSeconds = (slot) => ({ ...slot, startTime: `${slot.startTime}:00`, endTime: `${slot.endTime}:00` });
const isChosen = (draft) => !!draft?.instructorId || !!draft?.slots?.length;

function sectionProblem(subject, draft, capacity, classrooms) {
  if (!draft.instructorId) return `${subject.name}: elegí el docente titular.`;
  if (!draft.slots?.length) return `${subject.name}: agregá al menos un horario.`;
  for (const slot of draft.slots) {
    const room = classrooms.find((candidate) => candidate.id === slot.classroomId);
    if (!room || !slot.startTime || !slot.endTime || slot.endTime <= slot.startTime) {
      return `${subject.name}: cada horario necesita aula y una hora de fin posterior a la de inicio.`;
    }
    if (capacity > room.capacity) return `${subject.name}: el cupo supera la capacidad del aula (${room.capacity} lugares).`;
  }
  return null;
}

export function courseOpeningProblem({ values, course, subjects, drafts, classrooms }) {
  if (!values.termId) return 'Elegí el período académico.';
  if (!values.name.trim()) return 'Escribí el nombre de la comisión.';
  const capacity = Number(values.capacity ?? course.capacity);
  if (!(Number.isInteger(capacity) && capacity > 0)) return 'Cargá el cupo.';
  const invalid = validateCourseEdition(values, course);
  if (invalid) return invalid;
  const chosen = subjects.filter((subject) => isChosen(drafts[subject.id]));
  if (!chosen.length) return 'Cargá docente y horario en al menos una materia.';
  return chosen.map((subject) => sectionProblem(subject, drafts[subject.id], capacity, classrooms)).find(Boolean) ?? null;
}

export function courseOpeningRequest({ values, course, courseId, subjects, drafts, maxAbsencePercent }) {
  const capacity = Number(values.capacity ?? course.capacity);
  return {
    cycleBody: { termId: Number(values.termId), courseId: Number(courseId), ...courseEditionBody(values, course) },
    preceptorIds: values.preceptorIds ?? [],
    sections: subjects.filter((subject) => isChosen(drafts[subject.id])).map((subject) => ({
      instructorId: drafts[subject.id].instructorId,
      body: {
        courseSubjectId: subject.id,
        name: values.name.trim(),
        capacity,
        slots: drafts[subject.id].slots.map(withSeconds),
        ...(maxAbsencePercent !== null && { maxAbsencePercent }),
      },
    })),
  };
}

export function courseOpeningSummary({ values, course, subjects, drafts, lookups, termName, priceText }) {
  const dates = (from, to) => (values[from] || values[to] ? `${formatearFecha(values[from]) ?? '—'} al ${formatearFecha(values[to]) ?? '—'}` : 'Sin definir');
  const preceptors = (values.preceptorIds ?? []).map((id) => lookups.preceptors[id] ?? '—').join(', ');
  return [
    ['Período académico', termName],
    ['Comisión', values.name.trim()],
    ['Modalidad', TEACHING_MODE_LABELS[values.teachingMode ?? course.teachingMode] ?? '—'],
    ['Cupo', String(values.capacity ?? course.capacity)],
    ['Cursada', dates('startDate', 'endDate')],
    ['Inscripción', dates('registrationStart', 'registrationEnd')],
    ['Cuota mensual', priceText],
    ['Preceptores', preceptors || 'Sin preceptor'],
    ...subjects.filter((subject) => isChosen(drafts[subject.id])).map((subject) => [
      subject.name,
      [lookups.instructors[drafts[subject.id].instructorId], ...drafts[subject.id].slots.map((slot) => formatSlot(slot, lookups.classrooms[slot.classroomId]))].join(' · '),
    ]),
  ];
}
