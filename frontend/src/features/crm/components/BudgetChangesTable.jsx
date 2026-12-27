import { ChangesTable } from '@/components/ChangesTable';
import { formatAmount } from '@/lib/utils';
import { budgetChangeRows } from '@/features/crm/lib/offer';

function signed(difference) {
  if (difference === 0) return '—';
  return `${difference > 0 ? '+ ' : '− '}${formatAmount(Math.abs(difference), 'ARS')}`;
}

export function BudgetChangesTable({ offer, exception = false }) {
  const rows = budgetChangeRows(offer, { exception }).map((row) => ({
    key: row.key,
    label: row.label,
    today: formatAmount(row.today, 'ARS'),
    next: formatAmount(row.next, 'ARS'),
    difference: signed(row.next - row.today),
  }));
  return <ChangesTable rows={rows} />;
}
