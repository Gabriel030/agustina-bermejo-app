import { useState } from 'react';
import { History } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Textarea } from '@/components/ui/textarea';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { Stepper } from '@/components/Stepper';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { cn } from '@/lib/utils';
import { BillingRecipientEditor } from './BillingRecipientEditor';
import { buildRecipientChangeRows, REASON_MAX, toChangeRequest } from './billingRecipient';
import { useChangeStudentBillingRecipient } from './useBillingRecipient';
import { useBillingRecipientDraft } from './useBillingRecipientDraft';

const STEPS = [
  { key: 'edit', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];
const ACTION_BUTTON = 'min-h-11 md:min-h-0';

export function StudentBillingRecipientSheet({ studentId, recipient, identity, subtitle, onClose }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const form = useBillingRecipientDraft(recipient);
  const change = useChangeStudentBillingRecipient(studentId);
  const [step, setStep] = useState('edit');
  const [reason, setReason] = useState('');
  const [serverError, setServerError] = useState(null);
  const confirming = step === 'confirm';

  function handleReview() {
    if (!form.isValid) {
      form.revealErrors();
      return;
    }
    setServerError(null);
    setStep('confirm');
  }

  async function handleConfirm() {
    try {
      await change.mutateAsync(toChangeRequest(form.draft, reason));
    } catch (failure) {
      setServerError(describeError(failure).message);
      return;
    }
    toast.success('Datos de facturación actualizados. Quedó registrado en el historial con tu nombre.');
    onClose();
  }

  return (
    <Sheet open onOpenChange={(open) => !open && !change.isPending && onClose()}>
      <SheetContent side={compact ? 'bottom' : 'right'} className={cn('overflow-y-auto p-4', compact && 'max-h-[88vh] rounded-t-control')}>
        <SheetHeader>
          <SheetTitle>Editar datos de facturación</SheetTitle>
          <SheetDescription>{subtitle}</SheetDescription>
        </SheetHeader>
        <Stepper pasos={STEPS} pasoActual={step} />

        {!confirming && (
          <div className="flex flex-col gap-4">
            <BillingRecipientEditor
              idPrefix="student-billing"
              groupLabel="Se factura a"
              compact
              emailHint="Los avisos de deuda siguen llegando solo al alumno."
              draft={form.draft}
              errors={form.errors}
              showRequiredErrors={form.showRequiredErrors}
              onChange={form.change}
              selfOption={{ title: 'Al alumno, con su DNI' }}
              thirdPartyOption={{ title: 'Otra persona o empresa' }}
            />
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" className={ACTION_BUTTON} onClick={onClose}>
                Cancelar
              </Button>
              <Button type="button" variant="primary" className={ACTION_BUTTON} disabled={form.changeCount === 0} onClick={handleReview}>
                Revisar cambios
              </Button>
            </div>
          </div>
        )}

        {confirming && (
          <div className="flex flex-col gap-4">
            <ChangesTable rows={buildRecipientChangeRows(recipient, form.draft, identity)} />
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="student-billing-reason" className="text-size-13 font-bold">
                Motivo del cambio <span className="font-normal text-ink-faint">(opcional)</span>
              </Label>
              <Textarea id="student-billing-reason" rows={3} maxLength={REASON_MAX} value={reason} onChange={(event) => setReason(event.target.value)} />
              <div className="text-right text-xs tabular-nums text-ink-faint" aria-live="polite">
                {reason.length}/{REASON_MAX}
              </div>
            </div>
            <Notice tone="neutral" icon={History}>
              Queda registrado quién lo cambió, cuándo y qué valores tenía. Los pagos ya registrados conservan sus datos.
            </Notice>
            {serverError && (
              <p role="alert" className="text-size-13 font-semibold text-danger">
                {serverError}
              </p>
            )}
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" className={ACTION_BUTTON} disabled={change.isPending} onClick={() => setStep('edit')}>
                Volver a editar
              </Button>
              <Button type="button" variant="primary" className={ACTION_BUTTON} loading={change.isPending} onClick={handleConfirm}>
                Confirmar y guardar
              </Button>
            </div>
          </div>
        )}
      </SheetContent>
    </Sheet>
  );
}
