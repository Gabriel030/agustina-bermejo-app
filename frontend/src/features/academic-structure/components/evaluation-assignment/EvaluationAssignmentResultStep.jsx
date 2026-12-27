import { AlertTriangle, CircleCheck } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { BlockedSubjectsTable } from '@/features/academic-structure/components/evaluation-assignment/EvaluationAssignmentTables';
import {
  assignmentItemsOf,
  splitAssignmentItems,
} from '@/features/academic-structure/lib/subjectEvaluationAssignment';
import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';

function plural(count, singular, many) {
  return `${count} ${pluralize(count, singular, many)}`;
}

export function EvaluationAssignmentResultStep({ outcome, scheme, onFinish }) {
  const { assignable: assigned, blocked: failedAtApply } = splitAssignmentItems(assignmentItemsOf(outcome.applied));
  const { blocked: unchangedBeforeApply } = splitAssignmentItems(assignmentItemsOf(outcome.reviewed));

  return (
    <>
      {assigned.length > 0 ? (
        <Notice tone="success" role="status" icon={CircleCheck} title={`Evaluación asignada a ${plural(assigned.length, 'materia', 'materias')}`}>
          «{scheme.name}» ya es la evaluación de esas materias. Quedó registrado en la auditoría.
        </Notice>
      ) : (
        <Notice tone="warning" role="status" icon={AlertTriangle} title="No se modificó ninguna materia">
          Ninguna de las materias seleccionadas admite el cambio.
        </Notice>
      )}
      {failedAtApply.length > 0 && (
        <section className="flex flex-col gap-3">
          <Notice
            tone="danger"
            role="alert"
            icon={AlertTriangle}
            title={plural(failedAtApply.length, 'materia cambió mientras confirmabas', 'materias cambiaron mientras confirmabas')}
          >
            No se modificaron. Revisalas y volvé a intentarlo desde el listado.
          </Notice>
          <h2 className="font-heading text-size-16 font-semibold text-ink">No se pudo asignar ({failedAtApply.length})</h2>
          <BlockedSubjectsTable items={failedAtApply} nextScheme={scheme} caption="Materias que no se pudieron asignar" />
        </section>
      )}
      {unchangedBeforeApply.length > 0 && (
        <section className="flex flex-col gap-3">
          <Notice
            tone="warning"
            role="note"
            icon={AlertTriangle}
            title={plural(unchangedBeforeApply.length, 'materia quedó sin cambios', 'materias quedaron sin cambios')}
          >
            Entrá a cada una para ver su evaluación.
          </Notice>
          <h2 className="font-heading text-size-16 font-semibold text-ink">Sin cambios ({unchangedBeforeApply.length})</h2>
          <BlockedSubjectsTable items={unchangedBeforeApply} nextScheme={scheme} caption="Materias sin cambios" />
        </section>
      )}
      <StickyActionBar summary="Listo" hint={scheme.name}>
        <Button type="button" variant="primary" onClick={onFinish}>
          Volver a Gestión académica
        </Button>
      </StickyActionBar>
    </>
  );
}
