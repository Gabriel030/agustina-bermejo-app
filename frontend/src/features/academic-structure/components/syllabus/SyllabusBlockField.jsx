import { FormField } from '@/features/academic-structure/components/FormField';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { OutcomesEditor } from './OutcomesEditor';
import { UnitsEditor } from './UnitsEditor';

function TextField({ block, form, disabled }) {
  return (
    <FormField id={`syllabus-${block.key}`} label={block.label} plainLabel>
      <Textarea
        id={`syllabus-${block.key}`}
        rows={5}
        disabled={disabled}
        placeholder="Pegá acá el texto tal como figura en la resolución"
        {...form.register(block.key)}
      />
    </FormField>
  );
}

function FormationFields({ form, disabled }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      <FormField id="syllabus-formationGroup" label="Campo de formación o trayecto" plainLabel>
        <Input id="syllabus-formationGroup" disabled={disabled} {...form.register('formationGroup')} />
      </FormField>
      <FormField id="syllabus-formationOrder" label="Orden" plainLabel>
        <Input id="syllabus-formationOrder" type="number" inputMode="numeric" min="0" disabled={disabled} {...form.register('formationOrder')} />
      </FormField>
    </div>
  );
}

function HoursFields({ form, disabled }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      <FormField id="syllabus-resolutionHours" label="Horas de la resolución" plainLabel>
        <Input id="syllabus-resolutionHours" type="number" inputMode="numeric" min="0" disabled={disabled} {...form.register('resolutionHours')} />
      </FormField>
      <FormField id="syllabus-weeklyModules" label="Módulos por semana" plainLabel>
        <Input id="syllabus-weeklyModules" type="number" inputMode="numeric" min="0" disabled={disabled} {...form.register('weeklyModules')} />
      </FormField>
    </div>
  );
}

export function SyllabusBlockField({ block, form, disabled, unitsState }) {
  switch (block.type) {
    case 'formation':
      return <FormationFields form={form} disabled={disabled} />;
    case 'hours':
      return <HoursFields form={form} disabled={disabled} />;
    case 'outcomes':
      return <OutcomesEditor form={form} disabled={disabled} />;
    case 'units':
      return <UnitsEditor form={form} disabled={disabled} {...unitsState} />;
    default:
      return <TextField block={block} form={form} disabled={disabled} />;
  }
}
