import { useState } from 'react';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { formatearFecha } from '@/lib/comisiones';
import { useAuthorizeGradeChange, useExamBoardGradeChanges, useRejectGradeChange } from '../hooks/useExamBoardGradeChanges';
import { GRADE_CHANGE_STATUS, boardCorrections, describeGradeChange } from '../lib/examBoardGradeChanges';
import { RejectGradeChangeDialog } from './RejectGradeChangeDialog';

function resolutionText(change) {
  if (change.status === 'REJECTED') {
    const reason = change.resolutionReason ? `: ${change.resolutionReason}` : '';
    return `Rechazada por ${change.resolvedByName ?? 'Dirección'}${reason}`;
  }
  return change.resolvedByName ? `Autorizada por ${change.resolvedByName}` : null;
}

function CorrectionItem({ change, canAuthorize, busy, onAuthorize, onReject }) {
  const status = GRADE_CHANGE_STATUS[change.status];
  const resolution = resolutionText(change);
  const pending = change.status === 'PENDING_AUTHORIZATION';
  return (
    <li className="flex flex-col gap-2 py-3 text-size-13 first:pt-0 last:pb-0 md:flex-row md:items-start md:gap-3">
      <time className="min-w-24 shrink-0 text-size-12-5 text-ink-faint">{formatearFecha(change.changedAt)}</time>
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <span className="flex flex-wrap items-center gap-x-2 gap-y-1 text-ink">
          {status && <StatusPill tone={status.tone}>{status.label}</StatusPill>}
          <b className="font-semibold">{change.studentName}</b>
          <span>{describeGradeChange(change)}</span>
          {change.actorName && <span className="text-ink-soft">{`· ${change.actorName}`}</span>}
        </span>
        {change.reason && <span className="text-size-12-5 text-ink-soft">{change.reason}</span>}
        {resolution && <span className="text-size-12-5 text-ink-soft">{resolution}</span>}
      </div>
      {pending && canAuthorize && (
        <div className="flex flex-wrap gap-2">
          <Button type="button" variant="primary" size="sm" disabled={busy} aria-label={`Autorizar la corrección de ${change.studentName}`} onClick={() => onAuthorize(change)} className="min-h-11 md:min-h-8">
            Autorizar
          </Button>
          <Button type="button" variant="outline" size="sm" disabled={busy} aria-label={`Rechazar la corrección de ${change.studentName}`} onClick={() => onReject(change)} className="min-h-11 md:min-h-8">
            Rechazar
          </Button>
        </div>
      )}
    </li>
  );
}

export function ExamBoardCorrectionsCard({ boardId, closed, canAuthorize }) {
  const query = useExamBoardGradeChanges(boardId);
  const authorize = useAuthorizeGradeChange(boardId);
  const reject = useRejectGradeChange(boardId);
  const [rejecting, setRejecting] = useState(null);

  if (query.isError) return <LoadErrorState error={query.error} resource="las correcciones" onRetry={() => query.refetch()} />;
  if (query.isLoading) return <Skeleton className="h-24" />;
  const corrections = boardCorrections(query.data ?? []);
  if (!corrections.length && !closed) return null;

  function authorizeChange(change) {
    authorize.mutate(change.id, {
      onSuccess: () => toast.success(`Se autorizó la corrección de ${change.studentName}.`),
      onError: (error) => toast.error(describeError(error).message),
    });
  }

  function rejectChange(change, reason) {
    reject.mutate(
      { changeId: change.id, reason },
      {
        onSuccess: () => {
          toast.success(`Se rechazó la corrección de ${change.studentName}.`);
          setRejecting(null);
        },
        onError: (error) => toast.error(describeError(error).message),
      },
    );
  }

  return (
    <Card className="flex flex-col gap-3 p-4">
      <h3 className="font-heading text-size-16 font-semibold text-ink">Correcciones</h3>
      {corrections.length ? (
        <ul className="flex flex-col divide-y divide-border">
          {corrections.map((change) => (
            <CorrectionItem
              key={change.id}
              change={change}
              canAuthorize={canAuthorize}
              busy={authorize.isPending || reject.isPending}
              onAuthorize={authorizeChange}
              onReject={setRejecting}
            />
          ))}
        </ul>
      ) : (
        <p className="text-size-13 text-ink-soft">Todavía no hay correcciones en esta mesa.</p>
      )}
      <RejectGradeChangeDialog key={rejecting?.id ?? 'none'} change={rejecting} sending={reject.isPending} onClose={() => setRejecting(null)} onConfirm={(reason) => rejectChange(rejecting, reason)} />
    </Card>
  );
}
