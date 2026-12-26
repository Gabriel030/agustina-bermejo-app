import { useState } from 'react';
import { createPortal } from 'react-dom';
import { AlertTriangle, CircleCheck, Info, Trash2 } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Card } from '@/components/Card';
import { FormField } from '@/features/academic-structure/components/FormField';
import { Skeleton } from '@/components/Skeleton';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { BulkPrerequisiteForm } from '@/features/academic-structure/components/BulkPrerequisiteForm';
import { PrerequisiteHistoryList } from '@/features/academic-structure/components/PrerequisiteHistoryList';
import { PlanCorrectionDialog } from '@/features/academic-structure/components/PlanCorrectionDialog';
import { LockedPlanAddForm } from '@/features/academic-structure/components/LockedPlanAddForm';
import { useCanCorrectLockedPlan } from '@/features/academic-structure/hooks/useCanCorrectLockedPlan';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import {
  PROMOTION_BELOW_COURSE_MESSAGE,
  demandDifference,
  joinNames,
  lastCreation,
  momentRequirementLabel,
  pluralize,
  promotionBelowCourse,
  requirementLabel,
} from '@/features/academic-structure/lib/prerequisiteLabels';
import { LoadErrorState } from '@/components/LoadErrorState';
import {
  usePrerequisites,
  useAddPrerequisite,
  useRemovePrerequisite,
  useCorequisites,
  useAddCorequisite,
  useRemoveCorequisite,
  useProgramSubjects,
  usePrerequisiteHistory,
  usePrerequisiteRemovalPreview,
} from '@/features/academic-structure/hooks/usePrograms';
import { useCurriculumPlanSubjects } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { ChangesTable } from '@/components/ChangesTable';
import { PrerequisiteMomentFields } from '@/features/academic-structure/components/PrerequisiteMomentFields';
import { PrerequisiteMomentsCard } from '@/features/academic-structure/components/PrerequisiteMomentsCard';
import { SheetFooterBar } from '@/features/academic-structure/components/SheetFooterBar';
import { usePrerequisiteMomentDrafts } from '@/features/academic-structure/hooks/usePrerequisiteMomentDrafts';

const PREREQUISITE_ERROR_MESSAGES = {
  INVALID_PREREQUISITE: 'La correlativa tiene que ser una materia anterior del mismo plan.',
  CIRCULAR_PREREQUISITE: 'Esa correlativa armaría un ciclo con otra que ya existe.',
  PREREQUISITE_ALREADY_EXISTS: 'Esa correlativa ya está cargada.',
};

const COREQUISITE_ERROR_MESSAGES = {
  INVALID_COREQUISITE: 'El co-requisito tiene que ser otra materia del mismo plan.',
  COREQUISITE_ALREADY_EXISTS: 'Ese co-requisito ya está cargado.',
};

function PlanSubjectPicker({ programId, planId, excludeId, selected, onSelect }) {
  const programQuery = useProgramSubjects(planId ? null : programId, 'ACTIVE');
  const planQuery = useCurriculumPlanSubjects(planId);
  const { data: rawSubjects, isLoading, isError, error, refetch } = planId ? planQuery : programQuery;
  const planSubjects = planId ? rawSubjects?.filter((subject) => subject.status === 'ACTIVE') : rawSubjects;
  const [search, setSearch] = useState('');

  if (selected) {
    return (
      <Card className="flex items-start justify-between px-3 py-2">
        <div>
          <span className="text-size-12 font-bold uppercase tracking-widest text-ink-faint">{selected.subjectCode}</span>
          <p className="text-size-13-5 font-medium text-ink">{selected.subjectName}</p>
        </div>
        <Button
          variant="subtle"
          size="inline"
          type="button"
          onClick={() => onSelect(null)}
          className="text-size-12 underline"
          >
          Cambiar
        </Button>
      </Card>
    );
  }

  const q = search.toLowerCase();
  const candidates = (planSubjects ?? [])
    .filter((ps) => ps.id !== excludeId)
    .filter((ps) => !q || ps.subjectName.toLowerCase().includes(q) || ps.subjectCode.toLowerCase().includes(q));

  return (
    <div className="flex flex-col gap-2">
      <Input placeholder="Buscar materia del plan…" value={search} onChange={(e) => setSearch(e.target.value)} />
      {isLoading && <Skeleton rows={2} />}
      {isError && <LoadErrorState error={error} onRetry={refetch} resource="las materias del plan" bare />}
      <div className="flex max-h-56 flex-col divide-y divide-neutral-bg overflow-y-auto">
        {candidates.map((ps) => (
          <Button
            key={ps.id}
            type="button"
            variant="row"
            size="row"
            onClick={() => onSelect(ps)}
            className="flex-col items-start justify-start gap-0.5 rounded-card px-3 py-2 transition-colors"
          >
            <span className="text-size-12 font-bold uppercase tracking-widest text-ink-faint">{ps.subjectCode}</span>
            <span className="text-size-13-5 font-medium text-ink">{ps.subjectName}</span>
          </Button>
        ))}
        {!isLoading && !isError && candidates.length === 0 && (
          <p className="py-3 text-center text-size-13 text-ink-faint">No hay otras materias en el plan que coincidan.</p>
        )}
      </div>
    </div>
  );
}

