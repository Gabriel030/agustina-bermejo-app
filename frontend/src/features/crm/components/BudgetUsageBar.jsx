import { budgetUsage, BUDGET_CATEGORY_LABEL } from '@/features/crm/lib/budget';
import { formatMoney } from '@/lib/utils';

export function BudgetUsageBar({ budget }) {
  const usage = budgetUsage(budget);
  const label = `${BUDGET_CATEGORY_LABEL[budget.category] ?? budget.category}: consumido ${formatMoney(budget.consumed)}, reservado ${formatMoney(budget.reserved)}, por excepción ${formatMoney(budget.exceeded)} de un tope de ${formatMoney(budget.limit)}`;
  return (
    <div className="flex min-w-36 items-center gap-2">
      <div role="img" aria-label={label} className="flex h-2.5 min-w-20 flex-1 overflow-hidden rounded-full bg-neutral-bg">
        <span className="h-full bg-primary" style={{ width: `${usage.consumedShare}%` }} />
        <span className="h-full bg-ink-faint" style={{ width: `${usage.reservedShare}%` }} />
        <span className="h-full bg-danger" style={{ width: `${usage.exceededShare}%` }} />
      </div>
      <span className="w-10 text-right text-size-13 font-semibold tabular-nums text-ink">{usage.percent} %</span>
    </div>
  );
}

export function BudgetUsageLegend() {
  const items = [
    { key: 'consumed', label: 'Consumido', color: 'bg-primary' },
    { key: 'reserved', label: 'Reservado', color: 'bg-ink-faint' },
    { key: 'exceeded', label: 'Por excepción (fuera del tope)', color: 'bg-danger' },
  ];
  return (
    <ul className="flex flex-wrap gap-x-4 gap-y-1 text-size-12 text-ink-soft">
      {items.map((item) => (
        <li key={item.key} className="flex items-center gap-1.5">
          <span aria-hidden="true" className={`size-2.5 rounded-full ${item.color}`} />
          {item.label}
        </li>
      ))}
    </ul>
  );
}
