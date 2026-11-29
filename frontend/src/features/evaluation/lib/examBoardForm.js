import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { TERM_TYPE_LABELS } from '@/features/academic-structure';

export const SUBJECT_KIND = { SUBJECT: 'subject', COURSE_SUBJECT: 'courseSubject' };

export const SUBJECT_KIND_LABEL = {
  [SUBJECT_KIND.SUBJECT]: 'Materia',
  [SUBJECT_KIND.COURSE_SUBJECT]: 'Materia de comisión',
};

export const INITIAL_EXAM_BOARD_FORM = {
  kind: SUBJECT_KIND.SUBJECT,
  subjectId: '',
  courseSubjectId: '',
  termId: '',
  examDate: '',
  classroom: '',
  registrationStart: '',
  registrationEnd: '',
  tribunalInstructorIds: [],
};

const CREATOR_ROLES = ['preceptor', 'administrativo', 'subdirector', 'director'];

export function canCreateExamBoard(role) {
  return CREATOR_ROLES.includes(role);
}

function withSeconds(value) {
  return value.length === 16 ? `${value}:00` : value;
}

function toLocalInputValue(date) {
  const pad = (number) => String(number).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function validateExamBoardForm(values, now = new Date()) {
  const errors = {};
  const warnings = {};
  const isCourseSubject = values.kind === SUBJECT_KIND.COURSE_SUBJECT;

  if (isCourseSubject && !values.courseSubjectId) errors.courseSubjectId = 'Elegí la materia de comisión.';
  if (!isCourseSubject && !values.subjectId) errors.subjectId = 'Elegí la materia.';
  if (!values.termId) errors.termId = 'Elegí el período.';

  if (!values.examDate) {
    errors.examDate = 'Indicá la fecha y la hora del examen.';
  } else if (values.examDate < toLocalInputValue(now)) {
    errors.examDate = 'La fecha del examen ya pasó.';
  } else {
    const weekday = new Date(values.examDate).getDay();
    if (weekday === 0 || weekday === 6) warnings.examDate = 'La fecha cae en fin de semana. Podés seguir si es a propósito.';
  }

  if (values.registrationStart && values.registrationEnd && values.registrationEnd < values.registrationStart) {
    errors.registrationEnd = 'La inscripción no puede cerrar antes de abrir.';
  } else if (values.registrationEnd && values.examDate && values.registrationEnd > values.examDate) {
    errors.registrationEnd = 'La inscripción no puede cerrar después del examen.';
  }

  return { errors, warnings };
}

export function examBoardPayload(values) {
  const isCourseSubject = values.kind === SUBJECT_KIND.COURSE_SUBJECT;
  return {
    subjectId: isCourseSubject ? null : Number(values.subjectId),
    courseSubjectId: isCourseSubject ? Number(values.courseSubjectId) : null,
    termId: Number(values.termId),
    examDate: withSeconds(values.examDate),
    registrationStart: values.registrationStart ? withSeconds(values.registrationStart) : null,
    registrationEnd: values.registrationEnd ? withSeconds(values.registrationEnd) : null,
    classroom: values.classroom.trim() || null,
    tribunalInstructorIds: values.tribunalInstructorIds,
  };
}

export function termOptionLabel(term) {
  return `${term.year} · ${TERM_TYPE_LABELS[term.type] ?? term.type}`;
}

export function formatExamBoardDateTime(value) {
  if (!value) return '—';
  return new Date(value).toLocaleString('es-AR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

function labelOf(options, value) {
  return options.find((option) => String(option.value) === String(value))?.label ?? '—';
}

export function examBoardSummaryRows(values, { subjectOptions, courseSubjectOptions, termOptions, instructorOptions }) {
  const isCourseSubject = values.kind === SUBJECT_KIND.COURSE_SUBJECT;
  const registration =
    values.registrationStart || values.registrationEnd
      ? `${formatExamBoardDateTime(values.registrationStart)} a ${formatExamBoardDateTime(values.registrationEnd)}`
      : 'Sin ventana de inscripción';
  const tribunal = values.tribunalInstructorIds.length
    ? values.tribunalInstructorIds.map((id) => labelOf(instructorOptions, id)).join(', ')
    : 'Sin tribunal asignado';
  return [
    { key: 'kind', label: 'Tipo', value: SUBJECT_KIND_LABEL[values.kind] },
    {
      key: 'subject',
      label: 'Materia',
      value: isCourseSubject ? labelOf(courseSubjectOptions, values.courseSubjectId) : labelOf(subjectOptions, values.subjectId),
    },
    { key: 'term', label: 'Período', value: labelOf(termOptions, values.termId) },
    { key: 'examDate', label: 'Fecha y hora', value: formatExamBoardDateTime(values.examDate) },
    { key: 'classroom', label: 'Aula', value: values.classroom.trim() || 'Sin aula' },
    { key: 'registration', label: 'Inscripción', value: registration },
    { key: 'tribunal', label: 'Tribunal', value: tribunal },
  ];
}

export function examBoardCreationErrorMessage(error) {
  return DOMAIN_ERROR_MESSAGES[error?.code] ?? error?.message ?? 'No pudimos crear la mesa. Probá de nuevo.';
}

export function examBoardFieldAria(id, { error, warning, hint }) {
  const describedBy = [error && `${id}-error`, !error && warning && `${id}-warning`, hint && `${id}-hint`].filter(Boolean).join(' ');
  return {
    id,
    'aria-invalid': error ? 'true' : undefined,
    'aria-describedby': describedBy || undefined,
  };
}
