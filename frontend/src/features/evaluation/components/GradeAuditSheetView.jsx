import { useState } from 'react';
import { ArrowDown, ArrowUp } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { useGradeItemAudit } from '../hooks/useGradeCorrection';
import { formatAuditDate, sortAuditNewestFirst } from '../lib/gradeCorrection';
import { formatScore, gradeColumnLabel } from '../lib/gradeGrid';

export function GradeAuditSheetView({ student, column, cell, onBack }) {
  const { data, isLoading, isError, refetch } = useGradeItemAudit(cell.gradeItemId);
  const [ascending, setAscending] = useState(false);
  const label = gradeColumnLabel(column);
  const corrections = sortAuditNewestFirst((data ?? []).filter((entry) => entry.kind === 'CORRECTION'));
  const entries = ascending ? [...corrections].reverse() : corrections;
  const SortIcon = ascending ? ArrowUp : ArrowDown;

  return (
    <div className="flex flex-col gap-4">
      <Button variant="link" size="inline" type="button" onClick={onBack} className="w-fit text-left text-size-13 font-semibold">
        {`← ${student.lastname}, ${student.name}`}
      </Button>
      <div>
        <h3 className="font-heading text-size-17 font-semibold text-ink">{`Historial · ${label}`}</h3>
        <p className="text-size-12-5 text-ink-faint">Correcciones de esta nota</p>
      </div>
      {isLoading ? (
        <div aria-busy="true" aria-label="Cargando historial" className="flex flex-col gap-2">
          <Skeleton className="h-16 w-full" />
          <Skeleton className="h-16 w-full" />
        </div>
      ) : isError ? (
        <LoadErrorState resource="el historial" onRetry={() => refetch()} bare />
      ) : entries.length === 0 ? (
        <EmptyState title="Esta nota no tiene correcciones" />
      ) : (
        <>
          <Button type="button" variant="ghost" size="sm" className="min-h-11 md:min-h-7 w-fit" aria-label="Ordenar por fecha" onClick={() => setAscending((current) => !current)}>
            Fecha
            <SortIcon aria-hidden="true" className="size-3.5" />
          </Button>
          <ul className="flex flex-col gap-2">
            {entries.map((entry) => (
              <li key={entry.id} className="flex flex-col gap-1 rounded-control border border-border p-3">
                <div className="flex items-center justify-between gap-2 text-size-12-5 text-ink-faint">
                  <span>{formatAuditDate(entry.changedAt)}</span>
                  <span>Dirección</span>
                </div>
                <div className="text-size-14 font-semibold text-ink">{`${formatScore(entry.previousScore)} → ${formatScore(entry.newScore)}`}</div>
                <p className="whitespace-pre-wrap text-size-13 text-ink-soft">{entry.reason}</p>
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  );
}
