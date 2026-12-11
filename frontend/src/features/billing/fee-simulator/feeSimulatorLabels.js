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
  NO_PRICE: { label: 'Sin precio vigente', tone: 'warning' },
};

export const PLANNING_DECISION_LABELS = {
  ALREADY_ISSUED: 'La cuota de este período ya fue emitida.',
  FEE_CANCELLED: 'La matrícula de este período fue cancelada.',
  ADVANCE_FEE_EXPIRED: 'La matrícula adelantada de este período venció.',
  NOT_ACTIVE: 'La inscripción no está activa.',
  PAUSED_NOT_BILLED: 'La inscripción está en pausa académica y no se factura.',
  SUSPENDED_OR_WITHDRAWN: 'La inscripción está suspendida o dada de baja por falta de pago.',
  NO_PAYMENT_PLAN: 'El alumno no eligió un plan de pago.',
  PLAN_NOT_MONTHLY: 'El plan de pago vigente no es mensual.',
  PLAN_COMPLETED: 'El plan de estudios está completo.',
  BEFORE_ENTRY: 'La cursada del alumno empieza después del período elegido.',
  OUTSIDE_TERM: 'El período queda fuera de la cursada.',
  YEAR_NOT_CONFIGURED: 'La carrera no tiene un año lectivo configurado para este período.',
  BETWEEN_YEARS: 'El período queda entre dos años lectivos.',
  INSTALLMENT_CAP_REACHED: 'Ya se emitió la cantidad máxima de cuotas.',
  ANNUAL_UPFRONT_AWAITING_PAYMENT: 'La cuota está reservada por un pedido de pago anual que espera el pago.',
  ONLY_FINAL_EXAMS: 'El alumno solo debe finales.',
  NOT_REQUIRED_ONLY_FINAL_EXAMS: 'El alumno solo debe finales, no se exige matrícula.',
  NOT_REQUIRED_FOR_INACTIVE_OR_COMPLETED: 'No se exige matrícula a inscripciones inactivas o completadas.',
  NOT_REQUIRED_BEFORE_ENTRY: 'La matrícula es anterior al ingreso del alumno.',
  NOT_REQUIRED_SCOPE_NOT_BLOCKED: 'La matrícula impaga no bloquea este trámite.',
  NOT_REQUIRED_EXEMPTION_GRANTED: 'Hay una habilitación vigente para la matrícula.',
  ENROLLMENT_FEE_NOT_ISSUED: 'La matrícula todavía no fue emitida.',
  ENROLLMENT_FEE_NOT_PAID_FOR_TERM: 'La matrícula emitida no está paga.',
};

const SILENT_PLANNING_CODES = ['ELIGIBLE', 'CYCLE', 'ISSUE_INSTALLMENT', 'ISSUE_ENROLLMENT_FEE'];

export function planningReasonLabels(codes = []) {
  return [...new Set(codes.filter((code) => !SILENT_PLANNING_CODES.includes(code)))].map((code) => PLANNING_DECISION_LABELS[code] ?? 'No corresponde emitir un cargo en este período.');
}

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
