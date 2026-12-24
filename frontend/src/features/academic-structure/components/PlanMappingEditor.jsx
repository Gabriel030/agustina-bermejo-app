import { useState } from 'react';
import { describeError } from '@/api/describeError';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { DisabledReason } from '@/components/DisabledReason';
import { PlanMappingTable } from '@/features/academic-structure/components/PlanMappingTable';
import {
  useCurriculumPlanMapping,
  usePublishCurriculumPlanMapping,
  useRefreshCurriculumPlanMappingProposals,
  useReplaceCurriculumPlanMappingItems,
} from '@/features/academic-structure/hooks/useCurriculumPlanMappings';
import { MAPPING_STATUS_LABELS } from '@/features/academic-structure/lib/resolutionPlan';

function itemsKeyOf(items) {
  return items.map((item) => `${item.kind}:${item.fromSubjectId}:${item.toSubjectId}:${item.approvalTransfer}:${item.carryRegularity}:${item.mergeRule}`).join('|');
}

function issueMessages(issues) {
  return issues.map((issue, index) => <li key={`${issue.code}-${issue.subjectId}-${index}`}>{issue.message}</li>);
}

export function PlanMappingEditor({ planId, mappingId, canMap }) {
  const mappingQuery = useCurriculumPlanMapping(mappingId);
  const replaceItems = useReplaceCurriculumPlanMappingItems(planId, mappingId);
  const refreshProposals = useRefreshCurriculumPlanMappingProposals(planId, mappingId);
  const publish = usePublishCurriculumPlanMapping(planId, mappingId);
  const [confirmingPublish, setConfirmingPublish] = useState(false);

  if (!mappingQuery.data) return null;
  const mapping = mappingQuery.data;
  const isDraft = mapping.status === 'DRAFT';
  const canEdit = canMap && isDraft;
  const validation = mapping.validation;
  const publishBlockedReason = !isDraft
    ? 'Esta versión ya está publicada: armá una versión nueva para cambiarla.'
    : !validation.publishable
      ? 'Resolvé los errores del mapeo antes de publicarlo.'
      : '';
  const isBusy = replaceItems.isPending || refreshProposals.isPending || publish.isPending;

  async function saveItems(items) {
    try {
      await replaceItems.mutateAsync(items);
      toast.success('Cambios del mapeo guardados');
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  async function refresh() {
    try {
      await refreshProposals.mutateAsync();
      toast.success('Propuestas recalculadas');
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  async function confirmPublish() {
    try {
      await publish.mutateAsync();
      setConfirmingPublish(false);
      toast.success('Mapeo publicado');
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center gap-3">
        <h3 className="text-size-15 font-bold text-ink">Mapeo de materias · versión {mapping.version}</h3>
        <StatusPill tone={mapping.status === 'PUBLISHED' ? 'success' : 'neutral'}>{MAPPING_STATUS_LABELS[mapping.status]}</StatusPill>
        {mapping.outdated && <StatusPill tone="warning">Desactualizado</StatusPill>}
      </div>
      {mapping.outdated && (
        <Notice tone="warning" title="El mapeo publicado está desactualizado">
          Hay materias de origen o de destino que cambiaron desde que se publicó. Armá una versión nueva para cubrirlas.
        </Notice>
      )}
      {validation.errors.length > 0 && (
        <Notice tone="danger" role="alert" title="El mapeo tiene errores que bloquean la publicación">
          <ul className="list-disc pl-5">{issueMessages(validation.errors)}</ul>
        </Notice>
      )}
      {validation.warnings.length > 0 && (
        <Notice tone="warning" title="Advertencias del mapeo">
          <ul className="list-disc pl-5">{issueMessages(validation.warnings)}</ul>
        </Notice>
      )}
      {canEdit && (
        <div className="flex flex-wrap justify-end gap-2">
          <Button type="button" variant="outline" disabled={isBusy} loading={refreshProposals.isPending} onClick={refresh}>
            Recalcular propuestas
          </Button>
          <DisabledReason reason={publishBlockedReason}>
            <Button type="button" variant="primary" disabled={!validation.publishable || isBusy} onClick={() => setConfirmingPublish(true)}>
              Publicar mapeo
            </Button>
          </DisabledReason>
        </div>
      )}
      <PlanMappingTable
        key={`${mapping.id}-${itemsKeyOf(mapping.items)}`}
        items={mapping.items}
        canEdit={canEdit}
        isSaving={replaceItems.isPending}
        onSave={saveItems}
      />
      <ConfirmActionDialog
        open={confirmingPublish}
        onOpenChange={setConfirmingPublish}
        title="¿Publicar el mapeo?"
        description="Publicar habilita la vista previa y el pase de alumnos. No mueve a nadie de plan."
        confirmLabel="Publicar mapeo"
        confirmVariant="primary"
        pending={publish.isPending}
        onConfirm={confirmPublish}
      />
    </div>
  );
}
