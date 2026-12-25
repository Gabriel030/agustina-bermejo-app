import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { cn } from '@/lib/utils';

export function GradingRuleSimulatorRules({ rules, appliedRuleName }) {
  return (
    <Card className="flex flex-col gap-2 p-4">
      <div className="flex flex-col gap-1 pb-1">
        <h2 className="text-size-16 font-semibold text-ink">Reglas que se aplican</h2>
        <p className="text-size-13 text-ink-soft">Se evalúan en orden: gana la primera que se cumple.</p>
      </div>
      <ol className="flex flex-col">
        {rules.map((rule, index) => {
          const applied = rule.name === appliedRuleName;
          return (
            <li
              key={rule.name}
              aria-current={applied ? 'true' : undefined}
              className={cn('grid grid-cols-[1.75rem_1fr_auto] items-start gap-3 border-t border-border py-3 first:border-t-0', applied && 'rounded-control border-t-transparent bg-accent-soft px-3')}
            >
              <span className="flex size-6 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-semibold text-neutral-ink tabular-nums">
                {index + 1}
              </span>
              <div className="flex flex-col gap-0.5">
                <span className="font-semibold text-ink">{rule.name}</span>
                <span className="text-size-13 text-ink-soft">{rule.description}</span>
              </div>
              <StatusPill tone={rule.tone}>{rule.outcome}</StatusPill>
            </li>
          );
        })}
      </ol>
    </Card>
  );
}
