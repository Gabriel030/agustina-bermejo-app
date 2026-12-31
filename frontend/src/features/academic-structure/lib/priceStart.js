import { formatDate, formatMoney, todayIsoDate } from '@/lib/billing';

export function tomorrowIsoDate() {
  const date = new Date(`${todayIsoDate()}T00:00:00`);
  date.setDate(date.getDate() + 1);
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

export function priceStartError(value) {
  if (!value) return 'Elegí desde cuándo rige el precio.';
  if (value < tomorrowIsoDate()) return 'La fecha tiene que ser posterior a hoy.';
  return null;
}

export function priceStartHint(value) {
  if (priceStartError(value)) return 'El director tiene que aprobar el precio antes de esta fecha; si no, vence.';
  return `El director tiene que aprobarlo antes del ${formatDate(value)}; si no, vence.`;
}

function amountLabel(label, amount) {
  return `${label} ${amount ? formatMoney({ amount, currency: 'ARS' }) : 'sin cargar'}`;
}

export function priceSummary({ price, enrollmentFee, approvalRequired, effectiveFrom }) {
  const fees = enrollmentFee === undefined
    ? amountLabel('Cuota', price)
    : `${amountLabel('Cuota', price)} y ${amountLabel('matrícula', enrollmentFee).toLowerCase()}`;
  const plural = enrollmentFee !== undefined;
  if (!approvalRequired) return `${fees} · ${plural ? 'vigentes' : 'vigente'} desde hoy`;
  const since = effectiveFrom ? `${plural ? 'rigen' : 'rige'} desde el ${formatDate(effectiveFrom)} · ` : '';
  return `${fees} · ${since}${plural ? 'requieren' : 'requiere'} aprobación`;
}

export function isAwaitingPrice(price) {
  return price?.status === 'PENDING_APPROVAL' || price?.status === 'SCHEDULED';
}
