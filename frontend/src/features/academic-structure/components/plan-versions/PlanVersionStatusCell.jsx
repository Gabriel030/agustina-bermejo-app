import { Lock } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';
import { formatDate } from '@/lib/billing';
import { derivePlanStatus, lockedLine } from '@/features/academic-structure/lib/curriculumPlans';

export function PlanVersionStatusCell({ plan, today }) {
  const status = derivePlanStatus(plan, today);
  const hint = status.key === 'CURRENT' && plan.validUntil ? `Vence el ${formatDate(plan.validUntil)}` : null;
  return (
    <div className="flex flex-col items-start gap-1">
      <StatusPill tone={status.tone}>{status.label}</StatusPill>
      {hint && <span className="text-size-12 text-ink-soft">{hint}</span>}
      {plan.status !== 'DRAFT' && plan.locked && (
        <span className="flex items-center gap-1 text-size-12 font-semibold text-ink-soft">
          <Lock className="size-3.5" aria-hidden="true" />
          {lockedLine(plan)}
        </span>
      )}
    </div>
  );
}
