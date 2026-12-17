import { useId } from 'react';
import { CircleCheck, TriangleAlert } from 'lucide-react';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';

export function ReportSignatoryPicker({ label, value, options, selected, excluded, onChange }) {
  const id = useId();
  const hintId = useId();
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id} className="text-size-13 font-semibold text-ink-soft">
        {label}
      </Label>
      <NativeSelect id={id} aria-describedby={selected ? hintId : undefined} value={value ?? ''} onChange={(event) => onChange(event.target.value)}>
        <NativeSelectOption value="">Elegí una persona</NativeSelectOption>
        {options.map((option) => (
          <NativeSelectOption key={option.id} value={String(option.id)}>
            {option.name} · {option.role}
          </NativeSelectOption>
        ))}
      </NativeSelect>
      {excluded && (
        <span className="text-size-12 text-ink-faint">{excluded.name} no se ofrece (ya es la primera).</span>
      )}
      {selected && (
        <span id={hintId} className="flex items-center gap-1.5 text-size-13 text-ink-soft">
          {selected.hasSignature ? (
            <>
              <CircleCheck className="size-3.5 text-success-ink" aria-hidden="true" />
              Firma cargada
            </>
          ) : (
            <>
              <TriangleAlert className="size-3.5 text-warning-ink" aria-hidden="true" />
              Sin firma cargada: se exporta con el nombre y sin imagen.
            </>
          )}
        </span>
      )}
    </div>
  );
}
