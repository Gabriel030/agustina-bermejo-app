import { useFieldArray, useWatch } from 'react-hook-form';
import { ChevronDown, Plus, Trash2 } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { FormField } from '@/features/academic-structure/components/FormField';
import { Button } from '@/components/ui/button';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { useSyllabusReadOnly } from './SyllabusReadOnlyContext';

function UnitHeading({ form, index }) {
  const title = (useWatch({ control: form.control, name: `units.${index}.title` }) ?? '').trim();
  return title.length > 0 ? title : `Unidad ${index + 1} · sin título`;
}

function UnitAccordionItem({ form, index, onRemove }) {
  const readOnly = useSyllabusReadOnly();
  const titleId = `syllabus-unit-${index}-title`;
  const contentId = `syllabus-unit-${index}-content`;
  const topicsId = `syllabus-unit-${index}-topics`;
  return (
    <Collapsible defaultOpen className="rounded-control border border-border">
      <CollapsibleTrigger asChild>
        <Button type="button" variant="row" size="row" className="justify-between">
          <span className="min-w-0 truncate font-medium text-ink">
            <UnitHeading form={form} index={index} />
          </span>
          <ChevronDown aria-hidden="true" className="size-4 shrink-0 text-ink-faint" />
        </Button>
      </CollapsibleTrigger>
      <CollapsibleContent className="flex flex-col gap-4 px-4 pt-1 pb-4">
        <FormField id={titleId} label="Título de la unidad" plainLabel>
          <Input id={titleId} disabled={readOnly} {...form.register(`units.${index}.title`)} />
        </FormField>
        <FormField id={contentId} label="Contenido" plainLabel>
          <Textarea id={contentId} rows={4} disabled={readOnly} {...form.register(`units.${index}.content`)} />
        </FormField>
        <FormField id={topicsId} label="Temas" hint="Uno por línea." plainLabel>
          <Textarea id={topicsId} rows={3} disabled={readOnly} {...form.register(`units.${index}.topics`)} />
        </FormField>
        <Button type="button" variant="ghost-destructive" className="self-start" disabled={readOnly} onClick={onRemove}>
          <Trash2 aria-hidden="true" />
          Quitar unidad
        </Button>
      </CollapsibleContent>
    </Collapsible>
  );
}

export function UnitsEditor({ form }) {
  const readOnly = useSyllabusReadOnly();
  const units = useFieldArray({ control: form.control, name: 'units' });
  return (
    <div className="flex flex-col gap-3">
      {units.fields.length === 0 && (
        <EmptyState variant="initial" title="Todavía no hay unidades" description="Agregá la primera unidad del programa." />
      )}
      {units.fields.map((field, index) => (
        <UnitAccordionItem key={field.id} form={form} index={index} onRemove={() => units.remove(index)} />
      ))}
      <Button
        type="button"
        variant="outline"
        className="self-start"
        disabled={readOnly}
        onClick={() => units.append({ title: '', content: '', topics: '' })}
      >
        <Plus aria-hidden="true" />
        Agregar unidad
      </Button>
    </div>
  );
}
