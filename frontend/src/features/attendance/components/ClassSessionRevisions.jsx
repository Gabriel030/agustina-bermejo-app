import { History } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { useClassSessionRevisions } from '@/features/attendance/hooks/useClassBook';
import { formatRevisionMoment } from '@/features/attendance/lib/classBook';

function RevisionChange({ label, before, after }) {
  return (
    <div className="flex flex-col gap-1">
      <span className="text-size-12 font-semibold text-ink-soft">{label}</span>
      <dl className="grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-size-13">
        <dt className="text-ink-faint">Antes</dt>
        <dd className="whitespace-pre-line text-ink-soft">{before || 'Sin cargar'}</dd>
        <dt className="text-ink-faint">Después</dt>
        <dd className="whitespace-pre-line text-ink">{after || 'Sin cargar'}</dd>
      </dl>
    </div>
  );
}

function RevisionItem({ revision }) {
  const topicChanged = revision.previousTopic !== revision.newTopic;
  const observationsChanged = (revision.previousObservations ?? '') !== (revision.newObservations ?? '');
  return (
    <li className="flex flex-col gap-2 rounded-control border border-border p-3">
      <div className="flex items-center justify-between gap-2 text-size-12-5 text-ink-faint">
        <span className="tabular-nums">{formatRevisionMoment(revision.editedAt)}</span>
        <span>{revision.author}</span>
      </div>
      {topicChanged && <RevisionChange label="Tema dictado" before={revision.previousTopic} after={revision.newTopic} />}
      {observationsChanged && <RevisionChange label="Observaciones" before={revision.previousObservations} after={revision.newObservations} />}
      {revision.reason && (
        <div className="flex flex-col gap-1">
          <span className="text-size-12 font-semibold text-ink-soft">Motivo</span>
          <p className="whitespace-pre-wrap border-l-[3px] border-primary pl-3 text-size-13 text-ink-soft">{revision.reason}</p>
        </div>
      )}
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
    return <EmptyState icon={History} title="Todavía no hay correcciones" description="Cada corrección del tema queda registrada acá con su motivo." />;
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
      <h3 id="class-session-revisions-title" className="font-heading text-size-14 font-bold text-ink">Historial de correcciones</h3>
      <RevisionsBody revisions={revisions} />
    </section>
  );
}
