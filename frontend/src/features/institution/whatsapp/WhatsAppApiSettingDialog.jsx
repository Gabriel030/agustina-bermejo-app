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
  toDailyLimitRequest,
  toWhatsAppChangeRequest,
  whatsAppErrorMessage,
} from './whatsAppApi';
import { useChangeWhatsAppDailyLimit, useChangeWhatsAppSetting } from './useWhatsApp';
import { Notice } from '@/components/Notice';

function Consequences({ toggled, turningOn, dailyLimit, limitChanged }) {
  if (toggled && !turningOn) {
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
      {turningOn && (
        <li className="flex items-start gap-2.5">
          <UserRound className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
          <span>Les llega a quienes aceptaron recibir WhatsApp. Lo que quedó retenido sale al activar.</span>
        </li>
      )}
      {(turningOn || limitChanged) && <li className="flex items-start gap-2.5">
        <Wallet className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
        <span>
          Cada mensaje enviado tiene costo con el proveedor. Tope: <b className="tabular-nums">{dailyLimit}</b> por día.
        </span>
      </li>}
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

function dialogTitle(toggled, limitChanged, turningOn) {
  if (toggled && limitChanged) return 'Aplicar cambios de WhatsApp';
  if (limitChanged) return 'Cambiar el tope diario';
  return turningOn ? 'Activar WhatsApp' : 'Desactivar WhatsApp';
}

function confirmLabel(toggled, limitChanged, turningOn) {
  if (toggled && limitChanged) return 'Aplicar';
  if (limitChanged) return 'Cambiar tope';
  return turningOn ? 'Activar' : 'Desactivar';
}

function successMessage(toggled, limitChanged, turningOn) {
  if (toggled && limitChanged) return 'Cambios de WhatsApp aplicados';
  if (limitChanged) return 'Tope diario actualizado';
  return turningOn ? 'WhatsApp activado' : 'WhatsApp desactivado';
}

export function WhatsAppApiSettingDialog({ setting, toggled, nextDailyLimit, approvedTemplates, onClose, onToggleSaved, onLimitSaved, onRefresh }) {
  const [reason, setReason] = useState('');
  const toggleMutation = useChangeWhatsAppSetting();
  const limitMutation = useChangeWhatsAppDailyLimit();
  const turningOn = toggled && !setting.enabled;
  const limitChanged = nextDailyLimit !== null;
  const failedMutation = [toggleMutation, limitMutation].find((mutation) => mutation.isError) ?? null;
  const error = failedMutation?.error;
  const alreadyInState = failedMutation !== null && (isAlreadyInRequestedState(error) || error?.code === 'WHATSAPP_DAILY_LIMIT_UNCHANGED');
  const blockedFailure = failedMutation !== null && !alreadyInState;
  const failure = failedMutation ? whatsAppErrorMessage(error) : null;
  const pending = toggleMutation.isPending || limitMutation.isPending;
  const reasonLength = reason.trim().length;
  const reasonValid = reasonLength >= REASON_MIN && reason.length <= REASON_MAX;
  const noApprovedTemplates = turningOn && approvedTemplates === 0;

  function resetMutations() {
    toggleMutation.reset();
    limitMutation.reset();
  }

  function close() {
    resetMutations();
    onClose();
  }

  function changeReason(value) {
    if (blockedFailure && !isPermanentFailure(error)) resetMutations();
    setReason(value);
  }

  async function attempt(mutation, request, onDone) {
    try {
      await mutation.mutateAsync(request);
      onDone();
      return true;
    } catch {
      return false;
    }
  }

  async function confirm() {
    if (alreadyInState) {
      resetMutations();
      onRefresh();
      return;
    }
    if (toggled && !(await attempt(toggleMutation, toWhatsAppChangeRequest(setting, reason), onToggleSaved))) return;
    if (limitChanged && !(await attempt(limitMutation, toDailyLimitRequest(nextDailyLimit, reason), onLimitSaved))) return;
    toast.success(successMessage(toggled, limitChanged, turningOn));
    onClose();
  }

  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && close()}
      title={dialogTitle(toggled, limitChanged, turningOn)}
      description="Revisá qué cambia. Queda registrado con tu motivo."
      confirmLabel={alreadyInState ? 'Recargar y reintentar' : confirmLabel(toggled, limitChanged, turningOn)}
      confirmVariant="primary"
      buttonClassName="min-h-11"
      pending={pending}
      confirmDisabled={alreadyInState ? false : blockedFailure || !reasonValid}
      onConfirm={confirm}
    >
      <div className="flex flex-col gap-4">
        <ChangesTable rows={buildChangeRows(setting, { toggled, nextDailyLimit })} />
        <Consequences toggled={toggled} turningOn={turningOn} dailyLimit={nextDailyLimit ?? setting.dailyLimit} limitChanged={limitChanged} />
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
            disabled={pending}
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
