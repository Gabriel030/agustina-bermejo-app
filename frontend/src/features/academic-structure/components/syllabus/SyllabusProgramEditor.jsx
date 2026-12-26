import { useEffect, useRef, useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { Ellipsis } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Notice } from '@/components/Notice';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';
import {
  syllabusChanges,
  syllabusNounFor,
  syllabusSharingLabel,
  syllabusValuesFromVersion,
  syllabusVersionRows,
  unitsWithoutTitleCount,
} from '@/features/academic-structure/lib/syllabus';
import { syllabusBlocksFor } from '@/features/academic-structure/lib/syllabusBlocks';
import { SyllabusAside } from './SyllabusAside';
import { SyllabusBlocksPanel } from './SyllabusBlocksPanel';
import { SyllabusPublishDialog } from './SyllabusPublishDialog';

const UNSAVED_CHANGES_MESSAGE = 'Tenés cambios sin guardar en el programa. Si salís ahora, se pierden.';
const VIEW_BLOCKED_REASON = 'Guardá o descartá el borrador antes de ver otra versión.';

function untitledUnitsLabel(count) {
  return `${count} ${count === 1 ? 'unidad sin título' : 'unidades sin título'}`;
}

function saveStatusText({ isSaving, isDirty, untitledUnits }) {
  const base = isSaving ? 'Guardando el borrador…' : isDirty ? 'Hay cambios sin guardar' : 'Borrador guardado, sin cambios pendientes';
  if (isSaving || untitledUnits === 0) return base;
  return `${base} · ${untitledUnitsLabel(untitledUnits)}`;
}

function UntitledUnitsNotice({ count, showErrors }) {
  if (showErrors) {
    return (
      <Notice tone="danger" role="alert" title="No se puede publicar todavía">
        {`Hay ${untitledUnitsLabel(count)}. Podés guardar el borrador, pero para publicar cada unidad necesita un título.`}
      </Notice>
    );
  }
  return (
    <Notice tone="warning" title={untitledUnitsLabel(count)}>
      No bloquea el guardado del borrador, pero hay que completarla antes de publicar.
    </Notice>
  );
}

function DraftNotice({ program, kind }) {
  if (!program.hasCurrent) {
    return <Notice tone="accent" title="Estás armando la versión 1">Nadie la ve hasta que la publiques.</Notice>;
  }
  const sharing = program.sharedCount > 0 ? ` Lo comparten ${syllabusSharingLabel(kind, program.sharedCount)}.` : '';
  return (
    <Notice tone="accent" title={`Estás editando el borrador de la versión ${program.draftNumber}`}>
      {`La versión ${program.syllabus.current.number} sigue vigente para todos hasta que publiques.${sharing}`}
    </Notice>
  );
}

function usageFor({ program, kind }) {
  if (program.isAssociated) return { kind: null };
  if (program.sharedCount > 0) {
    const help = program.isEditing
      ? `Al publicar la versión ${program.draftNumber} la ven también, en solo lectura. Si cambia acá, cambia allá.`
      : 'Lo ven en solo lectura. Solo se edita desde acá.';
    return { kind: 'shared', title: `Lo usan ${syllabusSharingLabel(kind, program.sharedCount)}`, help };
  }
  if (program.hasCurrent || program.isEditing) return { kind: 'own', text: `Todavía no lo usa ningún otro ${syllabusNounFor(kind)}.` };
  return { kind: null };
}

function publishDescription({ program, kind }) {
  const noun = syllabusNounFor(kind);
  if (!program.hasCurrent) {
    return `Todavía no la ve ninguna otra ${noun}. Una vez publicada no se edita: para cambiarla se crea una versión nueva.`;
  }
  const sharedText =
    program.sharedCount > 0
      ? `La van a ver ${syllabusSharingLabel(kind, program.sharedCount)} apenas publiques.`
      : `Todavía no la ve ninguna otra ${noun}.`;
  return `${sharedText} La versión ${program.syllabus.current.number} queda en el historial.`;
}

function discardDescription(program) {
  const current = program.hasCurrent ? ` La versión ${program.syllabus.current.number} sigue vigente y no se toca.` : '';
  return `Se pierden los cambios del borrador de la versión ${program.draftNumber}.${current}`;
}

function historyHelpFor(program) {
  if (program.isAssociated) {
    const originName = program.syllabus.origin?.name;
    return originName ? `Es el historial del programa de ${originName}.` : 'Es el historial del programa asociado.';
  }
  return 'Cada publicación crea una versión nueva; las anteriores se pueden consultar.';
}

function useFormSyncWithShownVersion(form, program) {
  const appliedVersionId = useRef(program.shownVersionId);
  useEffect(() => {
    if (appliedVersionId.current === program.shownVersionId) return;
    appliedVersionId.current = program.shownVersionId;
    form.reset(syllabusValuesFromVersion(program.shownVersion));
  }, [form, program.shownVersion, program.shownVersionId]);
}

