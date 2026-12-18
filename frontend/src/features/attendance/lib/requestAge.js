export const DELAYED_REQUEST_DAYS = 3;

const MS_PER_DAY = 24 * 60 * 60 * 1000;

function toLocalDay(isoValue) {
  const [year, month, day] = String(isoValue).slice(0, 10).split('-').map(Number);
  return new Date(year, month - 1, day);
}

export function requestAge(isoValue, now = new Date()) {
  if (!isoValue) return null;
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  const days = Math.max(0, Math.round((today - toLocalDay(isoValue)) / MS_PER_DAY));
  let label = `Hace ${days} días`;
  if (days === 0) label = 'Hoy';
  else if (days === 1) label = 'Ayer';
  return { days, label, delayed: days > DELAYED_REQUEST_DAYS };
}
