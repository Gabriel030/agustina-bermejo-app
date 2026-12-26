import { useState } from 'react';
import { DisabledReason } from '@/components/DisabledReason';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { useSyllabusProgram } from '@/features/academic-structure/hooks/useSyllabusProgram';
import { formatSyllabusDate, syllabusOriginPhrase } from '@/features/academic-structure/lib/syllabus';
import { SyllabusDissociateDialog } from './SyllabusDissociateDialog';
import { SyllabusEmptyProgram } from './SyllabusEmptyProgram';
import { SyllabusProgramEditor } from './SyllabusProgramEditor';

const VIEW_BLOCKED_REASON = 'Guardá o descartá el borrador antes de volver a la vigente.';

function StatePill({ program }) {
  if (program.isEditing) return <StatusPill tone="warning">{`Borrador · versión ${program.draftNumber}`}</StatusPill>;
  if (program.isViewingVersion) return <StatusPill tone="neutral">{`Versión ${program.selectedVersionNumber} · histórica`}</StatusPill>;
  if (program.hasCurrent) return <StatusPill tone="success">{`Publicado v${program.syllabus.current.number}`}</StatusPill>;
  return <StatusPill tone="neutral">Sin programa</StatusPill>;
}

function SyllabusStatusRow({ program, isDirty }) {
  const showPublishedSince = program.hasCurrent && !program.isEditing && !program.isViewingVersion;
  return (
    <div className="flex flex-wrap items-start justify-between gap-3">
      <div className="flex flex-col gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <StatePill program={program} />
          {program.isAssociated && <StatusPill tone="accent">Asociado</StatusPill>}
        </div>
        {showPublishedSince && (
          <p className="text-size-13 text-ink-soft">{`Vigente desde el ${formatSyllabusDate(program.syllabus.current.publishedAt)}`}</p>
        )}
      </div>
      <div className="flex flex-wrap items-center gap-2">
        {program.isViewingVersion && (
          <DisabledReason reason={isDirty ? VIEW_BLOCKED_REASON : ''}>
            <Button type="button" variant="outline" disabled={isDirty} onClick={() => program.selectVersion(null)}>
              {`Volver a la vigente (v${program.syllabus.current?.number ?? ''})`}
            </Button>
          </DisabledReason>
        )}
        {program.canStartDraft && (
          <Button type="button" variant="primary" loading={program.isStartingDraft} onClick={program.startDraftFromCurrent}>
            Editar programa
          </Button>
        )}
      </div>
    </div>
  );
}

function AssociatedNotice({ owner, program, canManage }) {
  const [isDissociateOpen, setIsDissociateOpen] = useState(false);
  const originName = program.syllabus.origin?.name ?? '';
  const title = originName ? `Programa de ${originName}` : 'Programa asociado';
  return (
    <>
      <Notice tone="neutral" title={title}>
        <span className="flex flex-wrap items-center gap-3">
          {`Es una referencia, no una copia: si cambia allá, cambia acá. Solo lo edita ${syllabusOriginPhrase(owner.kind)}.`}
          {canManage && (
            <Button type="button" variant="outline" size="sm" onClick={() => setIsDissociateOpen(true)}>
              Dejar de usar este programa
            </Button>
          )}
        </span>
      </Notice>
      {isDissociateOpen && <SyllabusDissociateDialog owner={owner} originName={originName} onClose={() => setIsDissociateOpen(false)} />}
    </>
  );
}

function HistoricalVersionNotice({ program }) {
  const publishedAt = program.shownVersion?.publishedAt;
  const publishedText = publishedAt ? `Publicada el ${formatSyllabusDate(publishedAt)}. ` : '';
  return (
    <Notice tone="neutral" title={`Estás viendo la versión ${program.selectedVersionNumber}, que es histórica`}>
      {`${publishedText}No se puede editar: para cambiar el programa, volvé a la vigente y editala.`}
    </Notice>
  );
}

function SyllabusProgramSkeleton() {
  return (
    <div className="flex flex-col gap-5">
      <Skeleton className="h-10 w-72" />
      <div className="grid gap-5 lg:grid-cols-[minmax(0,1fr)_18rem]">
        <Skeleton className="h-96 w-full" />
        <Skeleton className="h-64 w-full" />
      </div>
    </div>
  );
}

function HistoricalVersionBody({ program }) {
  const versionView = program.versionView;
  if (versionView.isError) {
    return (
      <LoadErrorState
        bare
        error={versionView.error}
        onRetry={versionView.refetch}
        resource="la versión"
        description="Revisá tu conexión e intentá de nuevo."
      />
    );
  }
  return <Skeleton className="h-96 w-full" />;
}

function ProgramBody({ owner, canManage, program, onDirtyChange }) {
  if (program.isViewingVersion && (program.versionView.isPending || program.versionView.isError)) {
    return <HistoricalVersionBody program={program} />;
  }
  return (
    <>
      {program.isAssociated && <AssociatedNotice owner={owner} program={program} canManage={canManage} />}
      {program.isViewingVersion && <HistoricalVersionNotice program={program} />}
      {!canManage && !program.isAssociated && <ReadOnlyNotice>Tu rol puede ver el programa pero no cambiarlo.</ReadOnlyNotice>}
      <SyllabusProgramEditor key={program.sourceKey} owner={owner} program={program} onDirtyChange={onDirtyChange} />
    </>
  );
}

export function SyllabusProgramScreen({ owner, canManage }) {
  const program = useSyllabusProgram(owner, canManage);
  const [isDirty, setIsDirty] = useState(false);

  if (program.view.isLoading) return <SyllabusProgramSkeleton />;

  if (program.view.isError || !program.syllabus) {
    return (
      <LoadErrorState
        error={program.view.error}
        onRetry={program.view.refetch}
        resource="el programa"
        description="Revisá tu conexión e intentá de nuevo. Si sigue pasando, avisale a soporte."
        distinguishForbidden
      />
    );
  }

  return (
    <div className="flex flex-col gap-5">
      <SyllabusStatusRow program={program} isDirty={isDirty} />
      {program.isEmpty && !program.isStartingBlank ? (
        <SyllabusEmptyProgram owner={owner} canManage={canManage} onStartBlank={program.startBlankProgram} />
      ) : (
        <ProgramBody owner={owner} canManage={canManage} program={program} onDirtyChange={setIsDirty} />
      )}
    </div>
  );
}
