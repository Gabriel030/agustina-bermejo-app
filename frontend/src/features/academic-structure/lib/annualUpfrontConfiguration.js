import { formatAmount, moneyValue } from '@/lib/utils';
import { TERMS_MAX_LENGTH, TERMS_MIN_LENGTH, isTermsTextValid } from '@/features/billing';
import { formatIso } from './billingConfigForm';

export const ANNUAL_UPFRONT_REASON_MIN_LENGTH = 10;

export function toPercent(text) {
  return Number(String(text).trim().replace(',', '.'));
}

export function annualBaselineOf({ definitions, versions, programId }) {
  const definition = (definitions ?? []).find(
    (candidate) => Number(candidate.programId) === Number(programId) && candidate.status === 'ACTIVE',
  );
  if (!definition) return null;
  const effective = (versions ?? []).find((version) => version.status === 'EFFECTIVE');
  return {
    definition,
    enabled: true,
    percent: String(definition.calculation?.ratePercent ?? ''),
    deadline: effective?.values?.requestDeadline ?? '',
    paymentDeadlineHours: effective?.values?.paymentDeadlineHours ?? null,
  };
}

export function toAnnualForm(baseline) {
  return { enabled: baseline.enabled, percent: baseline.percent, deadline: baseline.deadline };
}

export function percentChanged(baseline, form) {
  return form.enabled && toPercent(form.percent) !== toPercent(baseline.percent);
}

export function deadlineChanged(baseline, form) {
  return form.enabled && form.deadline !== baseline.deadline;
}

export function annualReasonRequired(baseline, form) {
  return form.enabled !== baseline.enabled || percentChanged(baseline, form);
}

export function annualFieldErrors(form) {
  if (!form.enabled) return {};
  const percent = toPercent(form.percent);
  const errors = {};
  if (form.percent === '' || Number.isNaN(percent)) errors.percent = 'Ingresá un porcentaje.';
  else if (percent < 1 || percent > 100) errors.percent = 'El porcentaje va de 1 a 100.';
  if (!form.deadline) errors.deadline = 'Elegí una fecha con formato dd/mm/aaaa.';
  return errors;
}

export function annualTermsTextOf(form) {
  return (form.termsText ?? '').trim();
}

export function annualTermsPublishes({ baseline, form }) {
  return percentChanged(baseline, form) && annualTermsTextOf(form) !== '';
}

export function annualTermsErrorOf({ baseline, form }) {
  if (!percentChanged(baseline, form) || annualTermsTextOf(form) === '') return undefined;
  if (!isTermsTextValid(annualTermsTextOf(form))) return `Los términos nuevos van de ${TERMS_MIN_LENGTH} a ${TERMS_MAX_LENGTH} caracteres.`;
  return undefined;
}

function changeRow(key, label, today, next) {
  return { key: `annual-${key}`, label, today, next, difference: 'Cambia' };
}

function activeLabel(enabled) {
  return enabled ? 'Activado' : 'Desactivado';
}

function deadlineLabel(isoDate) {
  return isoDate ? formatIso(isoDate) : '—';
}

export function annualChangeRowsOf(baseline, form) {
  const rows = [];
  if (form.enabled !== baseline.enabled) rows.push(changeRow('enabled', 'Pago anual', activeLabel(baseline.enabled), activeLabel(form.enabled)));
  if (deadlineChanged(baseline, form)) {
    rows.push(changeRow('deadline', 'Fecha límite de pedido', deadlineLabel(baseline.deadline), deadlineLabel(form.deadline)));
  }
  if (percentChanged(baseline, form)) {
    rows.push(changeRow('percent', 'Descuento', `${toPercent(baseline.percent)} %`, `${toPercent(form.percent)} %`));
  }
  return rows;
}

export function annualTimelineOf({ baseline, form, today }) {
  const events = [];
  const reasonRequired = annualReasonRequired(baseline, form);
  if (reasonRequired) {
    events.push({ key: 'close', date: today, label: `Se cierra la definición actual del pago anual (${toPercent(baseline.percent)} %).` });
    events.push(
      form.enabled
        ? { key: 'open', date: today, label: `Rige la nueva definición con ${toPercent(form.percent)} %.` }
        : { key: 'stop', date: today, label: 'El pago anual deja de ofrecerse a los alumnos.' },
    );
  }
  if (annualTermsPublishes({ baseline, form })) {
    events.push({ key: 'terms', date: today, label: 'Se publica una versión nueva de los términos. Quien aceptó la anterior y todavía no pidió el pago anual tendrá que aceptar la nueva.' });
  }
  if (reasonRequired || deadlineChanged(baseline, form)) {
    events.push({ key: 'deadline', date: form.deadline, label: 'Último día para pedir el pago anual.' });
  }
  return events;
}

export function annualExampleOf({ listPrice, percent }) {
  const { listAmount, installmentCount } = listPrice;
  const currency = listAmount.currency;
  const installmentValue = moneyValue(listAmount);
  const yearList = installmentValue * installmentCount;
  const yearWithDiscount = yearList * (1 - percent / 100);
  const saving = yearList - yearWithDiscount;
  return {
    installmentCount,
    installment: formatAmount(installmentValue, currency),
    yearList: formatAmount(yearList, currency),
    yearWithDiscount: formatAmount(yearWithDiscount, currency),
    saving: formatAmount(saving, currency),
    savingPerInstallment: formatAmount(saving / installmentCount, currency),
  };
}

export function settingsChangePayloadOf({ baseline, form, reason, today }) {
  return {
    changeReason: reason,
    effectiveFrom: today,
    values: { requestDeadline: form.deadline, paymentDeadlineHours: baseline.paymentDeadlineHours },
  };
}

export function termsPayloadOf({ baseline, form }) {
  return annualTermsPublishes({ baseline, form }) ? { termsText: annualTermsTextOf(form) } : {};
}

export function replacementPayloadOf({ baseline, form, today }) {
  const { definition } = baseline;
  return {
    name: definition.name,
    discountType: 'ANNUAL_UPFRONT',
    applicableInvoiceType: 'ANNUAL_UPFRONT',
    calculation: { type: 'PROPORTIONAL', ratePercent: toPercent(form.percent) },
    installmentsTotal: null,
    availableFrom: today,
    availableUntil: definition.availableUntil ?? null,
    priority: definition.priority,
    programId: definition.programId,
    programCohortId: null,
    courseId: null,
    enrollmentWindowFrom: null,
    enrollmentWindowTo: null,
    quota: null,
    ...(definition.capPerInvoice ? { capPerInvoice: definition.capPerInvoice } : {}),
  };
}
