import { useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { describeError } from '@/api/describeError';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { DisabledReason } from '@/components/DisabledReason';
import { PlanComparisonTable } from '@/features/academic-structure/components/PlanComparisonTable';
import { PlanMappingReturnDialog } from '@/features/academic-structure/components/PlanMappingReturnDialog';
import { PlanMappingTable } from '@/features/academic-structure/components/PlanMappingTable';
import { PanelCorrelativas } from '@/features/academic-structure/pages/PanelCorrelativas';
import {
  useCurriculumPlanMapping,
  usePublishCurriculumPlanMapping,
  useRefreshCurriculumPlanMappingProposals,
  useReplaceCurriculumPlanMappingItems,
  useReturnCurriculumPlanMapping,
  useSubmitCurriculumPlanMapping,
} from '@/features/academic-structure/hooks/useCurriculumPlanMappings';
import { useCurriculumPlanDetail } from '@/features/academic-structure/hooks/useAcademicResolutions';
import { useCurriculumPlanSubjects } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { buildPublishComparisonRows, indexBySubjectId } from '@/features/academic-structure/lib/planMappingGrid';
import { MAPPING_STATUS_LABELS } from '@/features/academic-structure/lib/resolutionPlan';

function itemsKeyOf(items) {
  return items.map((item) => `${item.kind}:${item.fromSubjectId}:${item.toSubjectId}:${item.approvalTransfer}:${item.carryRegularity}:${item.mergeRule}`).join('|');
}

function issueMessages(issues) {
  return issues.map((issue, index) => <li key={`${issue.code}-${issue.subjectId}-${index}`}>{issue.message}</li>);
}

function statusTone(status) {
  if (status === 'PUBLISHED') return 'success';
  if (status === 'SUBMITTED') return 'accent';
  return 'neutral';
}

export function PlanMappingEditor({ plan, planId, mappingId, canMap, canApply }) {
  const queryClient = useQueryClient();
  const mappingQuery = useCurriculumPlanMapping(mappingId);
  const previousPlanId = mappingQuery.data?.fromPlanId ?? null;
  const currentSubjectsQuery = useCurriculumPlanSubjects(planId);
  const previousSubjectsQuery = useCurriculumPlanSubjects(previousPlanId);
  const previousPlanQuery = useCurriculumPlanDetail(previousPlanId);
  const replaceItems = useReplaceCurriculumPlanMappingItems(planId, mappingId);
  const refreshProposals = useRefreshCurriculumPlanMappingProposals(planId, mappingId);
  const submit = useSubmitCurriculumPlanMapping(planId, mappingId);
  const returnMapping = useReturnCurriculumPlanMapping(planId, mappingId);
  const publish = usePublishCurriculumPlanMapping(planId, mappingId);
  const [confirmingPublish, setConfirmingPublish] = useState(false);
  const [returningMapping, setReturningMapping] = useState(false);
  const [correlativeSubject, setCorrelativeSubject] = useState(null);

  if (!mappingQuery.data) return null;
  const mapping = mappingQuery.data;
  const isDraft = mapping.status === 'DRAFT';
  const isSubmitted = mapping.status === 'SUBMITTED';
  const canEdit = canMap && isDraft;
  const canDecide = canApply && isSubmitted;
  const validation = mapping.validation ?? null;
  const errors = validation?.errors ?? [];
  const warnings = validation?.warnings ?? [];
  const isPublishable = validation?.publishable ?? false;
  const submitBlockedReason = isPublishable ? '' : 'Resolvé los errores del mapeo antes de enviarlo al Director.';
  const publishBlocked = validation?.publishable === false;
  const subjectsById = indexBySubjectId(currentSubjectsQuery.data ?? []);
  const previousSubjectsById = indexBySubjectId(previousSubjectsQuery.data ?? []);
  const isBusy = replaceItems.isPending || refreshProposals.isPending || submit.isPending || returnMapping.isPending || publish.isPending;
  const comparisonRows = buildPublishComparisonRows({
    previousPlan: previousPlanQuery.data,
    plan,
    previousSubjects: previousSubjectsQuery.data ?? [],
    subjects: currentSubjectsQuery.data ?? [],
  });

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

  async function sendToDirector() {
    try {
      await submit.mutateAsync();
      toast.success('Mapeo enviado al Director');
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

  async function returnWithObservations(notes) {
    try {
      await returnMapping.mutateAsync(notes);
      setReturningMapping(false);
      toast.success('Mapeo devuelto con observaciones');
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  function closeCorrelatives() {
    setCorrelativeSubject(null);
    queryClient.invalidateQueries({ queryKey: ['curriculum-plan-mapping', mappingId] });
  }

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center gap-3">
        <h3 className="text-size-15 font-bold text-ink">Mapeo de materias · versión {mapping.version}</h3>
        <StatusPill tone={statusTone(mapping.status)}>{MAPPING_STATUS_LABELS[mapping.status]}</StatusPill>
        {mapping.outdated && <StatusPill tone="warning">Desactualizado</StatusPill>}
      </div>
      {isDraft && mapping.returnedNotes && (
        <Notice tone="warning" title="El Director devolvió el mapeo">
          <p className="whitespace-pre-line">{mapping.returnedNotes}</p>
        </Notice>
      )}
      {mapping.outdated && (
        <Notice tone="warning" title="El mapeo publicado está desactualizado">
          Hay materias de origen o de destino que cambiaron desde que se publicó. Armá una versión nueva para cubrirlas.
        </Notice>
      )}
      {errors.length > 0 && (
        <Notice tone="danger" role="alert" title="El mapeo tiene errores que bloquean la publicación">
          <ul className="list-disc pl-5">{issueMessages(errors)}</ul>
        </Notice>
      )}
      {warnings.length > 0 && (
        <Notice tone="warning" title="Advertencias del mapeo">
          <ul className="list-disc pl-5">{issueMessages(warnings)}</ul>
        </Notice>
      )}
      {canEdit && (
        <div className="flex flex-wrap justify-end gap-2">
          <Button type="button" variant="outline" disabled={isBusy} loading={refreshProposals.isPending} onClick={refresh}>
            Recalcular propuestas
          </Button>
          <DisabledReason reason={submitBlockedReason}>
            <Button type="button" variant="primary" disabled={!isPublishable || isBusy} loading={submit.isPending} onClick={sendToDirector}>
              Enviar al Director
            </Button>
          </DisabledReason>
        </div>
      )}
      {canDecide && (
        <div className="flex flex-wrap justify-end gap-2">
          <Button type="button" variant="outline" disabled={isBusy} onClick={() => setReturningMapping(true)}>
            Devolver con observaciones
          </Button>
          <Button type="button" variant="primary" disabled={publishBlocked || isBusy} onClick={() => setConfirmingPublish(true)}>
            Publicar mapeo
          </Button>
        </div>
      )}
      <PlanMappingTable
        key={`${mapping.id}-${itemsKeyOf(mapping.items)}`}
        items={mapping.items}
        previousSubjectsById={previousSubjectsById}
        subjectsById={subjectsById}
        canEdit={canEdit}
        canOpenCorrelatives={canMap}
        isSaving={replaceItems.isPending}
        onSave={saveItems}
        onOpenCorrelatives={setCorrelativeSubject}
      />
      {correlativeSubject && (
        <PanelCorrelativas
          open
          onClose={closeCorrelatives}
          programId={plan.programId}
          planId={planId}
          plan={plan}
          programSubjectId={correlativeSubject.id}
          subjectName={correlativeSubject.subjectName}
        />
      )}
      {returningMapping && (
        <PlanMappingReturnDialog pending={returnMapping.isPending} onClose={() => setReturningMapping(false)} onConfirm={returnWithObservations} />
      )}
      <ConfirmActionDialog
        open={confirmingPublish}
        onOpenChange={setConfirmingPublish}
        title="¿Publicar el mapeo?"
        description="Publicar habilita la vista previa y el pase de alumnos. No mueve a nadie de plan."
        confirmLabel="Publicar mapeo"
        confirmVariant="primary"
        pending={publish.isPending}
        onConfirm={confirmPublish}
      >
        <PlanComparisonTable rows={comparisonRows} caption="Comparación entre la versión vigente y la nueva" />
      </ConfirmActionDialog>
    </div>
  );
}
