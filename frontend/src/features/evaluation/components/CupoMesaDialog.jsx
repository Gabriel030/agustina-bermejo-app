import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';

export function CupoMesaDialog({ open, onClose, onGuardar, enviando, capacity, inscriptos }) {
  const [text, setText] = useState(capacity == null ? '' : String(capacity));
  const [unlimited, setUnlimited] = useState(capacity == null && text === '');
  const value = text.trim() === '' ? null : Number(text);
  const invalidNumber = !unlimited && (value === null || !Number.isInteger(value) || value < 1);
  const belowRegistered = !unlimited && !invalidNumber && value < inscriptos;
  const message = belowRegistered ? `El cupo no puede ser menor que los ${inscriptos} inscriptos.` : null;

  return (
    <Dialog open={open} onOpenChange={(isOpen) => !isOpen && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Cupo de la mesa</DialogTitle>
          <DialogDescription>Al llenarse, los alumnos ya no pueden anotarse. No puede ser menor que los inscriptos.</DialogDescription>
        </DialogHeader>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="cupo-maximo">Cupo máximo</Label>
          <Input
            id="cupo-maximo"
            type="number"
            min={1}
            value={unlimited ? '' : text}
            disabled={unlimited}
            aria-invalid={belowRegistered || undefined}
            onChange={(event) => setText(event.target.value)}
          />
          {message && <p className="text-size-12 text-danger">{message}</p>}
          <Label htmlFor="cupo-sin-limite" className="flex min-h-11 items-center gap-2 font-normal">
            <input id="cupo-sin-limite" type="checkbox" checked={unlimited} onChange={(event) => setUnlimited(event.target.checked)} />
            Sin límite
          </Label>
        </div>
        <DialogFooter>
          <Button variant="outline" disabled={enviando} onClick={onClose} className="min-h-11 md:min-h-8">Cancelar</Button>
          <Button
            variant="primary"
            loading={enviando}
            disabled={(!unlimited && invalidNumber) || belowRegistered}
            onClick={() => onGuardar(unlimited ? null : value)}
            className="min-h-11 md:min-h-8"
          >
            Guardar cupo
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
