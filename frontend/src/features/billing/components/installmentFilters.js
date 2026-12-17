import { invoiceDisplayStatus, invoiceSubtitle, invoiceTitle } from '@/lib/billing';

export const INSTALLMENT_FILTERS = [
  { key: 'all', label: 'Todas', statuses: null, emptyText: 'Todavía no tenés cuotas.' },
  { key: 'pending', label: 'Pendientes', statuses: ['PENDING', 'PAYMENT_UNDER_REVIEW'], emptyText: 'No tenés cuotas pendientes.' },
  { key: 'overdue', label: 'Vencidas', statuses: ['OVERDUE'], emptyText: 'No tenés cuotas vencidas.' },
  { key: 'paid', label: 'Pagadas', statuses: ['PAID'], emptyText: 'No tenés cuotas pagadas.' },
];

export const DEFAULT_INSTALLMENT_FILTER = 'all';

export function installmentFilterOf(key) {
  return INSTALLMENT_FILTERS.find((filter) => filter.key === key) ?? INSTALLMENT_FILTERS[0];
}

export function installmentDisplayStatus(installment, receiptsByInvoice) {
  return invoiceDisplayStatus(installment.invoice, receiptsByInvoice.get(installment.invoice.id));
}

export function installmentSubtitle(installment) {
  return [installment.productName, invoiceSubtitle(installment.invoice)].filter(Boolean).join(' · ');
}

export function matchesInstallmentSearch(installment, query) {
  const text = query.trim().toLowerCase();
  if (!text) return true;
  return `${invoiceTitle(installment.invoice)} ${installmentSubtitle(installment)}`.toLowerCase().includes(text);
}

export function matchesInstallmentFilter(installment, filter, receiptsByInvoice) {
  if (!filter.statuses) return true;
  return filter.statuses.includes(installmentDisplayStatus(installment, receiptsByInvoice));
}

export function countInstallmentsByFilter(installments, receiptsByInvoice) {
  return Object.fromEntries(
    INSTALLMENT_FILTERS.map((filter) => [
      filter.key,
      installments.filter((installment) => matchesInstallmentFilter(installment, filter, receiptsByInvoice)).length,
    ]),
  );
}

export function sortByDueDateDescending(installments) {
  return [...installments].sort((a, b) => {
    const dueA = a.invoice.dueDate;
    const dueB = b.invoice.dueDate;
    if (!dueA) return 1;
    if (!dueB) return -1;
    return dueB.localeCompare(dueA);
  });
}