function FormAgregarCorrelativa({ programId, planId, programSubjectId, onCancel }) {
  const [selected, setSelected] = useState(null);
  const [moments, setMoments] = useState({
    requirementType: 'APPROVED',
    examRequirementType: 'APPROVED',
    promotionRequirementType: 'APPROVED',
  });
  const [minGrade, setMinGrade] = useState('');
  const [error, setError] = useState(null);
  const addPrerequisite = useAddPrerequisite(programSubjectId);

  async function handleAgregar() {
    if (!selected) {
      setError('Seleccioná una correlativa.');
      return;
    }
    if (promotionBelowCourse(moments)) {
      setError(PROMOTION_BELOW_COURSE_MESSAGE);
      return;
    }
    setError(null);
    try {
      await addPrerequisite.mutateAsync({
        prerequisiteProgramSubjectId: selected.id,
        ...moments,
        ...(minGrade && { minGrade: parseFloat(minGrade) }),
      });
      toast.success('Correlativa agregada');
      onCancel();
    } catch (err) {
      setError(PREREQUISITE_ERROR_MESSAGES[err?.code] ?? 'No se pudo agregar la correlativa. Intentá de nuevo.');
    }
  }

  return (
    <Card className="flex flex-col gap-3 p-3">
      <p className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Nueva correlativa</p>
      <div className="flex flex-col gap-1.5">
        <span className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Materia correlativa</span>
        <PlanSubjectPicker
          programId={programId}
          planId={planId}
          excludeId={programSubjectId}
          selected={selected}
          onSelect={setSelected}
        />
      </div>

      <PrerequisiteMomentFields
        idPrefix="new-prerequisite"
        values={moments}
        onChange={(field, value) => setMoments((current) => ({ ...current, [field]: value }))}
      />

      <FormField id="prerequisite-min-grade" label="Nota mínima" optional>
        <Input
          id="prerequisite-min-grade"
          type="number"
          min={0}
          max={10}
          step={0.5}
          value={minGrade}
          onChange={(e) => setMinGrade(e.target.value)}
          placeholder="Ej. 4"
        />
      </FormField>

      {error && <p className="text-size-13 text-danger">{error}</p>}

      <div className="flex justify-end gap-2">
        <Button variant="outline" size="sm" onClick={onCancel}>
          Cancelar
        </Button>
        <Button variant="primary" size="sm" loading={addPrerequisite.isPending} onClick={handleAgregar}>
          Agregar
        </Button>
      </div>
    </Card>
  );
}

function FormAgregarCorequisito({ programId, planId, programSubjectId, onCancel }) {
  const [selected, setSelected] = useState(null);
  const [error, setError] = useState(null);
  const addCorequisite = useAddCorequisite(programSubjectId);

  async function handleAgregar() {
    if (!selected) {
      setError('Seleccioná la materia co-requisito.');
      return;
    }
    setError(null);
    try {
      await addCorequisite.mutateAsync({ corequisiteProgramSubjectId: selected.id });
      toast.success('Co-requisito agregado');
      onCancel();
    } catch (err) {
      setError(COREQUISITE_ERROR_MESSAGES[err?.code] ?? 'No se pudo agregar el co-requisito. Intentá de nuevo.');
    }
  }

  return (
    <Card className="flex flex-col gap-3 p-3">
      <p className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Nuevo co-requisito</p>
      <div className="flex flex-col gap-1.5">
        <span className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Materia co-requisito</span>
        <PlanSubjectPicker
          programId={programId}
          planId={planId}
          excludeId={programSubjectId}
          selected={selected}
          onSelect={setSelected}
        />
        <p className="text-size-12 text-ink-faint">
          El vínculo no es simétrico: si querés bloqueo mutuo, agregalo desde la otra materia también.
        </p>
      </div>

      {error && <p className="text-size-13 text-danger">{error}</p>}

      <div className="flex justify-end gap-2">
        <Button variant="outline" size="sm" onClick={onCancel}>
          Cancelar
        </Button>
        <Button variant="primary" size="sm" loading={addCorequisite.isPending} onClick={handleAgregar}>
          Agregar
        </Button>
      </div>
    </Card>
  );
}

