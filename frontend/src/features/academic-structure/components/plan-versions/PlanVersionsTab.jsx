import { useState } from 'react';
import { Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { GlassCard } from '@/components/GlassCard';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { ActivatePlanVersionDialog } from '@/features/academic-structure/components/plan-versions/ActivatePlanVersionDialog';
import { CreatePlanVersionDialog } from '@/features/academic-structure/components/plan-versions/CreatePlanVersionDialog';
import { ExpirePlanVersionDialog } from '@/features/academic-structure/components/plan-versions/ExpirePlanVersionDialog';
import { PlanVersionCards } from '@/features/academic-structure/components/plan-versions/PlanVersionCards';
import { PlanVersionsHelpTip } from '@/features/academic-structure/components/plan-versions/PlanVersionsHelpTip';
import { PlanVersionsTable } from '@/features/academic-structure/components/plan-versions/PlanVersionsTable';
import { useCurriculumPlanSubjectCounts, useCurriculumPlans } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { currentPlanOf } from '@/features/academic-structure/lib/curriculumPlans';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { todayIsoDate } from '@/lib/billing';

export function PlanVersionsTab({ programId, onViewSubjects }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const { data, isLoading, isError, error, refetch } = useCurriculumPlans(programId);
  const [dialog, setDialog] = useState(null);
  const today = todayIsoDate();
  const plans = data ? [...data].sort((a, b) => b.versionNumber - a.versionNumber) : [];
  const subjectCounts = useCurriculumPlanSubjectCounts(plans);
  const closeDialog = () => setDialog(null);
  const refresh = () => {
    closeDialog();
    refetch();
  };
  const openCreate = (sourcePlan) =>
    setDialog({ kind: 'create', sourceId: sourcePlan?.id ?? currentPlanOf(plans, today)?.id ?? plans[0]?.id ?? null });
  const actions = {
    onActivate: (plan) => setDialog({ kind: 'activate', plan }),
    onExpire: (plan) => setDialog({ kind: 'expire', plan }),
    onViewSubjects: (plan) => onViewSubjects(plan.id),
    onCreateFrom: openCreate,
  };

  let body;
  if (isLoading) {
    body = (
      <GlassCard className="flex flex-col gap-3 p-4" role="status" aria-busy="true" aria-label="Cargando las versiones del plan">
        <Skeleton className="h-14 w-full" />
        <Skeleton className="h-14 w-full" />
        <Skeleton className="h-14 w-full" />
      </GlassCard>
    );
  } else if (isError && !data) {
    body = <LoadErrorState error={error} onRetry={refetch} resource="las versiones del plan" distinguishForbidden />;
  } else if (plans.length === 0) {
    body = (
      <GlassCard className="p-6">
        <EmptyState
          icon="📚"
          title="Esta carrera todavía no tiene versiones"
          description="Creá la primera versión del plan para poder cargar materias."
          action={
            <Button type="button" variant="primary" className="min-h-11 md:min-h-8" onClick={() => openCreate(null)}>
              <Plus className="mr-1.5 size-3.5" aria-hidden="true" />
              Crear versión
            </Button>
          }
        />
      </GlassCard>
    );
  } else if (compact) {
    body = <PlanVersionCards plans={plans} subjectCounts={subjectCounts} today={today} actions={actions} />;
  } else {
    body = (
      <GlassCard className="p-1">
        <PlanVersionsTable plans={plans} subjectCounts={subjectCounts} today={today} actions={actions} />
      </GlassCard>
    );
  }

  return (
    <div className="flex flex-col gap-4 pt-2">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-1">
          <h2 className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Versiones del plan</h2>
          <PlanVersionsHelpTip />
        </div>
        {plans.length > 0 && (
          <Button type="button" variant="primary" size="sm" className="min-h-11 md:min-h-8" onClick={() => openCreate(null)}>
            <Plus className="mr-1.5 size-3.5" aria-hidden="true" />
            Crear versión
          </Button>
        )}
      </div>
      {body}
      {dialog?.kind === 'create' && (
        <CreatePlanVersionDialog programId={programId} plans={plans} today={today} initialSourceId={dialog.sourceId} onClose={closeDialog} onRefresh={refresh} />
      )}
      {dialog?.kind === 'activate' && (
        <ActivatePlanVersionDialog programId={programId} plan={dialog.plan} plans={plans} today={today} onClose={closeDialog} onRefresh={refresh} />
      )}
      {dialog?.kind === 'expire' && (
        <ExpirePlanVersionDialog programId={programId} plan={dialog.plan} plans={plans} today={today} onClose={closeDialog} onRefresh={refresh} />
      )}
    </div>
  );
}
