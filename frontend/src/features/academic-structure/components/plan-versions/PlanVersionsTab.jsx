import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Plus, BookOpen } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { ActivatePlanVersionDialog } from '@/features/academic-structure/components/plan-versions/ActivatePlanVersionDialog';
import { CreatePlanVersionDialog } from '@/features/academic-structure/components/plan-versions/CreatePlanVersionDialog';
import { ExpirePlanVersionDialog } from '@/features/academic-structure/components/plan-versions/ExpirePlanVersionDialog';
import { PlanVersionCards } from '@/features/academic-structure/components/plan-versions/PlanVersionCards';
import { PlanVersionsHelpTip } from '@/features/academic-structure/components/plan-versions/PlanVersionsHelpTip';
import { PlanVersionsTable } from '@/features/academic-structure/components/plan-versions/PlanVersionsTable';
import { useCurriculumPlans } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { RESOLUTION_PERMISSIONS } from '@/features/academic-structure/lib/resolutionPlan';
import { currentPlanOf } from '@/features/academic-structure/lib/curriculumPlans';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { todayIsoDate } from '@/lib/billing';

export function PlanVersionsTab({ programId, onViewSubjects }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const { data, isLoading, isError, error, refetch } = useCurriculumPlans(programId);
  const [dialog, setDialog] = useState(null);
  const navigate = useNavigate();
  const basePath = useRoleBasePath();
  const { permissionCodes } = useMyPermissions();
  const canOpenResolution = permissionCodes?.has(RESOLUTION_PERMISSIONS.view) ?? false;
  const today = todayIsoDate();
  const plans = data ? [...data].sort((a, b) => b.versionNumber - a.versionNumber) : [];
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
    onOpenResolution: canOpenResolution ? (plan) => navigate(`${basePath}/gestion-academica/planes/${plan.id}/resolucion`) : undefined,
  };

  let body;
  if (isLoading) {
    body = (
      <Card className="flex flex-col gap-3 p-4" role="status" aria-busy="true" aria-label="Cargando las versiones del plan">
        <Skeleton className="h-14 w-full" />
        <Skeleton className="h-14 w-full" />
        <Skeleton className="h-14 w-full" />
      </Card>
    );
  } else if (isError && !data) {
    body = <LoadErrorState error={error} onRetry={refetch} resource="las versiones del plan" distinguishForbidden />;
  } else if (plans.length === 0) {
    body = (
      <Card className="p-6">
        <EmptyState
          icon={BookOpen}
          title="Esta carrera todavía no tiene versiones"
          description="Creá la primera versión del plan para poder cargar materias."
          action={
            <Button type="button" variant="primary" className="min-h-11 md:min-h-8" onClick={() => openCreate(null)}>
              <Plus className="mr-1.5 size-3.5" aria-hidden="true" />
              Crear versión
            </Button>
          }
        />
      </Card>
    );
  } else if (compact) {
    body = <PlanVersionCards plans={plans} today={today} actions={actions} />;
  } else {
    body = (
      <Card className="p-1">
        <PlanVersionsTable plans={plans} today={today} actions={actions} />
      </Card>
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
