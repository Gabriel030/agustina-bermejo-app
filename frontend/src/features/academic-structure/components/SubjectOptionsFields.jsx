import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';

const OPTIONS = [
  {
    field: 'excludedFromGraduation',
    label: 'No cuenta para egresar',
    description: 'No se exige para completar la carrera.',
  },
  {
    field: 'excludedFromAverage',
    label: 'Fuera del promedio',
    description: 'Su nota no entra en el promedio general.',
  },
  {
    field: 'freeExamAllowed',
    label: 'Se puede rendir libre',
    description: 'Se puede rendir sin haber cursado. La deuda y el máximo de intentos se controlan igual.',
  },
];

function SubjectOptionRow({ option, checked, onCheckedChange }) {
  const switchId = `subject-option-${option.field}`;
  return (
    <div className="flex items-center justify-between gap-4 rounded-control border border-border px-3 py-3">
      <div className="flex min-w-0 flex-col gap-0.5">
        <Label htmlFor={switchId} className="text-size-14 font-semibold text-ink">
          {option.label}
        </Label>
        <p className="text-size-12-5 text-ink-faint">{option.description}</p>
      </div>
      <div className="flex shrink-0 items-center gap-2">
        <span className="text-size-13 text-ink-soft">{checked ? 'Activado' : 'Desactivado'}</span>
        <Switch id={switchId} checked={checked} onCheckedChange={onCheckedChange} />
      </div>
    </div>
  );
}

export function SubjectOptionsFields({ state, onChange }) {
  return (
    <section aria-labelledby="subject-options-title" className="flex flex-col gap-3">
      <h3 id="subject-options-title" className="text-size-16 font-semibold text-ink">
        Opciones de la materia
      </h3>
      {OPTIONS.map((option) => (
        <SubjectOptionRow
          key={option.field}
          option={option}
          checked={state[option.field]}
          onCheckedChange={(checked) => onChange(option.field, checked)}
        />
      ))}
    </section>
  );
}
