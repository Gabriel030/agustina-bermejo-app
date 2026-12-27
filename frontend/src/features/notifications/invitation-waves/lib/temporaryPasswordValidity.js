export const MIN_VALIDITY_DAYS = 1;
export const MAX_VALIDITY_DAYS = 30;

export function parseValidityDays(raw) {
  const text = String(raw ?? '').trim();
  if (!/^\d+$/.test(text)) return { error: 'Ingresá un número entero de días.' };
  const days = Number(text);
  if (days < MIN_VALIDITY_DAYS || days > MAX_VALIDITY_DAYS) {
    return { error: `La duración tiene que estar entre ${MIN_VALIDITY_DAYS} y ${MAX_VALIDITY_DAYS} días.` };
  }
  return { days };
}
