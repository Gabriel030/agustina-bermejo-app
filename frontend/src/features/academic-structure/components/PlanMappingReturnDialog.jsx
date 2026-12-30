import { useState } from 'react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { FieldError } from '@/components/FieldError';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';

const NOTES_MAX_LENGTH = 1000;

export function PlanMappingReturnDialog({ pending, onClose, onConfirm }) {
  const [notes, setNotes] = useState('');
  const [missing, setMissing] = useState(false);

  function confirm() {
    const trimmed = notes.trim();
    if (!trimmed) {
      setMissing(true);
      return;
    }
    onConfirm(trimmed);
  }

  function changeNotes(value) {
    setNotes(value);
    setMissing(false);
  }

  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && onClose()}
      title="Devolver el mapeo con observaciones"
      description="El mapeo vuelve a borrador para que Administración lo corrija y lo envíe de nuevo."
      confirmLabel="Devolver con observaciones"
      confirmVariant="primary"
      pending={pending}
      onConfirm={confirm}
    >
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="plan-mapping-return-notes">Observaciones</Label>
        <Textarea
          id="plan-mapping-return-notes"
          rows={4}
          maxLength={NOTES_MAX_LENGTH}
          value={notes}
          aria-invalid={missing || undefined}
          onChange={(event) => changeNotes(event.target.value)}
        />
        {missing && <FieldError>Escribí qué hay que corregir.</FieldError>}
      </div>
    </ConfirmActionDialog>
  );
}
