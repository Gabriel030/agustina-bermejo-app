import { StatusPill } from '@/components/StatusPill';
import { formatMoney } from '@/lib/utils';
import {
  budgetNeedsAttention,
  budgetUsage,
  BUDGET_LINE_LABEL,
  USAGE_LEVEL_LABEL,
  USAGE_LEVEL_TONE,
} from '@/features/crm/lib/budget';

export function BudgetUsageBar({ budget }) {
  const usage = budgetUsage(budget);
  const attention = budgetNeedsAttention(budget);
  const label = `${BUDGET_LINE_LABEL[budget.line] ?? budget.line}: consumido ${formatMoney(budget.consumed)}, reservado ${formatMoney(budget.reserved)}, por excepción ${formatMoney(budget.exceeded)} de un tope de ${formatMoney(budget.limit)}`;
  return (
    <div className="flex min-w-36 flex-col items-start gap-1">
      <div role="img" aria-label={label} className="flex h-2.5 min-w-20 self-stretch overflow-hidden rounded-full bg-neutral-bg">
        <span className={`h-full ${attention ? 'bg-warning' : 'bg-primary'}`} style={{ width: `${usage.consumedShare}%` }} />
        <span className="h-full bg-ink-faint" style={{ width: `${usage.reservedShare}%` }} />
        <span className="h-full bg-danger" style={{ width: `${usage.exceededShare}%` }} />
      </div>
      <span className={`text-size-12 font-semibold tabular-nums ${attention ? 'text-warning-ink' : 'text-ink-soft'}`}>{usage.percent} % usado</span>
      {attention && <StatusPill tone={USAGE_LEVEL_TONE[budget.usageLevel]}>{USAGE_LEVEL_LABEL[budget.usageLevel]}</StatusPill>}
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