export function SyllabusProgramEditor({ owner, program, onDirtyChange }) {
  const form = useForm({ defaultValues: syllabusValuesFromVersion(program.shownVersion) });
  const formValues = useWatch({ control: form.control });
  const [openUnitIndex, setOpenUnitIndex] = useState(-1);
  const [showUnitErrors, setShowUnitErrors] = useState(false);
  const [unitFocusRequest, setUnitFocusRequest] = useState(null);
  const [isPublishOpen, setIsPublishOpen] = useState(false);
  const [publishChanges, setPublishChanges] = useState([]);
  const [isDiscardOpen, setIsDiscardOpen] = useState(false);
  useFormSyncWithShownVersion(form, program);

  const { isEditing, syllabus, shownVersion } = program;
  const values = isEditing ? formValues : syllabusValuesFromVersion(shownVersion);
  const isDirty = form.formState.isDirty;
  const untitledUnits = unitsWithoutTitleCount(values.units);
  const { primary, secondary } = syllabusBlocksFor(owner.fieldsProfile);
  const isBusy = program.isSaving || program.isPublishing || program.isDiscarding;
  const { guardDialog } = useUnsavedChangesGuard(isDirty, UNSAVED_CHANGES_MESSAGE);

  useEffect(() => {
    onDirtyChange(isDirty);
  }, [isDirty, onDirtyChange]);

  async function saveDraft() {
    const draftValues = form.getValues();
    const saved = await program.saveValues(draftValues);
    if (saved) form.reset(draftValues);
  }

  function requestPublish() {
    const draftValues = form.getValues();
    const firstUntitled = draftValues.units.findIndex((unit) => unit.title.trim().length === 0);
    if (firstUntitled !== -1) {
      setShowUnitErrors(true);
      setOpenUnitIndex(firstUntitled);
      setUnitFocusRequest({ index: firstUntitled });
      return;
    }
    setPublishChanges(syllabusChanges(syllabusValuesFromVersion(syllabus.current), draftValues));
    setIsPublishOpen(true);
  }

  async function confirmPublish() {
    const draftValues = form.getValues();
    if (isDirty) {
      const saved = await program.saveValues(draftValues);
      if (!saved) return;
      form.reset(draftValues);
    }
    const published = await program.publishDraft();
    if (published) setIsPublishOpen(false);
  }

  async function discardDraft() {
    const discarded = await program.discardDraft();
    if (discarded) setIsDiscardOpen(false);
  }

  const versionRows = syllabusVersionRows({
    syllabus,
    isEditing,
    isDirty,
    selectedNumber: program.selectedVersionNumber,
  });
  const usage = usageFor({ program, kind: owner.kind });
  const statusText = saveStatusText({ isSaving: program.isSaving, isDirty, untitledUnits });

  return (
    <div className="flex flex-col gap-5">
      {isEditing && <DraftNotice program={program} kind={owner.kind} />}
      {isEditing && untitledUnits > 0 && <UntitledUnitsNotice count={untitledUnits} showErrors={showUnitErrors} />}

      <div className="grid gap-5 lg:grid-cols-[minmax(0,1fr)_18rem]">
        <SyllabusBlocksPanel
          primaryBlocks={primary}
          secondaryBlocks={secondary}
          isEditing={isEditing}
          values={values}
          form={form}
          disabled={isBusy}
          unitsState={{
            openUnitIndex,
            showErrors: showUnitErrors,
            focusRequest: unitFocusRequest,
            onOpenUnitChange: setOpenUnitIndex,
          }}
        />
        <SyllabusAside
          historyHelp={historyHelpFor(program)}
          versionRows={versionRows}
          disabled={program.isSaving}
          viewBlockedReason={isDirty ? VIEW_BLOCKED_REASON : ''}
          onView={program.selectVersion}
          usage={usage}
        />
      </div>

      {isEditing && (
        <StickyActionBar summary={<span aria-live="polite">{statusText}</span>} aria-label="Acciones del borrador">
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button type="button" variant="outline" size="icon" aria-label="Más acciones" disabled={isBusy}>
                <Ellipsis aria-hidden="true" />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem onSelect={() => setIsDiscardOpen(true)}>Descartar borrador</DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
          <Button type="button" variant="outline" loading={program.isSaving} disabled={isBusy} onClick={saveDraft}>
            {program.isSaving ? 'Guardando…' : 'Guardar borrador'}
          </Button>
          <Button type="button" variant="primary" loading={program.isPublishing} disabled={isBusy} onClick={requestPublish}>
            {`Publicar versión ${program.draftNumber}`}
          </Button>
        </StickyActionBar>
      )}

      {isEditing && (
        <>
          <SyllabusPublishDialog
            open={isPublishOpen}
            currentNumber={syllabus.current?.number ?? null}
            draftNumber={program.draftNumber}
            description={publishDescription({ program, kind: owner.kind })}
            changes={publishChanges}
            pending={program.isPublishing}
            onOpenChange={setIsPublishOpen}
            onConfirm={confirmPublish}
          />
          <ConfirmActionDialog
            open={isDiscardOpen}
            onOpenChange={setIsDiscardOpen}
            title="¿Descartar el borrador?"
            description={discardDescription(program)}
            confirmLabel="Descartar borrador"
            pending={program.isDiscarding}
            onConfirm={discardDraft}
          />
        </>
      )}
      {guardDialog}
    </div>
  );
}
