import { useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { Ellipsis } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { DisabledReason } from '@/components/DisabledReason';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { StatusPill } from '@/components/StatusPill';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import {
  SYLLABUS_RELATION_LABELS,
  syllabusPublishBlockedReason,
  syllabusValuesFromVersion,
  unitsWithoutTitleCount,
} from '@/features/academic-structure/lib/syllabus';
import { SyllabusAssociateDialog } from './SyllabusAssociateDialog';
import { SyllabusDissociateDialog } from './SyllabusDissociateDialog';
import { SyllabusEditorForm } from './SyllabusEditorForm';
import { VersionsList } from './VersionsList';

function ProgramStatusPills({ syllabus, hasDraft }) {
  const relation = syllabus.relation;
  return (
    <div className="flex flex-wrap items-center gap-2">
      {relation && <StatusPill tone={relation === 'OWN' ? 'accent' : 'neutral'}>{SYLLABUS_RELATION_LABELS[relation]}</StatusPill>}
      {syllabus.current ? (
        <StatusPill tone="success">Vigente: versión {syllabus.current.number}</StatusPill>
      ) : (
        <StatusPill tone="neutral">Sin versión publicada</StatusPill>
      )}
      {hasDraft && <StatusPill tone="warning">Borrador en curso</StatusPill>}
    </div>
  );
}

function AssociatedNotice({ originName, canManage, onDissociate }) {
  return (
    <ReadOnlyNotice>
      <span className="flex flex-wrap items-center gap-3">
        Lo edita «{originName}». Cada versión que publique llega acá sola.
        {canManage && (
          <Button type="button" variant="outline" size="sm" onClick={onDissociate}>
            Dejar de asociar
          </Button>
        )}
      </span>
    </ReadOnlyNotice>
  );
}

function CurrentVersionNotice({ versionNumber, loading, onCreateDraft }) {
  return (
    <Notice tone="neutral" title={`Estás viendo la versión ${versionNumber}`}>
      <span className="flex flex-wrap items-center gap-3">
        Para cambiarla, creá un borrador a partir de ella.
        <Button type="button" variant="primary" size="sm" loading={loading} onClick={onCreateDraft}>
          Crear borrador
        </Button>
      </span>
    </Notice>
  );
}

function ShownVersionNotice({ versionNumber, onBack }) {
  return (
    <Notice tone="neutral" title={`Versión ${versionNumber} · solo lectura`}>
      <span className="flex flex-wrap items-center gap-3">
        Estás mirando una versión anterior del historial.
        <Button type="button" variant="outline" size="sm" onClick={onBack}>
          Volver al programa actual
        </Button>
      </span>
    </Notice>
  );
}

function AssociateAction({ program, canManage, onAssociate }) {
  if (!canManage || program.isAssociated) return null;
  const ownProgramReason = program.hasCurrent || program.hasDraft ? 'Ya tiene un programa propio y no se puede reemplazar.' : '';
  return (
    <DisabledReason reason={ownProgramReason}>
      <Button type="button" variant="outline" disabled={Boolean(ownProgramReason)} onClick={onAssociate}>
        Asociar a otro programa
      </Button>
    </DisabledReason>
  );
}

function ProgramMoreMenu({ isDirty, onDiscard }) {
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button type="button" variant="outline" size="icon" aria-label="Más acciones del programa">
          <Ellipsis aria-hidden="true" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem disabled={!isDirty} onSelect={onDiscard}>
          Descartar cambios sin guardar
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

function PublishDialog({ open, draftNumber, sharedCount, pending, onOpenChange, onConfirm }) {
  return (
    <ConfirmActionDialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Publicar la versión ${draftNumber}`}
      description="Pasa a ser la versión vigente. Las anteriores quedan en el historial."
      confirmLabel="Publicar"
      confirmVariant="primary"
      pending={pending}
      onConfirm={onConfirm}
    >
      {sharedCount > 0 && (
        <Notice tone="accent">
          Lo comparten {sharedCount} {sharedCount === 1 ? 'materia' : 'materias'}: verán esta versión al publicarla.
        </Notice>
      )}
    </ConfirmActionDialog>
  );
}

function ProgramActionBar({ hasDraft, isDirty, isSaving, isPublishing, publishReason, onSave, onPublishRequest }) {
  const summary = hasDraft ? (isDirty ? 'Cambios sin guardar' : 'Borrador al día') : 'Sin borrador';
  return (
    <StickyActionBar summary={summary} hint="Los cambios quedan en borrador hasta que lo publiques.">
      <Button type="button" variant="outline" loading={isSaving} onClick={onSave}>
        Guardar borrador
      </Button>
      <DisabledReason reason={publishReason}>
        <Button type="button" variant="primary" disabled={Boolean(publishReason)} loading={isPublishing} onClick={onPublishRequest}>
          Publicar
        </Button>
      </DisabledReason>
    </StickyActionBar>
  );
}

export function SyllabusProgramEditor({ owner, canManage, program }) {
  const { syllabus } = program;
  const form = useForm({ defaultValues: syllabusValuesFromVersion(program.shownVersion) });
  const [publishOpen, setPublishOpen] = useState(false);
  const [associationMode, setAssociationMode] = useState(null);

  const isDirty = form.formState.isDirty;
  const units = useWatch({ control: form.control, name: 'units' });
  const untitledUnits = unitsWithoutTitleCount(units);
  const publishReason = syllabusPublishBlockedReason({ hasDraft: program.hasDraft, isDirty, untitledUnits });
  const showEditable = canManage && program.isEditable;

  async function saveDraft(values) {
    const saved = await program.saveValues(values);
    if (saved) form.reset(values);
  }

  async function confirmPublish() {
    const published = await program.publishDraft();
    if (published) setPublishOpen(false);
  }

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <ProgramStatusPills syllabus={syllabus} hasDraft={program.hasDraft} />
        <div className="flex items-center gap-2">
          <AssociateAction program={program} canManage={canManage} onAssociate={() => setAssociationMode('associate')} />
          {canManage && <ProgramMoreMenu isDirty={isDirty} onDiscard={() => form.reset(syllabusValuesFromVersion(program.shownVersion))} />}
        </div>
      </div>

      {program.isAssociated && (
        <AssociatedNotice originName={syllabus.origin?.name ?? ''} canManage={canManage} onDissociate={() => setAssociationMode('dissociate')} />
      )}
      {!canManage && <ReadOnlyNotice>Tu rol puede ver el programa pero no cambiarlo.</ReadOnlyNotice>}
      {program.isViewingVersion && <ShownVersionNotice versionNumber={program.selectedVersionNumber} onBack={program.showCurrentWork} />}
      {program.canStartDraft && (
        <CurrentVersionNotice versionNumber={syllabus.current.number} loading={program.isStartingDraft} onCreateDraft={program.startDraftFromCurrent} />
      )}

      <div className="grid gap-5 lg:grid-cols-[minmax(0,1fr)_18rem]">
        <SyllabusEditorForm form={form} fieldsProfile={owner.fieldsProfile} readOnly={!showEditable} />
        <aside className="flex flex-col gap-4 lg:sticky lg:top-4 lg:self-start">
          <VersionsList
            versions={syllabus.versions}
            currentNumber={syllabus.current?.number ?? null}
            selectedNumber={program.selectedVersionNumber}
            onSelect={program.selectVersion}
          />
        </aside>
      </div>

      {showEditable && (
        <ProgramActionBar
          hasDraft={program.hasDraft}
          isDirty={isDirty}
          isSaving={program.isSaving}
          isPublishing={program.isPublishing}
          publishReason={publishReason}
          onSave={form.handleSubmit(saveDraft)}
          onPublishRequest={() => setPublishOpen(true)}
        />
      )}

      {program.hasDraft && syllabus.draft && (
        <PublishDialog
          open={publishOpen}
          draftNumber={syllabus.draft.number}
          sharedCount={syllabus.sharedByCount}
          pending={program.isPublishing}
          onOpenChange={setPublishOpen}
          onConfirm={confirmPublish}
        />
      )}
      {associationMode === 'associate' && <SyllabusAssociateDialog owner={owner} onClose={() => setAssociationMode(null)} />}
      {associationMode === 'dissociate' && (
        <SyllabusDissociateDialog owner={owner} originName={syllabus.origin?.name ?? ''} onClose={() => setAssociationMode(null)} />
      )}
    </div>
  );
}
