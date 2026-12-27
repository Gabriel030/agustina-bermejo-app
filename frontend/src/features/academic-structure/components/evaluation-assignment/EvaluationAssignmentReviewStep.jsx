import { useState } from 'react';
import { AlertTriangle, Info } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { DisabledReason } from '@/components/DisabledReason';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import {
  AssignableSubjectsTable,
  BlockedSubjectsTable,
} from '@/features/academic-structure/components/evaluation-assignment/EvaluationAssignmentTables';
import {
  assignmentItemsOf,
  splitAssignmentItems,
} from '@/features/academic-structure/lib/subjectEvaluationAssignment';
import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';
import {
  useAssignSubjectEvaluationScheme,
  useSubjectEvaluationAssignmentPreview,
} from '@/features/academic-structure/hooks/useSubjectEvaluationAssignment';

function plural(count, singular, many) {
  return `${count} ${pluralize(count, singular, many)}`;
}

function assignReasonOf(assignableCount) {
  return assignableCount === 0 ? 'Ninguna materia admite el cambio. Volvé y cambiá el esquema o la selección.' : null;
}

export function EvaluationAssignmentReviewStep({ subjectIds, evaluationSchemeId, nextScheme, schemeById, onBack, onAssigned }) {
  const preview = useSubjectEvaluationAssignmentPreview({ subjectIds, evaluationSchemeId });
  const assignment = useAssignSubjectEvaluationScheme();
  const [applyError, setApplyError] = useState(null);

  if (preview.isPending) return <Skeleton className="h-64" />;
  if (preview.isError) return <LoadErrorState error={preview.error} onRetry={preview.refetch} resource="el resumen de la asignación" />;

  const { assignable, blocked } = splitAssignmentItems(assignmentItemsOf(preview.data));
  const assignableIds = assignable.map((item) => item.subjectId);
  const withLoadedGrades = assignable.filter((item) => item.hasLoadedGrades);
  const assignReason = assignReasonOf(assignable.length);

  function assign() {
    setApplyError(null);
    assignment.mutate(
      { subjectIds: assignableIds, evaluationSchemeId },
      {
        onSuccess: (applied) => onAssigned({ reviewed: preview.data, applied }),
        onError: (error) => setApplyError(describeError(error).message),
      },
    );
  }

  return (
    <>
      <Notice
        tone={assignable.length ? 'neutral' : 'warning'}
        role="status"
        icon={assignable.length ? Info : AlertTriangle}
        title={
          assignable.length
            ? `Se asigna «${nextScheme.name}» a ${assignable.length} de ${subjectIds.length} materias`
            : `Ninguna de las ${subjectIds.length} materias admite el cambio`
        }
      >
        {blocked.length
          ? `${plural(blocked.length, 'no se puede modificar y queda', 'no se pueden modificar y quedan')} como está.`
          : 'No hay materias que queden afuera.'}
      </Notice>
      {withLoadedGrades.length > 0 && (
        <Notice
          tone="warning"
          role="note"
          icon={AlertTriangle}
          title={plural(withLoadedGrades.length, 'materia tiene notas cargadas', 'materias tienen notas cargadas')}
        >
          El esquema nuevo las admite: no se pierde ninguna nota. Las condiciones de aprobación de sus alumnos se recalculan con
          las reglas nuevas; volver al esquema anterior las recalcula de nuevo.
        </Notice>
      )}
      {applyError && (
        <Notice tone="danger" role="alert" icon={AlertTriangle} title="No pudimos asignar la evaluación">
          {applyError} Reintentá en unos segundos.
        </Notice>
      )}
      {assignable.length > 0 && (
        <section className="flex flex-col gap-3">
          <h2 className="font-heading text-size-16 font-semibold text-ink">
            Se asignará a {plural(assignable.length, 'materia', 'materias')}
          </h2>
          <AssignableSubjectsTable items={assignable} schemeById={schemeById} nextScheme={nextScheme} />
        </section>
      )}
      {blocked.length > 0 && (
        <section className="flex flex-col gap-3">
          <h2 className="font-heading text-size-16 font-semibold text-ink">No se pueden modificar ({blocked.length})</h2>
          <BlockedSubjectsTable items={blocked} nextScheme={nextScheme} caption="Materias que no se pueden modificar" />
        </section>
      )}
      <StickyActionBar
        summary={assignable.length ? `Asignar a ${plural(assignable.length, 'materia', 'materias')}` : 'Nada para asignar'}
        hint={`${nextScheme.name}${blocked.length ? ` · ${plural(blocked.length, 'queda', 'quedan')} afuera` : ''}`}
      >
        <Button type="button" variant="outline" onClick={onBack} disabled={assignment.isPending}>
          Volver
        </Button>
        <DisabledReason reason={assignReason}>
          <Button
            type="button"
            variant="primary"
            onClick={assign}
            disabled={Boolean(assignReason) || assignment.isPending}
            loading={assignment.isPending}
          >
            {applyError ? 'Reintentar asignación' : `Asignar a ${plural(assignable.length, 'materia', 'materias')}`}
          </Button>
        </DisabledReason>
      </StickyActionBar>
    </>
  );
}
