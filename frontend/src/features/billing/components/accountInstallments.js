import { invoiceDisplayStatus, invoiceTitle, isInvoicePayable } from '@/lib/billing';
import { moneyValue } from '@/lib/utils';

export function isLateFeeDebitNote(invoice) {
  return invoice.originInvoiceId != null;
}

export function installmentTitle(installment) {
  const { invoice } = installment;
  return isLateFeeDebitNote(invoice) ? `Nota de débito ${invoice.invoiceNumber}` : invoiceTitle(invoice);
}

function isUnpaid(invoice) {
  return isInvoicePayable(invoice) || invoice.paymentStatus === 'PAYMENT_UNDER_REVIEW';
}

function byDueDateThenId(a, b) {
  return (a.invoice.dueDate ?? '9999').localeCompare(b.invoice.dueDate ?? '9999') || a.invoice.id - b.invoice.id;
}

export function orderAccountInstallments(installments) {
  const unpaid = installments.filter((item) => isUnpaid(item.invoice)).sort(byDueDateThenId);
  const settled = installments.filter((item) => !isUnpaid(item.invoice)).sort((a, b) => byDueDateThenId(b, a));
  const ordered = [...unpaid, ...settled];
  const present = new Set(ordered.map((item) => item.invoice.id));
  const notesByOrigin = new Map();
  const roots = [];
  for (const item of ordered) {
    const origin = item.invoice.originInvoiceId;
    if (origin != null && present.has(origin)) notesByOrigin.set(origin, [...(notesByOrigin.get(origin) ?? []), item]);
    else roots.push(item);
  }
  return roots.flatMap((item) => [item, ...(notesByOrigin.get(item.invoice.id) ?? [])]);
}

export function nextPayableByCurrency(installments, receiptsByInvoice) {
  const next = new Map();
  const open = installments
    .filter(({ invoice }) => isInvoicePayable(invoice) && invoice.issuingReason !== 'PROGRAM_ADMISSION')
    .filter(({ invoice }) => invoiceDisplayStatus(invoice, receiptsByInvoice.get(invoice.id)) !== 'PAYMENT_UNDER_REVIEW')
    .sort(byDueDateThenId);
  for (const item of open) {
    if (!next.has(item.invoice.currency)) next.set(item.invoice.currency, item);
  }
  return next;
}

function sumOutstanding(installments) {
  const cents = new Map();
  for (const { invoice } of installments) {
    const amount = Math.round(moneyValue(invoice.outstandingAmount) * 100);
    cents.set(invoice.currency, (cents.get(invoice.currency) ?? 0) + amount);
  }
  return [...cents].map(([currency, total]) => ({ amount: (total / 100).toFixed(2), currency }));
}

export function accountTotals(installments, receiptsByInvoice) {
  const unpaid = installments.filter((item) => isUnpaid(item.invoice));
  const withStatus = (status) =>
    unpaid.filter(({ invoice }) => invoiceDisplayStatus(invoice, receiptsByInvoice.get(invoice.id)) === status);
  return {
    unpaid: sumOutstanding(unpaid),
    overdue: sumOutstanding(withStatus('OVERDUE')),
    underReview: sumOutstanding(withStatus('PAYMENT_UNDER_REVIEW')),
  };
}

export function isFullyCoveredByScholarship(invoice) {
  return moneyValue(invoice.totalAmount) === 0 && (invoice.lines ?? []).some((line) => line.discount?.discountSource === 'SCHOLARSHIP');
}
