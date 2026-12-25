import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Lock } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Stepper } from '@/components/Stepper';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { PlanMappingSection } from '@/features/academic-structure/components/PlanMappingSection';
import { PlanPrecheckPanel } from '@/features/academic-structure/components/PlanPrecheckPanel';
import { PlanResolutionForm } from '@/features/academic-structure/components/PlanResolutionForm';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import {
  useAcademicResolutions,
  useCurriculumPlanDetail,
  useCurriculumPlanPrecheck,
} from '@/features/academic-structure/hooks/useAcademicResolutions';
import {
  AVAILABLE_STEP_KEYS,
  RESOLUTION_PERMISSIONS,
  RESOLUTION_STEPS,
  resolutionIdOf,
} from '@/features/academic-structure/lib/resolutionPlan';

function PlanResolutionPageSkeleton() {
  return (
    <div className="flex flex-col gap-4" role="status" aria-busy="true" aria-label="Cargando la resolución del plan">
      <Skeleton className="h-16 w-full" />
      <Skeleton className="h-64 w-full" />
    </div>
  );
}

export function ResolutionPlanPage() {
  const { planId: planIdParam } = useParams();
  const planId = Number(planIdParam);
  const isCompact = useMediaQuery('(max-width: 767px)');
  const basePath = useRoleBasePath();
  const { permissionCodes, isLoading: loadingPermissions } = useMyPermissions();
  const planQuery = useCurriculumPlanDetail(planId);
  const resolutionsQuery = useAcademicResolutions();
  const precheckQuery = useCurriculumPlanPrecheck(planId);
  const [currentStep, setCurrentStep] = useState('resolution');
  const [visitedSteps, setVisitedSteps] = useState(['resolution']);

  const canView = permissionCodes?.has(RESOLUTION_PERMISSIONS.view) ?? false;
  const canManage = permissionCodes?.has(RESOLUTION_PERMISSIONS.manage) ?? false;
  const canMap = permissionCodes?.has(RESOLUTION_PERMISSIONS.map) ?? false;
  const canApply = permissionCodes?.has(RESOLUTION_PERMISSIONS.apply) ?? false;

  function goToStep(stepKey) {
    if (!AVAILABLE_STEP_KEYS.includes(stepKey)) return;
    setCurrentStep(stepKey);
    setVisitedSteps((current) => (current.includes(stepKey) ? current : [...current, stepKey]));
  }

  if (loadingPermissions) return <PlanResolutionPageSkeleton />;

  if (!canView) {
    return (
      <PageContainer title="Resolución y mapeo del plan">
        <EmptyState variant="forbidden" icon={Lock} title="No tenés acceso a las resoluciones" description="Pedile a Dirección el permiso de resoluciones para ver este plan." />
      </PageContainer>
    );
  }

  if (planQuery.isLoading || resolutionsQuery.isLoading) return <PlanResolutionPageSkeleton />;

  if (planQuery.isError || !planQuery.data) {
    return (
      <PageContainer title="Resolución y mapeo del plan">
        <LoadErrorState error={planQuery.error} onRetry={planQuery.refetch} resource="el plan de estudios" distinguishForbidden />
      </PageContainer>
    );
  }

  const plan = planQuery.data;
  const resolutions = resolutionsQuery.data ?? [];
  const linkedResolutionId = resolutionIdOf(plan);
  const linkedResolution = resolutions.find((resolution) => resolution.id === linkedResolutionId) ?? null;
  const precheck = precheckQuery.data ?? null;

  return (
    <PageContainer title="Resolución y mapeo del plan" description={`${plan.name} · versión ${plan.versionNumber}`}>
      <div className="flex flex-col gap-6">
        <Stepper
          pasos={RESOLUTION_STEPS}
          pasoActual={currentStep}
          pasosVisitados={visitedSteps}
          onStepClick={goToStep}
          compact={isCompact}
        />
        <Notice tone="neutral" title="Próximas entregas">
          Las aprobaciones, los alumnos afectados y el pase llegan en una próxima entrega. Hoy el plan se publica directo con el permiso de mapeo.
        </Notice>
        {currentStep === 'resolution' && (
          <Card className="flex flex-col gap-5 p-6" aria-labelledby="resolution-step-title">
            <h2 id="resolution-step-title" className="text-size-15 font-bold text-ink">
              Datos de la resolución
            </h2>
            <PlanResolutionForm
              key={linkedResolution?.id ?? 'new'}
              plan={plan}
              resolution={linkedResolution}
              resolutions={resolutions}
              canManage={canManage}
              onSaved={() => goToStep('plan')}
            />
          </Card>
        )}
        {currentStep === 'plan' && (
          <section className="flex flex-col gap-6" aria-label="Armar el plan">
            {precheckQuery.isError && !precheck ? (
              <LoadErrorState error={precheckQuery.error} onRetry={precheckQuery.refetch} resource="el chequeo previo" bare />
            ) : precheck ? (
              <PlanPrecheckPanel precheck={precheck} subjectsBasePath={basePath} canOpenSubjects={basePath === '/administrativo'} />
            ) : (
              <Skeleton className="h-24 w-full" />
            )}
            <PlanMappingSection plan={plan} previousPlanId={precheck?.previousPlanId ?? null} canMap={canMap} canApply={canApply} />
          </section>
        )}
      </div>
    </PageContainer>
  );
}
