import { Calculator } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { useGradeProjection } from '@/features/evaluation/hooks/useStudentExams';
import { evaluationName, formatScore, unreachableMessage } from '@/features/evaluation/lib/gradeProjection';

const GOAL_TITLE = {
  PROMOTION: 'Para promocionar',
  REGULARITY: 'Para quedar regular (vas a final)',
  APPROVAL: 'Para aprobar (sin final)',
};

function GoalRequirements({ goal, courseworkCount }) {
  return (
    <div>
      <h3 className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">{GOAL_TITLE[goal.kind]}</h3>
      <ul className="mt-1 flex flex-col gap-0.5 text-size-14 text-ink">
        {goal.requirements.map((requirement) => (
          <li key={`${requirement.kind}-${requirement.sequence}`}>
            Al menos <b className="tabular-nums">{formatScore(requirement.minimumScore)}</b> en el{' '}
            {evaluationName(requirement, courseworkCount)}
          </li>
        ))}
      </ul>
    </div>
  );
}

function Projection({ projection }) {
  const { goals, courseworkCount } = projection;
  const passing = goals.find((goal) => goal.kind !== 'PROMOTION');
  const unreachable = passing?.reachable ? goals.find((goal) => !goal.reachable) : passing;
  const reachable = passing?.reachable ? goals.filter((goal) => goal.reachable) : [];

  return (
    <>
      {unreachable && (
        <Notice tone={unreachable.kind === 'PROMOTION' ? 'warning' : 'danger'}>
          {unreachableMessage(unreachable, courseworkCount)}
        </Notice>
      )}
      {reachable.length > 0 && (
        <div className={cn('grid grid-cols-1 gap-4', reachable.length > 1 && 'sm:grid-cols-2')}>
          {reachable.map((goal) => (
            <GoalRequirements key={goal.kind} goal={goal} courseworkCount={courseworkCount} />
          ))}
        </div>
      )}
      <p className="text-size-12 text-ink-faint">
        Orientación según las reglas de tu comisión, sin contar recuperatorios. También depende de la asistencia.
      </p>
    </>
  );
}

export function GradeProjectionCard({ sectionEnrollmentId }) {
  const { data, isLoading, isError, refetch } = useGradeProjection(sectionEnrollmentId);

  if (data?.state === 'NOT_APPLICABLE') return null;

  return (
    <Card className="flex flex-col gap-4 p-5" aria-label="Cómo voy" role="region">
      <h2 className="flex items-center gap-2 font-heading text-size-15 font-semibold text-ink">
        <Calculator className="h-4 w-4 text-primary" aria-hidden="true" />
        Cómo voy
      </h2>
      {isLoading ? (
        <div role="status" aria-busy="true">
          <span className="sr-only">Calculando cómo vas</span>
          <Skeleton className="h-16" />
        </div>
      ) : isError ? (
        <Notice tone="danger" role="alert" className="flex flex-wrap items-center justify-between gap-2">
          No pudimos calcular cómo vas.
          <Button variant="outline" className="min-h-11 md:min-h-0" onClick={() => refetch()}>
            Reintentar
          </Button>
        </Notice>
      ) : data?.state === 'PROJECTED' ? (
        <Projection projection={data} />
      ) : (
        <EmptyState
          title="Todavía no se puede calcular"
          description="Falta cargar alguna nota, o las reglas de la comisión no permiten proyectar."
        />
      )}
    </Card>
  );
}
