import { Button } from '@/components/ui/button';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Skeleton } from '@/components/Skeleton';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { formatearFecha } from '@/lib/comisiones';
import { useGradePublicationDetail, useGradePublicationHistory } from '../hooks/useGradePublicationInbox';
import { HISTORY_ACTION_LABEL, rowTitle } from '../lib/gradePublicationInbox';

function History({ slot }) {
  const { data, isLoading, isError } = useGradePublicationHistory(slot);
  if (isLoading) return <Skeleton className="h-10 w-full" />;
  if (isError) return <p className="text-size-12-5 text-danger">No pudimos cargar el historial.</p>;
  if (!data?.length) return <p className="text-size-12-5 text-ink-faint">Todavía no hay movimientos.</p>;
  return (
    <ul className="flex flex-col gap-1.5 text-size-12-5 text-ink-soft">
      {data.map((entry) => (
        <li key={`${entry.action}-${entry.occurredAt}`}>
          <b className="text-ink">{HISTORY_ACTION_LABEL[entry.action] ?? entry.action}</b> · {entry.actorName} · {formatearFecha(entry.occurredAt) ?? '—'}
          {entry.reason ? ` · «${entry.reason}»` : ''}
        </li>
      ))}
    </ul>
  );
}

function Grades({ slot }) {
  const { data, isLoading, isError, refetch } = useGradePublicationDetail(slot);
  if (isLoading) {
    return (
      <div className="flex flex-col gap-2" aria-busy="true" aria-label="Cargando notas">
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
      </div>
    );
  }
  if (isError) {
    return (
      <div role="alert" className="flex flex-col items-start gap-2 text-size-13 text-danger">
        No pudimos cargar las notas.
        <Button type="button" variant="outline" onClick={() => refetch()} className="min-h-11 md:min-h-8">
          Reintentar
        </Button>
      </div>
    );
  }
  const scores = data.map((row) => Number(String(row.score).replace(',', '.'))).filter((value) => Number.isFinite(value));
  const average = scores.length ? (scores.reduce((sum, value) => sum + value, 0) / scores.length).toFixed(1).replace('.', ',') : '—';
  return (
    <div className="flex flex-col gap-3">
      <div className="flex gap-6 text-size-13 text-ink-soft">
        <span>
          Notas <b className="text-ink">{data.length}</b>
        </span>
        <span>
          Promedio <b className="text-ink">{average}</b>
        </span>
      </div>
      <div className="max-h-80 overflow-auto rounded-card border border-border">
        <Table>
          <caption className="sr-only">Notas de la evaluación</caption>
          <TableHeader>
            <TableRow>
              <TableHead scope="col">Alumno</TableHead>
              <TableHead scope="col">Nota</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {data.map((row) => (
              <TableRow key={row.dni}>
                <TableCell>{row.studentName}</TableCell>
                <TableCell className="tabular-nums">{row.score}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
    </div>
  );
}

export function GradePublicationDetailSheet({ row, onClose, onPublish, onReturn }) {
  return (
    <Sheet open={Boolean(row)} onOpenChange={(open) => !open && onClose()}>
      <SheetContent className="flex w-full flex-col gap-4 overflow-auto sm:max-w-lg">
        {row && (
          <>
            <SheetHeader>
              <SheetTitle>{rowTitle(row)}</SheetTitle>
              <SheetDescription>
                {row.sectionName} · enviada por {row.submittedByName} {formatearFecha(row.submittedAt) ?? ''}
              </SheetDescription>
            </SheetHeader>
            <Grades slot={row} />
            <section className="flex flex-col gap-2">
              <h3 className="text-size-14 font-semibold text-ink">Historial</h3>
              <History slot={row} />
            </section>
            <SheetFooter className="flex-row justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => onReturn(row)} className="min-h-11 md:min-h-8">
                Devolver al docente
              </Button>
              <Button type="button" variant="primary" onClick={() => onPublish(row)} className="min-h-11 md:min-h-8">
                Publicar
              </Button>
            </SheetFooter>
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}
