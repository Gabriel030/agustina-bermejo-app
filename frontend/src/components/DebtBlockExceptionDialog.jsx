import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Notice } from '@/components/Notice';
import { ResponsiveFormDialog } from '@/components/ResponsiveFormDialog';

const REASON_MIN_LENGTH = 5;
const REASON_MAX_LENGTH = 500;
const REASON_HINT_ID = 'debt-block-exception-reason-hint';

export function DebtBlockExceptionDialog({ pending, errorMessage, onSubmit, onClose }) {
  const [reason, setReason] = useState('');
  const trimmedReason = reason.trim();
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
            aria-describedby={REASON_HINT_ID}
          />
          <span id={REASON_HINT_ID} className="text-size-12 text-ink-faint">
            De 5 a 500 caracteres.
          </span>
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
