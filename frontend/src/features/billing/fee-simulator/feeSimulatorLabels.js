import { FEE_TYPE_LABELS, formatDate } from '@/lib/billing';
import { formatMoney, moneyValue } from '@/lib/utils';

const MONTH_NAMES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];

export const DISCOUNT_TYPE_LABELS = {
  SCHOLARSHIP: 'Beca',
  PROMOTION: 'Promoción',
  COHORT_PROMOTION: 'Promoción de cohorte',
  ANNUAL_UPFRONT: 'Pago anual',
  COHORT_ENTRY: 'Descuento de ingreso',
  INDIVIDUAL: 'Descuento individual',
};

export const DISCARD_REASON_LABELS = {
  DISCOUNT_OUTBID_BY_A_BETTER_ONE: 'Otro descuento es más favorable para esta cuota.',
  DISCOUNT_NOT_APPLICABLE_TO_INVOICE_TYPE: 'No corresponde a este tipo de cargo.',
  DISCOUNT_NOT_SELECTED: 'Se eligió otro descuento equivalente.',
};

export const CHARGE_OUTCOME_STATUS = {
  WOULD_BE_ISSUED: { label: 'Simulación · no se emite ni se cobra', tone: 'neutral' },
  ALREADY_ISSUED: { label: 'Este cargo ya está emitido', tone: 'warning' },
  REJECTED: { label: 'Cargo rechazado', tone: 'danger' },
};

export function discountTypeLabel(discountType) {
  return DISCOUNT_TYPE_LABELS[discountType] ?? discountType;
}

export function discardReasonLabel(discount) {
  return DISCARD_REASON_LABELS[discount.discardCode] ?? discount.discardReason;
}

export function feeTypeLabel(feeType) {
  return FEE_TYPE_LABELS[feeType] ?? feeType;
}

export function formatDiscountAmount(money) {
  const prefix = moneyValue(money) > 0 ? '− ' : '';
  return `${prefix}${formatMoney(money)}`;
}

function periodLongName(period) {
  const [year, month] = period.split('-');
  return `${MONTH_NAMES[Number(month) - 1]} ${year}`;
}

export function simulationTitle(period, studentName) {
  return [`Cargos de ${periodLongName(period)}`, studentName].filter(Boolean).join(' · ');
}

export function dueDateLabel(dueDate) {
  return dueDate ? `Vence el ${formatDate(dueDate)}` : '';
}
