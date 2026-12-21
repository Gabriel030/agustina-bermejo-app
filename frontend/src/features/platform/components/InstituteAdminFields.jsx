import { DocumentField } from '@/components/DocumentField';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';

function TextField({ id, label, type = 'text', value, error, maxLength, onChange }) {
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      <Input id={id} type={type} value={value} maxLength={maxLength} aria-invalid={Boolean(error)} onChange={(event) => onChange(event.target.value)} />
      {error && <span role="alert" className="text-size-12 font-semibold text-danger">{error}</span>}
    </div>
  );
}

export function InstituteAdminFields({ idPrefix, admin, errors, onChange }) {
  return (
    <div className="flex flex-col gap-3">
      <div className="grid gap-3 sm:grid-cols-2">
        <TextField id={`${idPrefix}-first-name`} label="Nombre" value={admin.firstName} error={errors.firstName} maxLength={255} onChange={(value) => onChange({ ...admin, firstName: value })} />
        <TextField id={`${idPrefix}-last-name`} label="Apellido" value={admin.lastName} error={errors.lastName} maxLength={255} onChange={(value) => onChange({ ...admin, lastName: value })} />
      </div>
      <TextField id={`${idPrefix}-email`} label="Mail" type="email" value={admin.email} error={errors.email} maxLength={255} onChange={(value) => onChange({ ...admin, email: value })} />
      <div className="flex flex-col gap-1.5">
        <Label htmlFor={`${idPrefix}-document`}>Documento</Label>
        <DocumentField
          type={admin.documentType}
          number={admin.documentNumber}
          onTypeChange={(value) => onChange({ ...admin, documentType: value })}
          onNumberChange={(value) => onChange({ ...admin, documentNumber: value })}
          error={errors.documentNumber}
          inputId={`${idPrefix}-document`}
          errorId={`${idPrefix}-document-error`}
          maxLength={50}
          errorRole="alert"
        />
      </div>
    </div>
  );
}
