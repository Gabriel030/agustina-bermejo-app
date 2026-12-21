import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { useClassSessionRevisions } from '@/features/attendance/hooks/useClassBook';
import { formatRevisionMoment } from '@/features/attendance/lib/classBook';

function RevisionLine({ label, value }) {
  return (
    <p className="whitespace-pre-line text-size-13 text-ink-soft">
      {label}: {value ? `«${value}»` : 'sin cargar'}
    </p>
  );
}

function RevisionItem({ revision }) {
  const topicChanged = revision.previousTopic !== revision.newTopic;
  const observationsChanged = (revision.previousObservations ?? '') !== (revision.newObservations ?? '');
  return (
    <li className="flex flex-col gap-0.5 rounded-control border border-border px-3 py-2.5">
      <span className="text-size-12 text-ink-faint">
        <span className="tabular-nums">{formatRevisionMoment(revision.editedAt)}</span> · {revision.author}
      </span>
      {topicChanged && <RevisionLine label="Antes" value={revision.previousTopic} />}
      {observationsChanged && <RevisionLine label="Observaciones antes" value={revision.previousObservations} />}
      {revision.reason && <RevisionLine label="Motivo" value={revision.reason} />}
    </li>
  );
}

function RevisionsBody({ revisions }) {
  if (revisions.isLoading) {
    return (
      <div aria-busy="true" className="flex flex-col gap-2">
        <span className="sr-only">Cargando el historial de correcciones</span>
        <Skeleton className="h-20 w-full" />
        <Skeleton className="h-20 w-full" />
      </div>
    );
  }
  if (revisions.isError) {
    if (revisions.error?.status === 403) {
      return <EmptyState variant="forbidden" title="No tenés acceso al historial" description="Lo ven el docente de la comisión y el personal del instituto." />;
    }
    return <LoadErrorState error={revisions.error} onRetry={() => revisions.refetch()} resource="el historial" bare />;
  }
  const items = revisions.data ?? [];
  if (items.length === 0) {
    return <p className="text-size-13 text-ink-faint">Sin correcciones.</p>;
  }
  return (
    <ul className="flex flex-col gap-2" aria-label="Correcciones">
      {items.map((revision, index) => (
        <RevisionItem key={`${revision.editedAt}-${index}`} revision={revision} />
      ))}
    </ul>
  );
}

export function ClassSessionRevisions({ type, sectionId, classDate }) {
  const revisions = useClassSessionRevisions(type, sectionId, classDate);
  return (
    <section className="flex flex-col gap-3 border-t border-border pt-4" aria-labelledby="class-session-revisions-title">
      <h3 id="class-session-revisions-title" className="font-heading text-size-14 font-bold text-ink">Correcciones</h3>
      <RevisionsBody revisions={revisions} />
    </section>
  );
}