const MANAGE_PROGRAMS_PERMISSION = 'academicstructure.manage_programs';

function RemoveButton({ label, onClick, disabled }) {
  return (
    <Button
      variant="ghost-destructive"
      size="icon"
      type="button"
      aria-label={label}
      onClick={onClick}
      disabled={disabled}
      className="size-11 shrink-0"
    >
      <Trash2 className="size-4" aria-hidden="true" />
    </Button>
  );
}

function RemovalAffectedPlansNotice({ preview, planLabel }) {
  const plans = preview?.affectedPlans ?? [];
  if (plans.length === 0) return null;
  const names = joinNames(plans.map((plan) => plan.planName));
  return (
    <Notice tone="warning" icon={Info} title="Otros planes la usan por mapeo">
      <span>
        {pluralize(plans.length, 'El plan', 'Los planes')} {names} de la carrera {pluralize(plans.length, 'mapea', 'mapean')} esta
        materia. El cambio rige solo para {planLabel ? `el plan ${planLabel}` : 'este plan'}.
      </span>
    </Notice>
  );
}

function RemovalDialog({ target, subjectName, planLabel, onClose }) {
  const removePrerequisite = useRemovePrerequisite();
  const removeCorequisite = useRemoveCorequisite();
  const isPrerequisite = target?.kind === 'prerequisite';
  const preview = usePrerequisiteRemovalPreview(isPrerequisite ? target.item.id : null);
  const [failed, setFailed] = useState(false);
  const mutation = isPrerequisite ? removePrerequisite : removeCorequisite;
  const noun = isPrerequisite ? 'correlativa' : 'co-requisito';

  function close() {
    setFailed(false);
    onClose();
  }

  async function confirm() {
    setFailed(false);
    try {
      await mutation.mutateAsync(target.item.id);
      toast.success(isPrerequisite ? 'Correlativa eliminada' : 'Co-requisito eliminado');
      onClose();
    } catch {
      setFailed(true);
    }
  }

  const description = !target
    ? ''
    : isPrerequisite
      ? `${subjectName} ya no va a exigir ${target.item.prerequisiteSubjectName} (${requirementLabel(target.item)}).`
      : `${subjectName} ya no va a exigir cursar ${target.item.corequisiteSubjectName} al mismo tiempo.`;

  return (
    <ConfirmActionDialog
      open={target !== null}
      onOpenChange={(open) => !open && close()}
      title={isPrerequisite ? '¿Quitar la correlativa?' : '¿Quitar el co-requisito?'}
      description={description}
      confirmLabel={`Quitar ${noun}`}
      pending={mutation.isPending}
      confirmDisabled={isPrerequisite && preview.isLoading}
      buttonClassName="min-h-11"
      onConfirm={confirm}
    >
      <div className="flex flex-col gap-3">
        {isPrerequisite && <RemovalAffectedPlansNotice preview={preview.data} planLabel={planLabel} />}
        <p className="text-size-12 text-ink-faint">Queda en el historial quién lo hizo y cuándo.</p>
        {failed && (
          <Notice tone="danger" icon={AlertTriangle} role="alert" title={`No pudimos quitar ${isPrerequisite ? 'la correlativa' : 'el co-requisito'}`}>
            <span>No se cambió nada. Probá de nuevo.</span>
          </Notice>
        )}
      </div>
    </ConfirmActionDialog>
  );
}

function momentChangeRows(changes) {
  return changes.flatMap(({ prerequisite, draft, fields }) =>
    fields.map(({ field, shortLabel }) => ({
      key: `${prerequisite.id}-${field}`,
      label: `${prerequisite.prerequisiteSubjectName} · para ${shortLabel}`,
      today: momentRequirementLabel(prerequisite[field] ?? prerequisite.requirementType),
      next: momentRequirementLabel(draft[field]),
      difference: demandDifference(prerequisite[field] ?? prerequisite.requirementType, draft[field]),
    })),
  );
}

