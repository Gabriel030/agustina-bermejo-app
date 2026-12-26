const NUMERIC_FIELDS = ['curricularYear', 'credits', 'sortOrder'];

export const TERM_OPTIONS = [
  { value: '', label: 'Sin especificar' },
  { value: 'FIRST', label: '1.° cuatrimestre' },
  { value: 'SECOND', label: '2.° cuatrimestre' },
  { value: 'ANNUAL', label: 'Anual' },
];

function asText(value) {
  return value == null ? '' : String(value);
}

export function subjectFormOf(programSubject) {
  return {
    curricularYear: asText(programSubject.curricularYear),
    curricularTerm: asText(programSubject.curricularTerm),
    credits: asText(programSubject.credits),
    sortOrder: asText(programSubject.sortOrder),
    electiveGroupId: asText(programSubject.electiveGroupId),
  };
}

export function changedSubjectBody(programSubject, form) {
  const original = subjectFormOf(programSubject);
  const body = {};
  Object.keys(form)
    .filter((field) => form[field] !== '' && form[field] !== original[field])
    .forEach((field) => {
      body[field] = NUMERIC_FIELDS.includes(field) || field === 'electiveGroupId' ? Number(form[field]) : form[field];
    });
  return body;
}

export function hasSubjectChanges(programSubject, form) {
  return Object.keys(changedSubjectBody(programSubject, form)).length > 0;
}

function isWholeNumber(text) {
  return /^\d+$/.test(text);
}

export function validateSubjectForm({ programSubject, form, totalYears, usesCredits }) {
  const errors = {};
  const hasYear = programSubject.category !== 'ADDITIONAL_MANDATORY';
  if (hasYear && form.curricularYear !== '') {
    const year = Number(form.curricularYear);
    if (!isWholeNumber(form.curricularYear) || year < 1 || (totalYears && year > totalYears)) {
      errors.curricularYear = `El año tiene que estar entre 1 y ${totalYears ?? 'la duración de la carrera'}.`;
    }
  }
  if (usesCredits && form.credits !== '' && !isWholeNumber(form.credits)) {
    errors.credits = 'Ingresá un número de créditos válido.';
  }
  if (form.sortOrder !== '' && !isWholeNumber(form.sortOrder)) {
    errors.sortOrder = 'Ingresá un número entero.';
  }
  return errors;
}

export function describeEnrolledStudentsNotice(count) {
  return `Este plan tiene ${count} ${count === 1 ? 'alumno matriculado' : 'alumnos matriculados'}.`;
}
