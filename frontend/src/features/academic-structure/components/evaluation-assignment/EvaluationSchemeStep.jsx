import { Card } from '@/components/Card';
import { StickyActionBar } from '@/components/StickyActionBar';
import { DisabledReason } from '@/components/DisabledReason';
import { Button } from '@/components/ui/button';
import { SelectField } from '@/features/academic-structure/components/FormField';
import { SchemeDetailList } from '@/features/academic-structure/components/evaluation-assignment/SchemeDetailList';
import { MAX_SUBJECTS_PER_ASSIGNMENT } from '@/features/academic-structure/lib/subjectEvaluationAssignment';
import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';

const NO_SCHEME_OPTION = { value: '', label: 'Elegí un esquema' };

function reviewBlockReasonOf(subjectCount, scheme) {
  if (subjectCount > MAX_SUBJECTS_PER_ASSIGNMENT) return `Podés asignar hasta ${MAX_SUBJECTS_PER_ASSIGNMENT} materias por vez.`;
  if (!scheme) return 'Elegí un esquema para continuar.';
  return null;
}

export function EvaluationSchemeStep({ subjectCount, schemes, scheme, onSchemeChange, onCancel, onReview }) {
  const reviewBlockReason = reviewBlockReasonOf(subjectCount, scheme);
  const schemeOptions = [NO_SCHEME_OPTION, ...schemes.map((option) => ({ value: String(option.id), label: option.name }))];

  return (
    <>
      <Card className="flex flex-wrap items-center justify-between gap-3 p-4">
        <b className="font-bold text-ink">
          {subjectCount} {pluralize(subjectCount, 'materia seleccionada', 'materias seleccionadas')}
        </b>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cambiar selección
        </Button>
      </Card>
      <Card className="flex flex-col gap-4 p-4">
        <SelectField
          id="evaluation-scheme"
          label="Esquema de evaluación"
          help="Los esquemas se definen en «Esquemas de evaluación». Acá solo se elige uno ya creado."
          value={scheme ? String(scheme.id) : ''}
          onChange={(value) => onSchemeChange(value ? schemes.find((option) => String(option.id) === value) : null)}
          options={schemeOptions}
        />
        {scheme ? (
          <SchemeDetailList scheme={scheme} />
        ) : (
          <p className="m-0 text-size-13 text-ink-faint">Elegí un esquema para ver sus parciales, TPs, régimen y mínimos.</p>
        )}
      </Card>
      <StickyActionBar
        summary={scheme ? scheme.name : 'Sin esquema elegido'}
        hint={`${subjectCount} ${pluralize(subjectCount, 'materia', 'materias')}`}
      >
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancelar
        </Button>
        <DisabledReason reason={reviewBlockReason}>
          <Button type="button" variant="primary" onClick={onReview} disabled={Boolean(reviewBlockReason)}>
            Revisar
          </Button>
        </DisabledReason>
      </StickyActionBar>
    </>
  );
}
