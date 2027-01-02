import { useState } from 'react';
import { Link } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { ChangesTable } from '@/components/ChangesTable';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { useCourseSuspensionPreview, useSuspendCourse } from '@/features/academic-structure/hooks/useEditionEditing';
import { suspensionRows } from '@/features/academic-structure/lib/suspensionRows';

export function SuspendCourseDialog({ cycleId, open, onClose }) {
  const [step, setStep] = useState('reason');
  const [reason, setReason] = useState('');
  const reviewing = step === 'review';
  const preview = useCourseSuspensionPreview(cycleId, open && reviewing);
  const suspend = useSuspendCourse();
  const blocked = preview.data?.blockedInvoices > 0;

  function dismiss() {
    setStep('reason');
    setReason('');
    suspend.reset();
    onClose();
  }

  async function confirm() {
    if (!reviewing) {
      setStep('review');
      return;
    }
    try {
      await suspend.mutateAsync({ cycleId, reason: reason.trim() });
      toast.success('Comisión suspendida');
      dismiss();
    } catch {
      setStep('review');
    }
  }

  return (
    <ConfirmActionDialog
      open={open}
      onOpenChange={(next) => !next && dismiss()}
      title="Suspender comisión"
      description={reviewing
        ? 'Paso 2 de 2: revisá los cambios. No se puede deshacer.'
        : 'Paso 1 de 2: contá por qué. Antes de suspender, buscá un reemplazo.'}
      confirmLabel={reviewing ? 'Suspender comisión' : 'Revisar'}
      confirmVariant={reviewing ? 'destructive' : 'primary'}
      confirmDisabled={!reason.trim() || (reviewing && (!preview.data || blocked))}
      pending={suspend.isPending}
      onConfirm={(event) => {
        event.preventDefault();
        confirm();
      }}
    >
      {!reviewing && (
        <label className="flex flex-col gap-1.5 text-size-13 text-ink">
          Motivo
          <Textarea maxLength={300} value={reason} onChange={(event) => setReason(event.target.value)} />
        </label>
      )}
      {reviewing && preview.isLoading && <Skeleton className="h-[120px] w-full rounded-control" />}
      {reviewing && preview.isError && <LoadErrorState error={preview.error} onRetry={preview.refetch} resource="los cambios" />}
      {reviewing && preview.data && (
        <div className="flex flex-col gap-3">
          <ChangesTable rows={suspensionRows(preview.data)} />
          {preview.data.billingEnabled && (
            <p className="text-size-12 text-ink-faint">
              Los meses cursados no se devuelven. El saldo a favor sirve para otro curso o lo devuelve administración.
            </p>
          )}
          {blocked && (
            <Notice tone="warning" role="alert">
              Hay {preview.data.blockedInvoices} cuota(s) por dictar con un comprobante en revisión, un pedido pendiente o un pago parcial.{' '}
              <Link className="font-semibold underline" to="/aprobaciones/facturacion">Resolvelas en Aprobaciones</Link> o en Cobranzas y
              volvé a suspender.
            </Notice>
          )}
        </div>
      )}
      {suspend.isError && <Notice tone="danger" role="alert">{describeError(suspend.error).message}</Notice>}
    </ConfirmActionDialog>
  );
}
