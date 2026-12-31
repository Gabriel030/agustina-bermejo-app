import { TERM_TYPE_LABELS } from './terms';

export const INTAKE_OPTIONS = [
  { value: 'FIRST', label: '1er semestre' },
  { value: 'SECOND', label: '2do semestre' },
];

export function termOptionLabel(term, terms) {
  const sharesYear = terms.some((other) => other.id !== term.id && other.year === term.year);
  return sharesYear ? `${term.year} — ${TERM_TYPE_LABELS[term.type] ?? term.description}` : String(term.year);
}

export function validateCohortForm(form, { billingMode }) {
  const errors = {};
  if (!form.sourceId) errors.sourceId = billingMode === 'OFF' ? 'Elegí el ciclo lectivo.' : 'Elegí el cobro.';
  if (!form.intake) errors.intake = 'Elegí el semestre de ingreso.';
  if (!form.admissionStart) errors.admissionStart = 'Indicá el inicio de admisión.';
  if (!form.admissionEnd) errors.admissionEnd = 'Indicá el fin de admisión.';
  else if (form.admissionStart && form.admissionEnd < form.admissionStart) errors.admissionEnd = 'No puede ser anterior al inicio de admisión.';
  if (!form.cursadaStart) errors.cursadaStart = 'Indicá el inicio de cursada.';
  else if (form.admissionStart && form.cursadaStart < form.admissionStart) errors.cursadaStart = 'No puede ser anterior al inicio de admisión.';
  if (billingMode !== 'OFF' && form.responsiblePreceptorIds.length === 0) errors.responsiblePreceptorIds = 'Elegí al menos un preceptor.';
  return errors;
}
