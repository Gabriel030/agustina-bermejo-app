import { Input } from '@/components/ui/input';
import { isMinorOn } from '@/features/identity/lib/legalDocuments';

export function BirthDateAndGuardianFields({ values, onChange, disabled }) {
  return (
    <>
      <div>
        <label htmlFor="birth-date" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
          Fecha de nacimiento
        </label>
        <Input
          id="birth-date"
          type="date"
          value={values.birthDate}
          onChange={(e) => onChange.birthDate(e.target.value)}
          max={new Date().toISOString().slice(0, 10)}
          required
          disabled={disabled}
        />
      </div>

      {isMinorOn(values.birthDate) && (
        <fieldset className="flex flex-col gap-3.5 rounded-control border border-border p-3">
          <legend className="px-1.5 text-size-13 font-bold text-ink">Responsable (obligatorio para menores de 18)</legend>
          <div>
            <label htmlFor="guardian-name" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
              Nombre del responsable
            </label>
            <Input
              id="guardian-name"
              value={values.guardianName}
              maxLength={255}
              onChange={(e) => onChange.guardianName(e.target.value)}
              required
              disabled={disabled}
            />
          </div>
          <div>
            <label htmlFor="guardian-email" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
              Correo del responsable
            </label>
            <Input
              id="guardian-email"
              type="email"
              value={values.guardianEmail}
              maxLength={255}
              onChange={(e) => onChange.guardianEmail(e.target.value)}
              required
              disabled={disabled}
            />
          </div>
          <div>
            <label htmlFor="guardian-relationship" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
              Vínculo con el responsable
            </label>
            <Input
              id="guardian-relationship"
              placeholder="Madre, padre, tutor…"
              value={values.guardianRelationship}
              maxLength={60}
              onChange={(e) => onChange.guardianRelationship(e.target.value)}
              required
              disabled={disabled}
            />
          </div>
          <p className="text-size-12 text-ink-faint">
            La aceptación de los documentos la confirma tu responsable desde el correo que le enviamos.
          </p>
        </fieldset>
      )}
    </>
  );
}
