export const PROMISE_STATE_LABEL = {
  NONE: 'Sin promesa',
  PENDING: 'Pendiente',
  BROKEN: 'Incumplida',
  FULFILLED: 'Cumplida',
};

export const PROMISE_STATE_TONE = {
  NONE: 'neutral',
  PENDING: 'accent',
  BROKEN: 'danger',
  FULFILLED: 'success',
};

export const LAST_CONTACT_LABEL = {
  NEVER: 'Sin contacto',
  UP_TO_3_DAYS: 'Últimos 3 días',
  FOUR_TO_7_DAYS: 'De 4 a 7 días',
  OVER_7_DAYS: 'Hace más de 7 días',
};

export const NEXT_TASK_LABEL = {
  OVERDUE: 'Vencida',
  TODAY: 'Hoy',
  UPCOMING: 'Próxima',
  NONE: 'Sin tarea',
};

export const DANGER_OVERDUE_DAYS = 60;

export const DEFAULT_COLLECTION_SORTING = [{ id: 'days', desc: true }];

export function overdueDaysTone(days) {
  return days > DANGER_OVERDUE_DAYS ? 'danger' : 'warning';
}

export function formatPromiseMoney(money) {
  return new Intl.NumberFormat('es-AR', {
    style: 'currency',
    currency: money.currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(money.amount));
}

export function promiseMoneyOf(value) {
  return { amount: Number(value).toFixed(2), currency: 'ARS' };
}

export function todayIso(now = new Date()) {
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}