function MomentSaveBar({ drafts }) {
  const count = drafts.changes.length;
  const summary = count === 0 ? 'Sin cambios por aplicar' : `${count} ${pluralize(count, 'correlativa', 'correlativas')} por guardar`;
  return (
    <SheetFooterBar summary={summary}>
      <Button type="button" variant="outline" className="min-h-11 max-md:flex-1" disabled={count === 0} onClick={drafts.discard}>
        Descartar
      </Button>
      <Button
        type="button"
        variant="primary"
        className="min-h-11 max-md:flex-1"
        disabled={count === 0 || drafts.incoherent}
        loading={drafts.saving}
        onClick={drafts.save}
      >
        Guardar
      </Button>
    </SheetFooterBar>
  );
}

export function PanelCorrelativas({ open, onClose, programId, planId = null, plan = null, programSubjectId, subjectName, planLabel }) {
  const { data: prerequisites, isLoading, isError, error, refetch } = usePrerequisites(programSubjectId);
  const {
    data: corequisites,
    isLoading: loadingCorequisites,
    isError: corequisitesFailed,
    error: corequisitesError,
    refetch: refetchCorequisites,
  } = useCorequisites(programSubjectId);
  const historyQuery = usePrerequisiteHistory(programSubjectId);
  const { permissionCodes, isLoading: loadingPermissions } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_PROGRAMS_PERMISSION) ?? false;
  const planLocked = Boolean(plan?.locked);
  const canEdit = canManage && !planLocked;
  const canCorrect = useCanCorrectLockedPlan() && planLocked && Boolean(planId);
  const [correction, setCorrection] = useState(null);
  const [lockedAddKind, setLockedAddKind] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [showBulkForm, setShowBulkForm] = useState(false);
  const [showCoreqForm, setShowCoreqForm] = useState(false);
  const [removalTarget, setRemovalTarget] = useState(null);
  const [bulkResult, setBulkResult] = useState(null);
  const [footerNode, setFooterNode] = useState(null);
  const momentDrafts = usePrerequisiteMomentDrafts(prerequisites);

  const existingPrerequisiteIds = new Set((prerequisites ?? []).map((p) => p.prerequisiteProgramSubjectId));
  const historyItems = historyQuery.data?.items;

  function requestRemoval(target) {
    if (!canCorrect) {
      setRemovalTarget(target);
      return;
    }
    const isPrerequisite = target.kind === 'prerequisite';
    const removed = isPrerequisite ? target.item.prerequisiteSubjectName : target.item.corequisiteSubjectName;
    setCorrection({
      title: `Quitar ${isPrerequisite ? 'la correlativa' : 'el co-requisito'} «${removed}»`,
      body: { type: isPrerequisite ? 'REMOVE_PREREQUISITE' : 'REMOVE_COREQUISITE', targetId: target.item.id },
    });
  }

  function reviewAddition(kind, selected) {
    const isPrerequisite = kind === 'prerequisite';
    setLockedAddKind(null);
    setCorrection({
      title: `Agregar ${isPrerequisite ? 'la correlativa' : 'el co-requisito'} «${selected.subjectName}»`,
      body: {
        type: isPrerequisite ? 'ADD_PREREQUISITE' : 'ADD_COREQUISITE',
        targetId: programSubjectId,
        relatedProgramSubjectId: selected.id,
        ...(isPrerequisite && { requirementType: 'APPROVED' }),
      },
    });
  }

  function handleClose() {
    setShowForm(false);
    setShowBulkForm(false);
    setShowCoreqForm(false);
    setBulkResult(null);
    onClose();
  }

  function handleBulkCreated(result) {
    setShowBulkForm(false);
    setBulkResult(result);
  }

  return (
    <Sheet open={open} onOpenChange={(v) => !v && handleClose()}>
      <SheetContent className="flex flex-col gap-0 overflow-hidden">
        <SheetHeader>
          <SheetTitle>Correlativas y co-requisitos</SheetTitle>
          {subjectName && (
            <SheetDescription>
              {subjectName}
              {planLabel ? ` · ${planLabel}` : ''}
            </SheetDescription>
          )}
        </SheetHeader>

        <div className="flex min-h-0 flex-1 flex-col gap-4 overflow-y-auto px-4 pb-4">
          {!loadingPermissions && !canManage && (
            <ReadOnlyNotice>Para cambiar correlativas hace falta el permiso de Gestión académica.</ReadOnlyNotice>
          )}
          {planLocked && !canCorrect && (
            <ReadOnlyNotice>Este plan tiene alumnos matriculados. Solo un Director puede corregirlo.</ReadOnlyNotice>
          )}
          {canCorrect && (
            <Notice tone="warning" icon={Info} title="Este plan tiene alumnos matriculados.">
              <span>Cada cambio pasa por una revisión de impacto antes de aplicarse.</span>
            </Notice>
          )}

          <div className="flex flex-col gap-1">
            <p className="text-size-12 font-bold uppercase tracking-widest text-ink-faint">Correlativas</p>
            <p className="text-size-12 text-ink-faint">Qué exige cada una y cuándo.</p>
          </div>

          {isLoading && <Skeleton rows={3} />}

          {isError && <LoadErrorState error={error} onRetry={refetch} resource="las correlativas" bare />}

          {!isLoading && !isError && (prerequisites ?? []).length === 0 && (
            <p className="text-size-13 text-ink-faint">Esta materia todavía no tiene correlativas.</p>
          )}

          {!isLoading && !isError && (prerequisites ?? []).length > 0 && (
            <div className="flex flex-col gap-3">
              {prerequisites.map((p) => (
                <PrerequisiteMomentsCard
                  key={p.id}
                  prerequisite={p}
                  values={momentDrafts.valuesFor(p)}
                  creation={lastCreation(historyItems, p.prerequisiteProgramSubjectId)}
                  disabled={!canEdit}
                  onChange={(field, value) => momentDrafts.setMoment(p, field, value)}
                  removeAction={
                    (canEdit || canCorrect) && (
                      <RemoveButton
                        label={`Quitar correlativa ${p.prerequisiteSubjectName}`}
                        onClick={() => requestRemoval({ kind: 'prerequisite', item: p })}
                      />
                    )
                  }
                />
              ))}
              {canEdit && momentDrafts.changes.length > 0 && (
                <Card className="flex flex-col gap-3 p-3">
                  <p className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Cambios por aplicar</p>
                  <ChangesTable rows={momentChangeRows(momentDrafts.changes)} />
                </Card>
              )}
              {momentDrafts.saved.length > 0 && (
                <Notice tone="success" icon={CircleCheck} role="status" title="Guardado">
                  <span>{joinNames(momentDrafts.saved)}</span>
                </Notice>
              )}
              {momentDrafts.failures.map((failure) => (
                <Notice key={failure.id} tone="danger" icon={AlertTriangle} role="alert" title={`No pudimos guardar ${failure.name}`}>
                  <span>{failure.message}</span>
                </Notice>
              ))}
              <p className="text-size-12 text-ink-faint">Los co-requisitos quedan como están.</p>
            </div>
          )}

          {bulkResult && (
            <Notice
              tone="success"
              icon={CircleCheck}
              title={`Se ${pluralize(bulkResult.created, 'creó', 'crearon')} ${bulkResult.created} ${pluralize(bulkResult.created, 'correlativa', 'correlativas')}`}
            >
              {bulkResult.skipped > 0 && (
                <span>
                  Se {pluralize(bulkResult.skipped, 'omitió', 'omitieron')} {bulkResult.skipped}{' '}
                  {pluralize(bulkResult.skipped, 'que ya existía.', 'que ya existían.')}
                </span>
              )}
            </Notice>
          )}

          {canEdit && showBulkForm && (
            <BulkPrerequisiteForm
              programId={programId}
              planId={planId}
              programSubjectId={programSubjectId}
              existingPrerequisiteIds={existingPrerequisiteIds}
              footerNode={footerNode}
              onCancel={() => setShowBulkForm(false)}
              onCreated={handleBulkCreated}
            />
          )}

          {canEdit && showForm && (
            <FormAgregarCorrelativa
              programId={programId}
              planId={planId}
              programSubjectId={programSubjectId}
              onCancel={() => setShowForm(false)}
            />
          )}

          {canEdit && !showForm && !showBulkForm && (
            <div className="flex flex-wrap gap-2">
              <Button
                variant="outline"
                className="min-h-11"
                disabled={isError}
                onClick={() => {
                  setBulkResult(null);
                  setShowBulkForm(true);
                }}
              >
                Agregar varias
              </Button>
              <Button variant="outline" className="min-h-11" disabled={isError} onClick={() => setShowForm(true)}>
                Agregar una
              </Button>
            </div>
          )}

          {canCorrect && lockedAddKind !== 'prerequisite' && (
            <Button variant="outline" className="min-h-11 self-start" disabled={isError} onClick={() => setLockedAddKind('prerequisite')}>
              Agregar correlativa…
            </Button>
          )}
          {canCorrect && lockedAddKind === 'prerequisite' && (
            <LockedPlanAddForm
              label="Nueva correlativa"
              picker={({ selected, onSelect }) => (
                <PlanSubjectPicker programId={programId} planId={planId} excludeId={programSubjectId} selected={selected} onSelect={onSelect} />
              )}
              onReview={(selected) => reviewAddition('prerequisite', selected)}
              onCancel={() => setLockedAddKind(null)}
            />
          )}

          <div className="my-1 border-t border-neutral-bg" />

          <div className="flex flex-col gap-1">
            <p className="text-size-12 font-bold uppercase tracking-widest text-ink-faint">Co-requisitos</p>
            <p className="text-size-12 text-ink-faint">Materia que debe cursarse simultáneamente.</p>
          </div>

          {loadingCorequisites && <Skeleton rows={2} />}

          {corequisitesFailed && (
            <LoadErrorState error={corequisitesError} onRetry={refetchCorequisites} resource="los co-requisitos" bare />
          )}

          {!loadingCorequisites && !corequisitesFailed && (corequisites ?? []).length === 0 && (
            <p className="text-size-13 text-ink-faint">Sin co-requisitos definidos.</p>
          )}

          {!loadingCorequisites && !corequisitesFailed && (corequisites ?? []).length > 0 && (
            <ul className="flex flex-col divide-y divide-neutral-bg">
              {corequisites.map((c) => (
                <li key={c.id} className="flex items-center justify-between gap-3 py-2">
                  <b className="min-w-0 break-words text-size-13-5 font-bold text-ink">{c.corequisiteSubjectName}</b>
                  {(canEdit || canCorrect) && (
                    <RemoveButton
                      label={`Quitar co-requisito ${c.corequisiteSubjectName}`}
                      onClick={() => requestRemoval({ kind: 'corequisite', item: c })}
                    />
                  )}
                </li>
              ))}
            </ul>
          )}

          {canEdit && showCoreqForm && (
            <FormAgregarCorequisito
              programId={programId}
              planId={planId}
              programSubjectId={programSubjectId}
              onCancel={() => setShowCoreqForm(false)}
            />
          )}

          {canEdit && !showCoreqForm && (
            <Button variant="outline" className="min-h-11 self-start" disabled={corequisitesFailed} onClick={() => setShowCoreqForm(true)}>
              Agregar co-requisito
            </Button>
          )}

          {canCorrect && lockedAddKind !== 'corequisite' && (
            <Button variant="outline" className="min-h-11 self-start" disabled={corequisitesFailed} onClick={() => setLockedAddKind('corequisite')}>
              Agregar co-requisito…
            </Button>
          )}
          {canCorrect && lockedAddKind === 'corequisite' && (
            <LockedPlanAddForm
              label="Nuevo co-requisito"
              picker={({ selected, onSelect }) => (
                <PlanSubjectPicker programId={programId} planId={planId} excludeId={programSubjectId} selected={selected} onSelect={onSelect} />
              )}
              onReview={(selected) => reviewAddition('corequisite', selected)}
              onCancel={() => setLockedAddKind(null)}
            />
          )}

          <div className="my-1 border-t border-neutral-bg" />

          <PrerequisiteHistoryList historyQuery={historyQuery} />
        </div>

        <div ref={setFooterNode} />
        {canEdit && footerNode && !showBulkForm && (prerequisites ?? []).length > 0 && createPortal(<MomentSaveBar drafts={momentDrafts} />, footerNode)}

        {correction && (
          <PlanCorrectionDialog
            open
            onClose={() => setCorrection(null)}
            planId={planId}
            correction={correction.body}
            title={correction.title}
            context={`${subjectName}${planLabel ? ` · ${planLabel}` : ''}.`}
          />
        )}

        <RemovalDialog
          target={removalTarget}
          subjectName={subjectName}
          planLabel={planLabel}
          onClose={() => setRemovalTarget(null)}
        />
      </SheetContent>
    </Sheet>
  );
}
