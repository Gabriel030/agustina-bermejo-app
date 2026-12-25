import { useState } from 'react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';

const REASON_MIN = 10;
const REASON_MAX = 500;

export function ReabrirMesaDialog({ open, onClose, onConfirmar, enviando }) {
  const [reason, setReason] = useState('');
  const cleanReason = reason.trim();

  return (
    <Dialog open={open} onOpenChange={(isOpen) => !isOpen && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Reabrir la mesa</DialogTitle>
          <DialogDescription>Queda registrado quién la reabrió y por qué.</DialogDescription>
        </DialogHeader>
        <Notice tone="warning">La mesa vuelve a «Agendada» y permite cargar notas de nuevo.</Notice>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="reabrir-motivo">Motivo</Label>
          <Textarea id="reabrir-motivo" rows={3} maxLength={REASON_MAX} value={reason} onChange={(event) => setReason(event.target.value)} />
          <span className="text-right text-size-12 text-ink-faint">{`${reason.length}/${REASON_MAX} · mínimo ${REASON_MIN}`}</span>
        </div>
        <DialogFooter>
          <Button variant="outline" disabled={enviando} onClick={onClose} className="min-h-11 md:min-h-8">Cancelar</Button>
          <Button variant="primary" loading={enviando} disabled={cleanReason.length < REASON_MIN} onClick={() => onConfirmar(cleanReason)} className="min-h-11 md:min-h-8">
            Reabrir mesa
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
