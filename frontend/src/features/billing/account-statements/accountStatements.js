import { formatMoney } from '@/lib/billing';

export const STANDING_CONFIG = {
  BLOCKED: { label: 'Bloqueado por deuda', tone: 'danger' },
  OVERDUE: { label: 'Con cuota vencida', tone: 'warning' },
  UP_TO_DATE: { label: 'Al día', tone: 'success' },
};

export const SEGMENTS = [
  { id: 'todos', label: 'Todos', status: undefined, countKey: 'all' },
  { id: 'bloqueados', label: 'Bloqueados', status: 'BLOCKED', countKey: 'blocked' },
  { id: 'con-cuota-vencida', label: 'Con cuota vencida', status: 'OVERDUE', countKey: 'overdue' },
  { id: 'al-dia', label: 'Al día', status: 'UP_TO_DATE', countKey: 'upToDate' },
];

export const SORT_BY_COLUMN = {
  student: 'STUDENT',
  career: 'CAREER',
  overdueInstallments: 'OVERDUE_INSTALLMENTS',
  debt: 'DEBT',
  lastPayment: 'LAST_PAYMENT',
  standing: 'STANDING',
};

export function segmentOf(id) {
  return SEGMENTS.find((segment) => segment.id === id) ?? SEGMENTS[0];
}

export function sortParamsOf(sorting) {
  const current = sorting[0];
  if (!current) return {};
  return { sortBy: SORT_BY_COLUMN[current.id], sortDir: current.desc ? 'DESC' : 'ASC' };
}

export function formatMoneyList(moneys) {
  const list = moneys ?? [];
  const nonZero = list.filter((money) => Number(money.amount) > 0);
  const shown = nonZero.length > 0 ? nonZero : list.slice(0, 1);
  return shown.map(formatMoney).join(' · ') || '-';
}

export function pluralize(count, singular, plural) {
  return `${count} ${count === 1 ? singular : plural}`;
}

export function monthLongName(month) {
  const [year, number] = month.split('-').map(Number);
  return new Intl.DateTimeFormat('es-AR', { month: 'long' }).format(new Date(year, number - 1, 1));
}
