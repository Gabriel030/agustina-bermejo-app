import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';

const REASON_MAX = 500;

export function RejectGradeChangeDialog({ change, sending, onClose, onConfirm }) {
  const [reason, setReason] = useState('');
  const cleanReason = reason.trim();

  return (
    <Dialog open={Boolean(change)} onOpenChange={(open) => !open && !sending && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Rechazar la corrección</DialogTitle>
          <DialogDescription>{change ? `${change.studentName} · la nota publicada no cambia.` : ''}</DialogDescription>
        </DialogHeader>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="reject-grade-change-reason">Motivo del rechazo</Label>
          <Textarea id="reject-grade-change-reason" rows={3} maxLength={REASON_MAX} value={reason} onChange={(event) => setReason(event.target.value)} />
          <span className="text-right text-size-12 text-ink-faint">{`${reason.length}/${REASON_MAX}`}</span>
        </div>
        <DialogFooter>
          <Button variant="outline" disabled={sending} onClick={onClose} className="min-h-11 md:min-h-8">
            Cancelar
          </Button>
          <Button variant="destructive" loading={sending} disabled={!cleanReason} onClick={() => onConfirm(cleanReason)} className="min-h-11 md:min-h-8">
            Rechazar
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
