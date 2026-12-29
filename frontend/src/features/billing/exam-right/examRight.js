export const MAX_FREE_MONTHS = 120;

export function describeExamRight(values) {
  if (!values?.issuanceEnabled) return 'No se emite al inscribirse';
  if (values.freeMonths === 0) return 'Se cobra en cada inscripción';
  return `Sin costo durante ${values.freeMonths} ${values.freeMonths === 1 ? 'mes' : 'meses'}`;
}

export function freeMonthsError(draft) {
  const months = Number(draft.freeMonths);
  if (draft.freeMonths === '' || !Number.isInteger(months) || months < 0 || months > MAX_FREE_MONTHS) {
    return `Ingresá un número entero entre 0 y ${MAX_FREE_MONTHS}.`;
  }
  return null;
}
