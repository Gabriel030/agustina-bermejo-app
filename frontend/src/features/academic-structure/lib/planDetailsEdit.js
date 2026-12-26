function asText(value) {
  return value == null ? '' : String(value);
}

export function planFormOf(plan) {
  return {
    name: plan.name ?? '',
    validFrom: asText(plan.validFrom),
    graduationDeadline: asText(plan.graduationDeadline),
    totalYears: asText(plan.totalYears),
    totalHoursRequired: asText(plan.totalHoursRequired),
    totalCreditsRequired: asText(plan.totalCreditsRequired),
  };
}

function numberOrNull(text) {
  return text === '' ? null : Number(text);
}

export function planUpdateBody(form, usesCredits) {
  const body = {
    name: form.name.trim(),
    validFrom: form.validFrom,
    graduationDeadline: form.graduationDeadline || null,
    totalYears: numberOrNull(form.totalYears),
    totalHoursRequired: numberOrNull(form.totalHoursRequired),
  };
  if (usesCredits) body.totalCreditsRequired = numberOrNull(form.totalCreditsRequired);
  return body;
}

export function hasPlanChanges(plan, form) {
  const original = planFormOf(plan);
  return Object.keys(form).some((field) => form[field] !== original[field]);
}

function isWholeNumber(text) {
  return /^\d+$/.test(text);
}

export function validatePlanForm({ form, usesCredits }) {
  const errors = {};
  if (!form.name.trim()) errors.name = 'Indicá el nombre del plan.';
  if (!form.validFrom) errors.validFrom = 'Indicá desde cuándo rige.';
  if (!isWholeNumber(form.totalYears) || Number(form.totalYears) < 1) errors.totalYears = 'Ingresá la duración en años.';
  if (!isWholeNumber(form.totalHoursRequired)) errors.totalHoursRequired = 'Ingresá las horas totales.';
  if (usesCredits && !isWholeNumber(form.totalCreditsRequired)) errors.totalCreditsRequired = 'Ingresá los créditos totales.';
  if (form.graduationDeadline && form.graduationDeadline < form.validFrom) {
    errors.graduationDeadline = 'No puede ser anterior al inicio del plan.';
  }
  return errors;
}
