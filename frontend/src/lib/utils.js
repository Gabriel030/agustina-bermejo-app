import { clsx } from "clsx";
import { extendTailwindMerge } from "tailwind-merge"

export const FONT_SIZE_TOKENS = [
  'size-10', 'size-10-5', 'size-11', 'size-12', 'size-12-5', 'size-13', 'size-13-5',
  'size-14', 'size-14-5', 'size-15', 'size-16', 'size-17', 'size-20', 'size-22', 'size-26', 'size-page-title', 'size-greeting',
];

const twMerge = extendTailwindMerge({
  extend: { classGroups: { 'font-size': [{ text: FONT_SIZE_TOKENS }] } },
});

export function cn(...inputs) {
  return twMerge(clsx(inputs));
}

// Formato "2 mar 2026" usado en las bandejas con fecha (Mis solicitudes,
// Detalle de solicitud) — sin librería de fechas nueva, Intl alcanza.
export function formatFecha(isoString) {
  if (!isoString) return '';
  const dateOnly = /^(\d{4})-(\d{2})-(\d{2})$/.exec(isoString);
  const date = dateOnly ? new Date(Number(dateOnly[1]), Number(dateOnly[2]) - 1, Number(dateOnly[3])) : new Date(isoString);
  return new Intl.DateTimeFormat('es-AR', { day: 'numeric', month: 'short', year: 'numeric' }).format(date);
}

export function formatAmount(value, currency) {
  const hasCents = Math.round(Math.abs(value) * 100) % 100 !== 0;
  return new Intl.NumberFormat('es-AR', {
    style: 'currency',
    currency,
    minimumFractionDigits: hasCents ? 2 : 0,
    maximumFractionDigits: hasCents ? 2 : 0,
  }).format(value);
}

export function formatMoney(money) {
  if (money == null) return '';
  return formatAmount(Number(money.amount), money.currency);
}

export function formatMoneyTrimmed(money) {
  if (money == null) return '';
  const amount = Number(money.amount);
  const fractionDigits = Math.round(amount * 100) % 100 === 0 ? 0 : 2;
  return new Intl.NumberFormat('es-AR', {
    style: 'currency',
    currency: money.currency,
    minimumFractionDigits: fractionDigits,
    maximumFractionDigits: fractionDigits,
  }).format(amount);
}

export function moneyValue(money) {
  return money == null ? 0 : Number(money.amount);
}
