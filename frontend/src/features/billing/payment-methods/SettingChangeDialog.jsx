import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { TriangleAlert } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { ChangesTable } from '@/components/ChangesTable';
import { Textarea } from '@/components/ui/textarea';
import {
  REASON_MAX,
  REASON_MIN,
  SETTING_CATALOG,
  buildChangeRows,
  dialogTitle,
  inApplyOrder,
  isStaleSetting,
  savedMessage,
  settingErrorMessage,
  toChangeRequest,
} from './paymentMethods';
import { useChangeInstituteSetting } from './useInstituteSettings';

export function SettingChangeDialog({ changes, onClose, onRefresh, onSaved }) {
  const [reason, setReason] = useState('');
  const [failure, setFailure] = useState(null);
  const mutation = useChangeInstituteSetting();
  const stale = failure !== null && isStaleSetting(failure.error);
  const reasonLength = reason.trim().length;
  const reasonValid = reasonLength >= REASON_MIN && reason.length <= REASON_MAX;
  const blocked = failure !== null && !stale;

  function failureText() {
    if (!failure) return null;
    const message = settingErrorMessage(failure.error);
    return failure.several ? `${SETTING_CATALOG[failure.key].label}: ${message}` : message;
  }

  function close() {
    setFailure(null);
    onClose();
  }

  function changeReason(value) {
    if (blocked) setFailure(null);
    setReason(value);
  }

  async function confirm() {
    if (stale) {
      setFailure(null);
      onRefresh();
      return;
    }
    setFailure(null);
    for (const change of inApplyOrder(changes)) {
      try {
        await mutation.mutateAsync({ key: change.key, version: change.version, request: toChangeRequest(change, reason) });
      } catch (error) {
        setFailure({ key: change.key, error, several: changes.length > 1 });
        return;
      }
    }
    toast.success(savedMessage(changes));
    onSaved();
  }

  const text = failureText();

  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && close()}
      title={dialogTitle(changes)}
      description="Revisá qué cambia. Queda en el historial con tu motivo."
      confirmLabel={stale ? 'Recargar y reintentar' : 'Confirmar'}
      confirmVariant="primary"
      pending={mutation.isPending}
      confirmDisabled={stale ? false : blocked || !reasonValid}
      onConfirm={confirm}
    >
      <div className="flex flex-col gap-3">
        <ChangesTable rows={buildChangeRows(changes)} />
        {text && (
          <div role="alert" className="flex items-start gap-2 rounded-card bg-danger-bg p-3 text-sm text-danger">
            <TriangleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
            <span>
              {text}
              {stale && ' Recargá para ver cómo quedó; tu motivo se conserva.'}
            </span>
          </div>
        )}
        <div className="flex flex-col gap-1.5">
          <label htmlFor="setting-change-reason" className="text-size-13 font-medium text-ink-soft">
            Motivo
          </label>
          <Textarea
            id="setting-change-reason"
            value={reason}
            onChange={(event) => changeReason(event.target.value)}
            maxLength={REASON_MAX}
            rows={3}
            placeholder="Por qué hacés este cambio"
            aria-describedby="setting-change-reason-help"
          />
          <div id="setting-change-reason-help" className="flex justify-between text-xs text-ink-faint">
            <span>{reasonLength > 0 && reasonLength < REASON_MIN ? `Mínimo ${REASON_MIN} caracteres` : ''}</span>
            <span aria-live="polite">
              {reason.length}/{REASON_MAX}
            </span>
          </div>
        </div>
      </div>
    </ConfirmActionDialog>
  );
}
