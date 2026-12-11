const PROGRAM_STATUS = {
  ENROLLED: { label: 'Cursando', tone: 'accent' },
  PAUSED: { label: 'En pausa', tone: 'warning' },
  COMPLETED: { label: 'Egresado', tone: 'success' },
  WITHDRAWN: { label: 'Baja', tone: 'neutral' },
};

const COURSE_STATUS = {
  ENROLLED: { label: 'Inscripto', tone: 'accent' },
  IN_PROGRESS: { label: 'Cursando', tone: 'accent' },
  REGULAR: { label: 'Alumno regular', tone: 'success' },
  APPROVED: { label: 'Aprobado', tone: 'success' },
  FAILED: { label: 'Desaprobado', tone: 'danger' },
  WITHDRAWN: { label: 'Baja', tone: 'neutral' },
  WAITLISTED: { label: 'En lista de espera', tone: 'warning' },
  APPROVAL_PENDING: { label: 'Falta aprobar', tone: 'warning' },
};

export const MAX_ENROLLMENT_CHIPS = 2;

export const STAFF_ROLE_LABEL = {
  DOCENTE: 'Docente',
  PRECEPTOR: 'Preceptor',
  ADMINISTRATIVO: 'Administrativo',
  SUBDIRECTOR: 'Subdirector',
  DIRECTOR: 'Director',
};

export function fullName(person) {
  return `${person.lastName}, ${person.firstName}`;
}

export function initialsOf(person) {
  return `${person.firstName?.[0] ?? ''}${person.lastName?.[0] ?? ''}`.toUpperCase();
}

export function enrollmentChip(enrollment, withdrawn) {
  const table = enrollment.kind === 'PROGRAM' ? PROGRAM_STATUS : COURSE_STATUS;
  const presentation = table[enrollment.status] ?? { label: enrollment.status, tone: 'neutral' };
  if (withdrawn) return { label: enrollment.name, tone: 'neutral' };
  return { label: `${enrollment.name} · ${presentation.label}`, tone: presentation.tone };
}

export function visibleChips(enrollments, withdrawn) {
  const chips = enrollments.map((enrollment) => enrollmentChip(enrollment, withdrawn));
  return { shown: chips.slice(0, MAX_ENROLLMENT_CHIPS), hidden: Math.max(chips.length - MAX_ENROLLMENT_CHIPS, 0) };
}

export function studentIdentifiers(student) {
  return [student.file ? `Legajo ${student.file}` : null, student.dni ? `DNI ${student.dni}` : null].filter(Boolean).join(' · ');
}

export function countLabel(count) {
  return count === 1 ? '1 resultado' : `${count} resultados`;
}

export function totalResults(data) {
  if (!data) return 0;
  return [data.students, data.prospects, data.staff].reduce((sum, group) => sum + (group?.items.length ?? 0), 0);
}
