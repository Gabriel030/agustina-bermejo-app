import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Inbox, TriangleAlert, UserRound, Wallet } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { ChangesTable } from '@/components/ChangesTable';
import { Textarea } from '@/components/ui/textarea';
import {
  REASON_MAX,
  REASON_MIN,
  buildChangeRows,
  isAlreadyInRequestedState,
  isPermanentFailure,
  toWhatsAppChangeRequest,
  whatsAppErrorMessage,
} from './whatsAppApi';
import { useChangeWhatsAppSetting } from './useWhatsApp';
import { Notice } from '@/components/Notice';

function Consequences({ turningOn, dailyLimit }) {
  if (!turningOn) {
    return (
      <ul className="flex flex-col gap-2 text-size-13 text-ink">
        <li className="flex items-start gap-2.5">
          <Inbox className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
          <span>Los envíos por WhatsApp se detienen. Los que ya estaban en cola quedan retenidos y salen si lo volvés a activar. No hay reenvío automático por correo.</span>
        </li>
      </ul>
    );
  }
  return (
    <ul className="flex flex-col gap-2 text-size-13 text-ink">
      <li className="flex items-start gap-2.5">
        <UserRound className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
        <span>Les llega a quienes aceptaron recibir WhatsApp. Lo que quedó retenido sale al activar.</span>
      </li>
      <li className="flex items-start gap-2.5">
        <Wallet className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
        <span>
          Cada mensaje enviado tiene costo con el proveedor. Tope: <b className="tabular-nums">{dailyLimit}</b> por día.
        </span>
      </li>
    </ul>
  );
}

function DialogAlert({ children }) {
  return (
    <Notice tone="danger" role="alert" className="flex items-start gap-2">
      <TriangleAlert className="mt-0.5 size-4 shrink-0 text-danger-ink" aria-hidden="true" />
      <span>{children}</span>
    </Notice>
  );
}

export function WhatsAppApiSettingDialog({ setting, approvedTemplates, onClose, onSaved, onRefresh }) {
  const [reason, setReason] = useState('');
  const mutation = useChangeWhatsAppSetting();
  const turningOn = !setting.enabled;
  const alreadyInState = mutation.isError && isAlreadyInRequestedState(mutation.error);
  const blockedFailure = mutation.isError && !alreadyInState;
  const failure = mutation.isError ? whatsAppErrorMessage(mutation.error) : null;
  const reasonLength = reason.trim().length;
  const reasonValid = reasonLength >= REASON_MIN && reason.length <= REASON_MAX;
  const noApprovedTemplates = turningOn && approvedTemplates === 0;

  function close() {
    mutation.reset();
    onClose();
  }

  function changeReason(value) {
    if (blockedFailure && !isPermanentFailure(mutation.error)) mutation.reset();
    setReason(value);
  }

  function confirm() {
    if (alreadyInState) {
      mutation.reset();
      onRefresh();
      return;
    }
    mutation.mutate(toWhatsAppChangeRequest(setting, reason), {
      onSuccess: () => {
        toast.success(turningOn ? 'WhatsApp activado' : 'WhatsApp desactivado');
        onSaved();
        onClose();
      },
    });
  }

  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && close()}
      title={turningOn ? 'Activar WhatsApp' : 'Desactivar WhatsApp'}
      description="Revisá qué cambia. Queda en el historial con tu motivo."
      confirmLabel={alreadyInState ? 'Recargar y reintentar' : turningOn ? 'Activar' : 'Desactivar'}
      confirmVariant="primary"
      buttonClassName="min-h-11"
      pending={mutation.isPending}
      confirmDisabled={alreadyInState ? false : blockedFailure || !reasonValid}
      onConfirm={confirm}
    >
      <div className="flex flex-col gap-4">
        <ChangesTable rows={buildChangeRows(setting)} />
        <Consequences turningOn={turningOn} dailyLimit={setting.dailyLimit} />
        {noApprovedTemplates && (
          <DialogAlert>
            <b>No hay plantillas aprobadas:</b> activarlo cuesta y no va a salir ningún mensaje. Dejá el motivo.
          </DialogAlert>
        )}
        {failure && <DialogAlert>{failure}</DialogAlert>}
        <div className="flex flex-col gap-1.5">
          <label htmlFor="whatsapp-change-reason" className="text-size-13 font-medium text-ink-soft">
            Motivo
          </label>
          <Textarea
            id="whatsapp-change-reason"
            value={reason}
            onChange={(event) => changeReason(event.target.value)}
            maxLength={REASON_MAX}
            rows={3}
            disabled={mutation.isPending}
            placeholder="Por qué hacés este cambio"
            aria-describedby="whatsapp-change-reason-help"
          />
          <div id="whatsapp-change-reason-help" className="flex justify-between text-size-12 text-ink-faint">
            <span>{reasonLength > 0 && reasonLength < REASON_MIN ? `Mínimo ${REASON_MIN} caracteres` : ''}</span>
            <span aria-live="polite" className="tabular-nums">
              {reason.length}/{REASON_MAX}
            </span>
          </div>
        </div>
      </div>
    </ConfirmActionDialog>
  );
}
