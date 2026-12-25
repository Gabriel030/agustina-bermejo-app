import { describeError } from '@/api/describeError';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { DisabledReason } from '@/components/DisabledReason';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { toast } from '@/components/ui/toast-store';
import { PlanMappingEditor } from '@/features/academic-structure/components/PlanMappingEditor';
import { useCreateCurriculumPlanMapping, useCurriculumPlanMappings } from '@/features/academic-structure/hooks/useCurriculumPlanMappings';
import { pickWorkingMapping } from '@/features/academic-structure/lib/resolutionPlan';
import { GitCompareArrows } from 'lucide-react';

export function PlanMappingSection({ plan, previousPlanId, canMap, canApply }) {
  const planId = plan.id;
  const mappingsQuery = useCurriculumPlanMappings(planId);
  const createMapping = useCreateCurriculumPlanMapping(planId);

  if (mappingsQuery.isLoading) {
    return (
      <Card className="flex flex-col gap-3 p-4" role="status" aria-busy="true" aria-label="Cargando el mapeo">
        <Skeleton className="h-14 w-full" />
        <Skeleton className="h-14 w-full" />
      </Card>
    );
  }
  if (mappingsQuery.isError) {
    return <LoadErrorState error={mappingsQuery.error} onRetry={mappingsQuery.refetch} resource="el mapeo de materias" distinguishForbidden />;
  }

  const working = pickWorkingMapping(mappingsQuery.data ?? []);

  async function createDraft() {
    try {
      await createMapping.mutateAsync(previousPlanId);
      toast.success('Borrador de mapeo creado');
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  if (working?.status === 'DRAFT' || working?.status === 'SUBMITTED') {
    return <PlanMappingEditor plan={plan} planId={planId} mappingId={working.id} canMap={canMap} canApply={canApply} />;
  }

  const noPreviousPlan = !previousPlanId;
  const createReason = noPreviousPlan
    ? 'El plan no tiene una versión anterior para mapear.'
    : !canMap
      ? 'Tu rol puede ver el mapeo pero no armarlo.'
      : '';
  const createButton = (
    <DisabledReason reason={createReason}>
      <Button type="button" variant="primary" disabled={!canMap || noPreviousPlan} loading={createMapping.isPending} onClick={createDraft}>
        {working ? 'Armar una versión nueva' : 'Crear borrador de mapeo'}
      </Button>
    </DisabledReason>
  );

  if (working?.status === 'PUBLISHED') {
    return (
      <div className="flex flex-col gap-4">
        <PlanMappingEditor plan={plan} planId={planId} mappingId={working.id} canMap={false} canApply={canApply} />
        {canMap && <div className="flex justify-end">{createButton}</div>}
      </div>
    );
  }

  return (
    <Card className="p-6">
      <EmptyState
        icon={GitCompareArrows}
        title="Todavía no hay mapeo de materias"
        description="Creá el borrador para decidir qué pasa con cada materia de la versión anterior."
        action={createButton}
      />
    </Card>
  );
}
