import { Controller } from 'react-hook-form';
import { Input } from '@/components/ui/input';
import { DocumentField } from '@/components/DocumentField';
import { FormField, SelectField, fieldProps } from '@/features/academic-structure';
import { SEX_OPTIONS, ageOn, todayIso } from '@/features/identity/lib/studentRegistration';

export function DatosConfirmacionStep({ register, control, errors, values, onChange, isLoading, birthDate }) {
  function field(name) {
    if (register) return register(name);
    return {
      value: values?.[name] ?? '',
      onChange: (e) => onChange?.(name, e.target.value),
    };
  }

  const err = (name) => errors?.[name]?.message;
  const age = ageOn(birthDate);
  const minor = age !== null && age < 18 && age >= 0;

  return (
    <div className="flex flex-col gap-4">
      <h2 className="text-size-16 font-semibold text-ink">Datos de confirmación</h2>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <FormField id="birthDate" label="Fecha de nacimiento" error={err('birthDate')}>
          <Input
            type="date"
            max={todayIso()}
            {...field('birthDate')}
            {...fieldProps('birthDate', err('birthDate'), true)}
            disabled={isLoading}
          />
        </FormField>
        <Controller
          control={control}
          name="sex"
          render={({ field: sex }) => (
            <SelectField id="sex" label="Sexo" optional value={sex.value ?? ''} onChange={sex.onChange} options={SEX_OPTIONS} disabled={isLoading} />
          )}
        />
        <FormField id="nationality" label="Nacionalidad" optional error={err('nationality')}>
          <Input {...field('nationality')} {...fieldProps('nationality', err('nationality'))} placeholder="Argentina" disabled={isLoading} />
        </FormField>
      </div>
      <div aria-live="polite">
        {minor && (
          <p className="rounded-control border border-accent-soft/30 bg-accent-soft p-3 text-size-13 text-ink">
            Es menor de 18 años ({age}). En el próximo paso vas a cargar el tutor y un contacto de emergencia; son obligatorios.
          </p>
        )}
      </div>
      <FormField id="dni" label="Documento">
        <Controller
          control={control}
          name="documentType"
          render={({ field: tipo }) => (
            <Controller
              control={control}
              name="dni"
              render={({ field: numero }) => (
                <DocumentField
                  type={tipo.value}
                  number={numero.value}
                  onTypeChange={tipo.onChange}
                  onNumberChange={numero.onChange}
                  onBlur={numero.onBlur}
                  inputId="dni"
                  error={err('dni')}
                  disabled={isLoading}
                />
              )}
            />
          )}
        />
      </FormField>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <div className="sm:col-span-2">
          <FormField id="street" label="Calle" error={err('street')}>
            <Input {...field('street')} {...fieldProps('street', err('street'), true)} placeholder="Av. Corrientes" disabled={isLoading} />
          </FormField>
        </div>
        <FormField id="number" label="Número" optional>
          <Input {...field('number')} id="number" placeholder="1234" disabled={isLoading} />
        </FormField>
      </div>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <FormField id="floor" label="Piso / Dpto" optional>
          <Input {...field('floor')} id="floor" placeholder="3°B" disabled={isLoading} />
        </FormField>
        <FormField id="city" label="Ciudad" error={err('city')}>
          <Input {...field('city')} {...fieldProps('city', err('city'), true)} placeholder="Buenos Aires" disabled={isLoading} />
        </FormField>
      </div>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <FormField id="state" label="Provincia" optional error={err('state')}>
          <Input {...field('state')} {...fieldProps('state', err('state'))} placeholder="CABA" disabled={isLoading} />
        </FormField>
        <FormField id="postalCode" label="Código postal" optional>
          <Input {...field('postalCode')} id="postalCode" placeholder="C1043" disabled={isLoading} />
        </FormField>
      </div>
      <FormField id="country" label="País" optional>
        <Input {...field('country')} id="country" placeholder="Argentina" disabled={isLoading} />
      </FormField>
    </div>
  );
}
