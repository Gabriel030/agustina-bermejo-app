import { GlassCard } from '@/components/GlassCard';
import { PlanVersionActions } from '@/features/academic-structure/components/plan-versions/PlanVersionActions';
import { PlanVersionStatusCell } from '@/features/academic-structure/components/plan-versions/PlanVersionStatusCell';
import { describeGraduationDeadline, describeValidity } from '@/features/academic-structure/lib/curriculumPlans';

export function PlanVersionCards({ plans, subjectCounts, today, actions }) {
  return (
    <ul className="flex flex-col gap-3">
      {plans.map((plan) => {
        const count = subjectCounts.get(plan.id);
        return (
          <li key={plan.id}>
            <GlassCard className="flex flex-col gap-3 p-4">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <span className="block font-semibold text-ink">{plan.name}</span>
                  <span className="text-size-12 text-ink-faint">v{plan.versionNumber}</span>
                </div>
                <PlanVersionStatusCell plan={plan} today={today} />
              </div>
              <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-size-13">
                <dt className="text-ink-faint">Vigencia</dt>
                <dd className="tabular-nums text-ink">{describeValidity(plan)}</dd>
                <dt className="text-ink-faint">Límite de egreso</dt>
                <dd className="tabular-nums text-ink">{describeGraduationDeadline(plan)}</dd>
                <dt className="text-ink-faint">Materias</dt>
                <dd className="tabular-nums text-ink">{count ?? '—'}</dd>
              </dl>
              <div className="flex flex-col gap-2">
                <PlanVersionActions plan={plan} subjectCount={count} stacked {...actions} />
              </div>
            </GlassCard>
          </li>
        );
      })}
    </ul>
  );
}
