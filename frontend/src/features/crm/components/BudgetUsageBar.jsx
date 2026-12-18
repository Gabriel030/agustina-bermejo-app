import { formatMoneyTrimmed } from '@/lib/utils';
import { budgetUsage, BUDGET_CATEGORY_LABEL, USAGE_WARNING_PERCENT } from '@/features/crm/lib/budget';

export function BudgetUsageBar({ budget }) {
  const usage = budgetUsage(budget);
  const label = `${BUDGET_CATEGORY_LABEL[budget.category] ?? budget.category}: consumido ${formatMoneyTrimmed(budget.consumed)}, reservado ${formatMoneyTrimmed(budget.reserved)}, por excepción ${formatMoneyTrimmed(budget.exceeded)} de un tope de ${formatMoneyTrimmed(budget.limit)}`;
  return (
    <div className="flex min-w-36 flex-col gap-1">
      <div role="img" aria-label={label} className="flex h-2.5 min-w-20 overflow-hidden rounded-full bg-neutral-bg">
        <span className={`h-full ${usage.percent > USAGE_WARNING_PERCENT ? 'bg-warning' : 'bg-primary'}`} style={{ width: `${usage.consumedShare}%` }} />
        <span className="h-full bg-ink-faint" style={{ width: `${usage.reservedShare}%` }} />
        <span className="h-full bg-danger" style={{ width: `${usage.exceededShare}%` }} />
      </div>
      <span className={`text-size-12 font-semibold tabular-nums ${usage.percent > USAGE_WARNING_PERCENT ? 'text-warning-ink' : 'text-ink-soft'}`}>{usage.percent} % usado</span>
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
