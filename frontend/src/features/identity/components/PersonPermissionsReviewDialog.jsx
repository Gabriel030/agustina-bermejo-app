import { useState } from 'react';
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter } from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Checkbox } from '@/components/ui/checkbox';
import { ChangesTable } from '@/components/ChangesTable';
import { DatePicker } from '@/components/DatePicker';
import { Notice } from '@/components/Notice';

const MIN_REASON_LENGTH = 10;
const MAX_REASON_LENGTH = 500;
const yesNo = (value) => (value ? 'Sí' : 'No');

function tomorrow() {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  return new Intl.DateTimeFormat('en-CA').format(date);
}

export function PersonPermissionsReviewDialog({ changes, isPending, onCancel, onConfirm }) {
  const [reason, setReason] = useState('');
  const [expiry, setExpiry] = useState('');
  const [confirmed, setConfirmed] = useState(false);

  const needsExpiry = changes.some((change) => change.money);
  const needsConfirmation = changes.some((change) => change.needsConfirmation);
  const ready =
    reason.trim().length >= MIN_REASON_LENGTH && (!needsExpiry || expiry) && (!needsConfirmation || confirmed);

  const rows = changes.map((change) => ({
    key: change.code,
    label: change.label,
    today: yesNo(!change.next),
    next: yesNo(change.next),
    difference: change.next ? 'Se agrega' : 'Se quita',
  }));

  return (
    <Dialog open onOpenChange={(open) => !open && !isPending && onCancel()}>
      <DialogContent className="max-h-[90vh] overflow-y-auto sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>Confirmar permisos</DialogTitle>
        </DialogHeader>
        <ChangesTable rows={rows} />
        {needsExpiry && (
          <Notice tone="danger" title="Agrega una acción de plata">
            <div className="mt-2 flex max-w-60 flex-col gap-1">
              <Label htmlFor="permission-expiry">Vence el (obligatorio)</Label>
              <DatePicker id="permission-expiry" value={expiry} onChange={setExpiry} min={tomorrow()} />
            </div>
          </Notice>
        )}
        <div className="flex flex-col gap-1">
          <Label htmlFor="permission-reason">Motivo (obligatorio)</Label>
          <Textarea
            id="permission-reason"
            rows={2}
            maxLength={MAX_REASON_LENGTH}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
          />
          <small className="text-size-12 text-ink-faint">Al menos {MIN_REASON_LENGTH} caracteres.</small>
        </div>
        {needsConfirmation && (
          <label className="flex min-h-11 items-center gap-2 text-size-14 text-ink">
            <Checkbox checked={confirmed} onCheckedChange={(value) => setConfirmed(value === true)} />
            Confirmo el cambio de permisos sensibles
          </label>
        )}
        <DialogFooter>
          <Button type="button" variant="outline" onClick={onCancel} disabled={isPending}>
            Volver
          </Button>
          <Button
            type="button"
            variant="primary"
            disabled={!ready}
            loading={isPending}
            onClick={() =>
              onConfirm({
                reason: reason.trim(),
                expiresAt: expiry ? `${expiry}T23:59:59` : undefined,
                sensitiveConfirmed: needsConfirmation ? confirmed : undefined,
              })
            }
          >
            Confirmar
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
