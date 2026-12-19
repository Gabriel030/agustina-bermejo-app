import { useState } from 'react';
import { Lock } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { InfoTip } from '@/components/InfoTip';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { Textarea } from '@/components/ui/textarea';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { describeError } from '@/api/describeError';
import {
  useMirrorExternalPayer,
  useMirrorExternalPayerStatus,
  useMarkMirrorExternalPayer,
  useUnmarkMirrorExternalPayer,
} from '@/features/identity/hooks/useMirrorExternalPayer';
import { useInscripcionesACarrera } from '@/features/identity/hooks/useMatriculaAlumno';

const MIN_REASON = 10;
const ALL_SCOPE = 'ALL';

export const MIRROR_EXTERNAL_PAYER_HELP =
  'Marca al alumno que ya paga por otro medio. Hoy solo informa: no crea facturas, pagos ni asientos, no genera ni bloquea deuda y no cambia los avisos de mora. Es reversible: quitar la marca la termina y queda en el historial con quién y cuándo. Con facturación completa no se puede marcar ni quitar.';

function formatDate(value) {
  if (!value) return '—';
  const [year, month, day] = String(value).slice(0, 10).split('-');
  return `${day}/${month}/${year}`;
}

function scopeLabel(mark) {
  return mark.programName ?? (mark.programEnrollmentId ? `Carrera ${mark.programEnrollmentId}` : 'Todas sus carreras');
}

