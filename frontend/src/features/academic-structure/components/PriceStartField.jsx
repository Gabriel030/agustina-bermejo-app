import { DatePicker } from '@/components/DatePicker';
import { Notice } from '@/components/Notice';
import { FormField } from '@/features/academic-structure/components/FormField';
import { priceStartHint, tomorrowIsoDate } from '@/features/academic-structure/lib/priceStart';
import { fieldProps } from '@/features/academic-structure/lib/offeringForm';

export function PriceStartField({ id, value, error, onChange }) {
  return (
    <FormField id={id} label="Rige desde" hint={priceStartHint(value)} error={error}>
      <DatePicker {...fieldProps(id, error, true)} value={value} min={tomorrowIsoDate()} onChange={onChange} />
    </FormField>
  );
}

export function PriceApprovalNotice() {
  return (
    <Notice tone="accent">
      El precio necesita la aprobación del director. Hasta entonces no aparece en el catálogo ni acepta inscripciones.
    </Notice>
  );
}
