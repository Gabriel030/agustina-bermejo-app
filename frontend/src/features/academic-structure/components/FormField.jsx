import { InfoTip } from '@/components/charts/InfoTip';
import { cn } from '@/lib/utils';
import { NativeSelect } from '@/components/ui/native-select'

export function FormField({ id, label, required, error, hint, help, helpLabel, plainLabel = false, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <div className="flex items-center gap-1.5">
        <label htmlFor={id} className={cn(plainLabel ? 'text-size-13 font-bold text-ink' : 'text-size-12 font-medium uppercase tracking-wide text-ink-faint')}>
          {label}
          {required && (
            <span aria-hidden="true" className="ml-1 text-danger">
              *
            </span>
          )}
        </label>
        {help && <InfoTip label={helpLabel}>{help}</InfoTip>}
      </div>
      {children}
      {hint && !error && <p className="text-size-12 text-ink-faint">{hint}</p>}
      {error && (
        <p id={`${id}-error`} role="alert" className="text-size-12-5 text-danger">
          {error}
        </p>
      )}
    </div>
  );
}

export function SelectField({ id, label, required, error, help, helpLabel, plainLabel, value, onChange, options, disabled }) {
  return (
    <FormField id={id} label={label} required={required} error={error} help={help} helpLabel={helpLabel} plainLabel={plainLabel}>
      <NativeSelect
        id={id}
        value={value}
        disabled={disabled}
        required={required}
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(e) => onChange(e.target.value)}
      >
        {options.map((o) => (
          <option key={o.value} value={o.value}>
            {o.label}
          </option>
        ))}
      </NativeSelect>
    </FormField>
  );
}
