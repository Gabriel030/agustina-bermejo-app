import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import {
  useCancelCourseWithdrawalRequest,
  useOwnCourseWithdrawalRequests,
  useRequestCourseWithdrawal,
} from '@/features/enrollment/hooks/useCourseWithdrawalRequests';
import { formatearFecha } from '@/lib/comisiones';

const REASON_LIMIT = 500;

function RequestDialog({ courseName, pending, onClose, onSubmit }) {
  const [reason, setReason] = useState('');
  return (
    <Dialog open onOpenChange={(open) => !open && !pending && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{`¿Pedir la baja de ${courseName}?`}</DialogTitle>
          <DialogDescription>
            El instituto tiene que confirmarla. Hasta entonces seguís inscripto y las cuotas siguen como hasta ahora.
          </DialogDescription>
        </DialogHeader>
        <div className="flex flex-col gap-1">
          <Label htmlFor="withdrawal-request-reason">Motivo (opcional)</Label>
          <Textarea
            id="withdrawal-request-reason"
            rows={3}
            maxLength={REASON_LIMIT}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
          />
        </div>
        <DialogFooter>
          <Button variant="outline" disabled={pending} onClick={onClose}>
            Cancelar
          </Button>
          <Button variant="destructive" loading={pending} onClick={() => onSubmit(reason.trim())}>
            Enviar pedido
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

export function CourseWithdrawalRequestPanel({ enrollment }) {
  const requests = useOwnCourseWithdrawalRequests(enrollment.id);
  const send = useRequestCourseWithdrawal(enrollment.id);
  const cancel = useCancelCourseWithdrawalRequest();
  const [dialogOpen, setDialogOpen] = useState(false);
  const [sendError, setSendError] = useState(null);

  if (requests.isLoading) return null;
  if (requests.isError) {
    return (
      <div role="alert" className="flex flex-wrap items-center gap-3 rounded-card bg-tone-danger-bg px-4 py-3 text-size-13 text-tone-danger-fg">
        <span>No pudimos saber si tenés un pedido de baja.</span>
        <Button variant="outline" className="min-h-11" onClick={() => requests.refetch()}>
          Reintentar
        </Button>
      </div>
    );
  }

  const latest = requests.data?.[0];
  const isPending = latest?.status === 'PENDING';

  function submit(reason) {
    setSendError(null);
    send.mutate(reason, {
      onSuccess: () => setDialogOpen(false),
      onError: (error) => {
        setDialogOpen(false);
        setSendError(describeError(error).message);
      },
    });
  }

  function cancelRequest() {
    cancel.mutate(latest?.id, {
      onSuccess: () => toast.success('Pedido cancelado'),
      onError: (error) => toast.error(describeError(error).message),
    });
  }

  return (
    <div className="flex flex-col gap-3">
      {sendError && (
        <div role="alert" className="rounded-card bg-tone-danger-bg px-4 py-3 text-size-13 text-tone-danger-fg">
          {`No pudimos enviar el pedido. No cambió nada en tu inscripción. ${sendError}`}
        </div>
      )}
      {isPending && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-card bg-tone-warning-bg px-4 py-3 text-size-13 text-tone-warning-fg">
          <p>
            <strong>{`Pediste la baja el ${formatearFecha(latest.requestedAt)}.`}</strong> Está esperando confirmación del
            instituto. Mientras tanto seguís inscripto y las cuotas siguen como hasta ahora.
          </p>
          <Button variant="outline" className="min-h-11" loading={cancel.isPending} onClick={cancelRequest}>
            Cancelar el pedido
          </Button>
        </div>
      )}
      {latest?.status === 'REJECTED' && (
        <div className="rounded-card bg-tone-danger-bg px-4 py-3 text-size-13 text-tone-danger-fg">
          <strong>El instituto no confirmó tu pedido de baja.</strong> {`Motivo: «${latest.rejectionReason}».`}
        </div>
      )}
      {!isPending && (
        <Button variant="outline" className="min-h-11 self-end text-tone-danger-fg" onClick={() => setDialogOpen(true)}>
          Pedir la baja
        </Button>
      )}
      {dialogOpen && (
        <RequestDialog courseName={enrollment.courseName} pending={send.isPending} onClose={() => setDialogOpen(false)} onSubmit={submit} />
      )}
    </div>
  );
}
