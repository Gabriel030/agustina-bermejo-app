import { Card } from '@/components/Card';
import { Button } from '@/components/ui/button';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { FormField } from '@/features/academic-structure/components/FormField';
import { SyllabusReadOnlyContext, useSyllabusReadOnly } from './SyllabusReadOnlyContext';
import { UnitsEditor } from './UnitsEditor';

function SyllabusSection({ title, children }) {
  return (
    <Card className="flex flex-col gap-4 p-5">
      <h2 className="text-size-15 font-bold text-ink">{title}</h2>
      {children}
    </Card>
  );
}

function SyllabusTextArea({ form, name, label, hint, rows = 4 }) {
  const readOnly = useSyllabusReadOnly();
  return (
    <FormField id={`syllabus-${name}`} label={label} hint={hint} plainLabel>
      <Textarea id={`syllabus-${name}`} rows={rows} disabled={readOnly} {...form.register(name)} />
    </FormField>
  );
}

function SyllabusTextInput({ form, name, label, type = 'text', inputMode }) {
  const readOnly = useSyllabusReadOnly();
  return (
    <FormField id={`syllabus-${name}`} label={label} plainLabel>
      <Input id={`syllabus-${name}`} type={type} inputMode={inputMode} disabled={readOnly} {...form.register(name)} />
    </FormField>
  );
}

function SyllabusCoreSections({ form }) {
  return (
    <>
      <SyllabusSection title="Síntesis">
        <SyllabusTextArea form={form} name="introduction" label="Síntesis" hint="Alcances o síntesis introductoria." />
      </SyllabusSection>
      <SyllabusSection title="Resultados">
        <SyllabusTextArea form={form} name="learningOutcomes" label="Resultados de aprendizaje" hint="Uno por línea." />
      </SyllabusSection>
      <SyllabusSection title="Unidades">
        <UnitsEditor form={form} />
      </SyllabusSection>
      <SyllabusSection title="Evaluación">
        <SyllabusTextArea form={form} name="evaluationReferences" label="Referenciales para la evaluación" />
      </SyllabusSection>
      <SyllabusSection title="Bibliografía">
        <SyllabusTextArea form={form} name="bibliographyBasic" label="Bibliografía básica" hint="Una referencia por línea." rows={3} />
        <SyllabusTextArea form={form} name="bibliographyComplementary" label="Bibliografía complementaria" hint="Una referencia por línea." rows={3} />
      </SyllabusSection>
    </>
  );
}

function SyllabusFormationFields({ form }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      <SyllabusTextInput form={form} name="formationGroup" label="Campo de formación o trayecto" />
      <SyllabusTextInput form={form} name="formationOrder" label="Orden del campo" type="number" inputMode="numeric" />
      <SyllabusTextInput form={form} name="resolutionHours" label="Horas que fija la resolución" type="number" inputMode="numeric" />
      <SyllabusTextInput form={form} name="weeklyModules" label="Módulos por semana" type="number" inputMode="numeric" />
    </div>
  );
}

function SyllabusPracticeFields({ form }) {
  return (
    <>
      <SyllabusTextArea form={form} name="professionalPractice" label="Prácticas profesionalizantes" />
      <SyllabusTextArea form={form} name="learningEnvironment" label="Entorno de aprendizaje" />
      <SyllabusTextArea form={form} name="teachingProfile" label="Perfil docente" />
    </>
  );
}

function SyllabusMoreFields({ form }) {
  return (
    <Collapsible className="flex flex-col gap-4">
      <CollapsibleTrigger asChild>
        <Button type="button" variant="text" className="self-start">
          Más rubros
        </Button>
      </CollapsibleTrigger>
      <CollapsibleContent className="flex flex-col gap-4">
        <SyllabusFormationFields form={form} />
        <SyllabusPracticeFields form={form} />
      </CollapsibleContent>
    </Collapsible>
  );
}

export function SyllabusEditorForm({ form, fieldsProfile, readOnly = false }) {
  return (
    <SyllabusReadOnlyContext.Provider value={readOnly}>
      <div className="flex min-w-0 flex-col gap-4">
        {fieldsProfile === 'full' ? (
          <>
            <SyllabusSection title="Formación">
              <SyllabusFormationFields form={form} />
            </SyllabusSection>
            <SyllabusCoreSections form={form} />
            <SyllabusSection title="Prácticas y entorno">
              <SyllabusPracticeFields form={form} />
            </SyllabusSection>
          </>
        ) : (
          <>
            <SyllabusCoreSections form={form} />
            <Card className="p-5">
              <SyllabusMoreFields form={form} />
            </Card>
          </>
        )}
      </div>
    </SyllabusReadOnlyContext.Provider>
  );
}
