import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { ResponsiveFormDialog } from '@/components/ResponsiveFormDialog';

const REASON_MIN_LENGTH = 5;
const REASON_MAX_LENGTH = 500;
const REASON_HINT_ID = 'debt-block-exception-reason-hint';
const REASON_ERROR_ID = 'debt-block-exception-reason-error';

function reasonErrorOf(trimmedReason) {
  if (trimmedReason.length === 0) return null;
  if (trimmedReason.length < REASON_MIN_LENGTH) return `El motivo tiene que tener al menos ${REASON_MIN_LENGTH} caracteres.`;
  if (trimmedReason.length > REASON_MAX_LENGTH) return `El motivo no puede superar los ${REASON_MAX_LENGTH} caracteres.`;
  return null;
}

export function DebtBlockExceptionDialog({ pending, errorMessage, onSubmit, onClose, onCloseAutoFocus }) {
  const [reason, setReason] = useState('');
  const trimmedReason = reason.trim();
  const reasonError = reasonErrorOf(trimmedReason);
  const valid = trimmedReason.length >= REASON_MIN_LENGTH && trimmedReason.length <= REASON_MAX_LENGTH;

  function submitReason(event) {
    event.preventDefault();
    if (valid && !pending) onSubmit(trimmedReason);
  }

  return (
    <ResponsiveFormDialog
      title="Pedir habilitación"
      description="Dirección decide si podés anotarte aunque tengas cuotas vencidas."
      pending={pending}
      onClose={onClose}
      onCloseAutoFocus={onCloseAutoFocus}
    >
      <form onSubmit={submitReason} className="flex flex-col gap-4">
        {errorMessage && (
          <Notice tone="danger" role="alert">
            {errorMessage}
          </Notice>
        )}
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="debt-block-exception-reason">Motivo</Label>
          <Textarea
            id="debt-block-exception-reason"
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            maxLength={REASON_MAX_LENGTH}
            aria-invalid={reasonError ? true : undefined}
            aria-describedby={reasonError ? `${REASON_HINT_ID} ${REASON_ERROR_ID}` : REASON_HINT_ID}
          />
          <span id={REASON_HINT_ID} className="text-size-12 text-ink-faint">
            De 5 a 500 caracteres.
          </span>
          <FieldError id={REASON_ERROR_ID}>{reasonError}</FieldError>
        </div>
        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={onClose} disabled={pending}>
            Cancelar
          </Button>
          <Button type="submit" variant="primary" loading={pending} disabled={!valid}>
            {pending ? 'Enviando…' : 'Enviar pedido'}
          </Button>
        </div>
      </form>
    </ResponsiveFormDialog>
  );
}
