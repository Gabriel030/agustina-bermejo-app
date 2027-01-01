import { useId } from 'react';
import { DatePicker } from '@/components/DatePicker';
import { DisabledReason } from '@/components/DisabledReason';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { editionValue } from '@/features/academic-structure/lib/courseOpening';
import { TEACHING_MODE_OPTIONS } from '@/lib/teachingMode';

const DATE_FIELDS = [
  ['startDate', 'Inicio de cursada'],
  ['endDate', 'Último día de cursada'],
  ['registrationStart', 'Apertura de inscripción'],
  ['registrationEnd', 'Cierre de inscripción'],
];

function Field({ label, children }) {
  const id = useId();
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <label htmlFor={id} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{label}</label>
      {children(id)}
    </div>
  );
}

export function LockedField({ label, value, reason }) {
  return (
    <Field label={label}>
      {(id) => (
        <div className="flex flex-col [&>span]:w-full">
          <DisabledReason reason={reason}>
            <Input id={id} value={value} disabled readOnly />
          </DisabledReason>
        </div>
      )}
    </Field>
  );
}

export function CourseEditionFields({ values, course, onChange, lockedReasons = {}, minCapacity = 1, children }) {
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
      <Field label="Modalidad">
        {(id) => (
          <NativeSelect id={id} value={editionValue(values.teachingMode, course.teachingMode)} onChange={(e) => onChange('teachingMode', e.target.value)}>
            {TEACHING_MODE_OPTIONS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
          </NativeSelect>
        )}
      </Field>
      <Field label="Cupo">
        {(id) => (
          <Input id={id} type="number" min={minCapacity} value={editionValue(values.capacity, course.capacity)} onChange={(e) => onChange('capacity', e.target.value)} />
        )}
      </Field>
      {DATE_FIELDS.map(([name, label]) => (
        <Field key={name} label={label}>
          {(id) => (
            <div className="flex flex-col [&>span]:w-full [&_button]:w-full">
              <DisabledReason reason={lockedReasons[name]}>
                <DatePicker id={id} value={values[name]} disabled={!!lockedReasons[name]} onChange={(value) => onChange(name, value)} />
              </DisabledReason>
            </div>
          )}
        </Field>
      ))}
      {children}
    </div>
  );
}
