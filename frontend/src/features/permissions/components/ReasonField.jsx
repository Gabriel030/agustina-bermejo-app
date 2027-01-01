import { useId } from 'react';
import { Textarea } from '@/components/ui/textarea';
import { MAX_REASON_LENGTH, MIN_REASON_LENGTH } from '@/features/permissions/lib/permissionGrid';

export function ReasonField({ value, onChange }) {
  const id = useId();
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-size-13 font-bold text-ink">Motivo</label>
      <Textarea id={id} value={value} onChange={(event) => onChange(event.target.value)} maxLength={MAX_REASON_LENGTH} rows={3} aria-describedby={`${id}-hint`} />
      <p id={`${id}-hint`} className="text-size-12 text-ink-faint">Obligatorio, mínimo {MIN_REASON_LENGTH} caracteres.</p>
    </div>
  );
}