function MarkDialog({ studentId, mode, activeMarks, programs, onClose }) {
  const marking = mode === 'mark';
  const mark = useMarkMirrorExternalPayer(studentId);
  const unmark = useUnmarkMirrorExternalPayer(studentId);
  const pending = marking ? mark.isPending : unmark.isPending;
  const [reason, setReason] = useState('');
  const [scope, setScope] = useState(marking ? ALL_SCOPE : String(activeMarks[0]?.id ?? ''));
  const [error, setError] = useState(null);
  const reasonValid = reason.trim().length >= MIN_REASON;
  const showMarkScope = marking && programs.length > 1;
  const showUnmarkScope = !marking && activeMarks.length > 1;

  async function handleSubmit(event) {
    event.preventDefault();
    if (!reasonValid || pending) return;
    setError(null);
    try {
      if (marking) {
        await mark.mutateAsync({ programEnrollmentId: scope === ALL_SCOPE ? null : Number(scope), reason: reason.trim() });
      } else {
        await unmark.mutateAsync({ markId: scope, reason: reason.trim() });
      }
      toast.success(marking ? 'Marca registrada.' : 'Marca quitada.');
      onClose();
    } catch (caught) {
      setError(describeError(caught).message);
    }
  }

  return (
    <Dialog open onOpenChange={(open) => !open && !pending && onClose()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{marking ? 'Marcar como «Paga por fuera»' : 'Quitar la marca «Paga por fuera»'}</DialogTitle>
        </DialogHeader>
        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <p className="text-size-13 text-ink-soft">
            {marking ? 'Queda en el historial con tu nombre.' : 'La marca queda en el historial como terminada.'}
            <InfoTip className="ml-1 align-middle">{MIRROR_EXTERNAL_PAYER_HELP}</InfoTip>
          </p>
          {showMarkScope && (
            <div className="flex flex-col gap-1">
              <label htmlFor="mirror-scope" className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Alcance</label>
              <Select value={scope} onValueChange={setScope}>
                <SelectTrigger id="mirror-scope" className="h-10"><SelectValue /></SelectTrigger>
                <SelectContent>
                  <SelectItem value={ALL_SCOPE}>Todas sus carreras</SelectItem>
                  {programs.map((program) => (
                    <SelectItem key={program.id} value={String(program.id)}>{program.programName}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          )}
          {showUnmarkScope && (
            <div className="flex flex-col gap-1">
              <label htmlFor="mirror-scope" className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Marca a quitar</label>
              <Select value={scope} onValueChange={setScope}>
                <SelectTrigger id="mirror-scope" className="h-10"><SelectValue /></SelectTrigger>
                <SelectContent>
                  {activeMarks.map((active) => (
                    <SelectItem key={active.id} value={String(active.id)}>{scopeLabel(active)}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          )}
          <div className="flex flex-col gap-1">
            <label htmlFor="mirror-reason" className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Motivo</label>
            <Textarea
              id="mirror-reason"
              value={reason}
              onChange={(event) => setReason(event.target.value)}
              maxLength={500}
              rows={3}
              placeholder={marking ? 'Ej.: paga por transferencia al contador' : 'Ej.: pasó a pagar con el instituto'}
            />
            <p className="text-size-12 text-ink-faint">{reason.trim().length}/{MIN_REASON} caracteres como mínimo</p>
            {error && <p role="alert" className="text-size-12-5 text-danger">{error}</p>}
          </div>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose} disabled={pending}>Cancelar</Button>
            <Button type="submit" variant="primary" loading={pending} disabled={!reasonValid}>{marking ? 'Marcar' : 'Quitar marca'}</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

function History({ marks }) {
  if (!marks.length) {
    return <EmptyState title="Sin marcas" description="Cuando se marque o se quite, queda acá." />;
  }
  return (
    <>
      <div className="hidden overflow-x-auto md:block">
        <Table className="w-full min-w-[720px] text-left text-size-13">
          <TableHeader>
            <TableRow className="text-size-11 uppercase tracking-widest text-ink-faint">
              <TableHead className="font-bold">Estado</TableHead>
              <TableHead className="font-bold">Alcance</TableHead>
              <TableHead className="font-bold">Marcada</TableHead>
              <TableHead className="font-bold">Motivo</TableHead>
              <TableHead className="font-bold">Quitada</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {marks.map((mark) => (
              <TableRow key={mark.id}>
                <TableCell><StatusPill tone={mark.active ? 'success' : 'neutral'} dot>{mark.active ? 'Vigente' : 'Terminada'}</StatusPill></TableCell>
                <TableCell>{scopeLabel(mark)}</TableCell>
                <TableCell>{formatDate(mark.markedAt)}<span className="block text-size-12 text-ink-faint">{mark.markedByName}</span></TableCell>
                <TableCell className="max-w-[34ch] text-pretty">{mark.reason}</TableCell>
                <TableCell>
                  {mark.active ? '—' : (
                    <>
                      {formatDate(mark.endedAt)}
                      <span className="block text-size-12 text-ink-faint">{mark.endedByName}</span>
                      <span className="block text-size-12 text-ink-faint">{mark.endReason}</span>
                    </>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
      <ul className="flex flex-col gap-2.5 md:hidden">
        {marks.map((mark) => (
          <li key={mark.id} className="flex flex-col gap-1.5 rounded-control border border-border p-3">
            <div className="flex items-center justify-between gap-2">
              <StatusPill tone={mark.active ? 'success' : 'neutral'} dot>{mark.active ? 'Vigente' : 'Terminada'}</StatusPill>
              <small className="text-ink-faint">{scopeLabel(mark)}</small>
            </div>
            <p className="text-size-13">{mark.reason}</p>
            <small className="text-ink-faint">Marcada {formatDate(mark.markedAt)} · {mark.markedByName}</small>
            {!mark.active && (
              <small className="text-ink-faint">Quitada {formatDate(mark.endedAt)} · {mark.endedByName}. {mark.endReason}</small>
            )}
          </li>
        ))}
      </ul>
    </>
  );
}

export function MirrorExternalPayerCard({ studentId }) {
  const overview = useMirrorExternalPayer(studentId);
  const programsQuery = useInscripcionesACarrera(studentId);
  const [dialog, setDialog] = useState(null);

  if (overview.isLoading) {
    return <Card className="p-4" aria-busy="true"><Skeleton rows={3} /></Card>;
  }
  if (overview.isError) {
    return <Card className="p-4"><LoadErrorState bare error={overview.error} onRetry={() => overview.refetch()} resource="la marca de pago por fuera" /></Card>;
  }

  const { markingAvailable, marks } = overview.data;
  const activeMarks = marks.filter((mark) => mark.active);
  const hasActive = activeMarks.length > 0;
  const programs = programsQuery.data ?? [];
  const label = hasActive ? 'Quitar la marca «Paga por fuera»' : 'Marcar como «Paga por fuera»';

  return (
    <>
      <Card className="flex flex-col gap-3 p-4" aria-label="Paga por fuera">
        <div className="flex items-start justify-between gap-4">
          <div className="flex min-w-0 flex-col gap-1.5">
            <h3 className="flex items-center gap-1 text-size-11 font-bold uppercase tracking-widest text-ink-faint">
              Paga por fuera
              <InfoTip>{MIRROR_EXTERNAL_PAYER_HELP}</InfoTip>
            </h3>
            {markingAvailable && (
              <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-size-13 text-ink-soft">
                {hasActive ? (
                  <>
                    <StatusPill tone="success" dot>Vigente</StatusPill>
                    <span>{activeMarks.map(scopeLabel).join(' y ')}</span>
                    <span>desde {formatDate(activeMarks[0].markedAt)}</span>
                    <span>{activeMarks[0].markedByName}</span>
                  </>
                ) : (
                  <span>No está marcado.</span>
                )}
              </div>
            )}
          </div>
          {markingAvailable && (
            <Switch
              checked={hasActive}
              aria-label={label}
              onCheckedChange={() => setDialog(hasActive ? 'unmark' : 'mark')}
            />
          )}
        </div>
        {!markingAvailable && (
          <Notice tone="neutral" icon={Lock}>
            <b>No aplica con facturación activa.</b> Con facturación completa la marca no se puede cargar ni quitar. Las que ya existen quedan en el historial.
          </Notice>
        )}
      </Card>
      {(marks.length > 0 || markingAvailable) && (
        <Card className="flex flex-col gap-3 p-4" aria-label="Historial de marcas">
          <h3 className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Historial de marcas</h3>
          <History marks={marks} />
        </Card>
      )}
      {dialog && (
        <MarkDialog studentId={studentId} mode={dialog} activeMarks={activeMarks} programs={programs} onClose={() => setDialog(null)} />
      )}
    </>
  );
}

export function PaidExternallyPill({ studentId, enabled = true }) {
  const status = useMirrorExternalPayerStatus(studentId, { enabled });
  if (!status.data?.paidExternally) return null;
  return <StatusPill tone="accent">Paga por fuera</StatusPill>;
}
