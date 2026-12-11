import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';

const CONTEXTS = [
  { key: 'enrollment', legend: 'Para anotarse a la materia', modeField: 'enrollmentDebtMode', capField: 'enrollmentDebtCap' },
  { key: 'final', legend: 'Para rendir el final', modeField: 'finalDebtMode', capField: 'finalDebtCap' },
];

const MODES = [
  { value: 'GENERAL', label: 'Usar la regla general' },
  { value: 'OWN_CAP', label: 'Bloquear con su propio tope' },
  { value: 'NEVER', label: 'Nunca bloquear' },
];

function ContextFieldset({ context, state, disabled, onChange }) {
  const mode = state[context.modeField];
  const capId = `subject-debt-cap-${context.key}`;
  return (
    <fieldset className="flex flex-col gap-2" disabled={disabled}>
      <legend className="mb-2 text-size-14 font-medium text-ink">{context.legend}</legend>
      <RadioGroup value={mode} onValueChange={(value) => onChange(context.modeField, value)} aria-label={context.legend}>
        {MODES.map((option) => (
          <div key={option.value} className="flex flex-col gap-2">
            <Label htmlFor={`${capId}-${option.value}`} className="flex min-h-11 items-center gap-3 rounded-control border border-border px-3 py-2 text-size-14 font-normal">
              <RadioGroupItem id={`${capId}-${option.value}`} value={option.value} />
              {option.label}
            </Label>
            {option.value === 'OWN_CAP' && mode === 'OWN_CAP' && (
              <div className="ml-8 flex flex-col gap-1.5">
                <Label htmlFor={capId} className="text-size-13">Documentos vencidos permitidos</Label>
                <Input
                  id={capId}
                  type="number"
                  inputMode="numeric"
                  min="0"
                  max="120"
                  className="w-32"
                  value={state[context.capField]}
                  onChange={(event) => onChange(context.capField, event.target.value)}
                />
                <p className="text-size-12 text-ink-faint">Con 0 hay que estar al día. Cuentan los tipos de documento que define Dirección.</p>
              </div>
            )}
          </div>
        ))}
      </RadioGroup>
    </fieldset>
  );
}

export function SubjectDebtBlockFields({ state, disabled, onlyDirectionCanChange, onChange }) {
  return (
    <section aria-labelledby="subject-debt-block-title" className="flex flex-col gap-5 rounded-card border border-border p-4">
      <div className="flex flex-col gap-1">
        <h3 id="subject-debt-block-title" className="text-size-16 font-semibold text-ink">Bloqueo por deuda</h3>
        <p className="text-size-13 text-ink-faint">
          {onlyDirectionCanChange
            ? 'Solo Dirección puede cambiarlo. Por defecto rige la regla general.'
            : 'Por defecto rige la regla general de Dirección. Podés cambiarla solo para esta materia.'}
        </p>
      </div>
      {CONTEXTS.map((context) => (
        <ContextFieldset key={context.key} context={context} state={state} disabled={disabled} onChange={onChange} />
      ))}
    </section>
  );
}
