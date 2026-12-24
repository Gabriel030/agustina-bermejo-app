import { Button } from '@/components/ui/button';

const ACTION_BUTTON = 'min-h-11 md:min-h-8';

export function PlanVersionActions({ plan, subjectCount, onActivate, onExpire, onViewSubjects, onCreateFrom, onOpenResolution, stacked = false }) {
  const withoutSubjects = subjectCount === 0;
  const reasonId = `activate-reason-${plan.id}`;
  const buttonClass = stacked ? `${ACTION_BUTTON} w-full` : ACTION_BUTTON;
  const actions = [];

  if (plan.status === 'DRAFT') {
    actions.push(
      <div key="activate" className={stacked ? 'flex w-full flex-col gap-1' : 'flex flex-col items-end gap-1'}>
        <Button
          type="button"
          variant="primary"
          size="sm"
          className={buttonClass}
          disabled={withoutSubjects}
          aria-describedby={withoutSubjects ? reasonId : undefined}
          onClick={() => onActivate(plan)}
        >
          Activar
        </Button>
        {withoutSubjects && (
          <span id={reasonId} className="text-size-12 text-ink-faint">
            Agregá materias para activar
          </span>
        )}
      </div>,
    );
  }

  if (plan.status !== 'DRAFT' && plan.locked) {
    actions.push(
      <Button key="subjects" type="button" variant="outline" size="sm" className={buttonClass} onClick={() => onViewSubjects(plan)}>
        Ver materias
      </Button>,
    );
    actions.push(
      <Button key="create-from" type="button" variant="outline" size="sm" className={buttonClass} onClick={() => onCreateFrom(plan)}>
        Crear versión nueva a partir de esta
      </Button>,
    );
  } else {
    actions.push(
      <Button key="subjects" type="button" variant="outline" size="sm" className={buttonClass} onClick={() => onViewSubjects(plan)}>
        {plan.status === 'EXPIRED' ? 'Ver materias' : 'Editar materias'}
      </Button>,
    );
  }

  if (onOpenResolution) {
    actions.push(
      <Button key="resolution" type="button" variant="outline" size="sm" className={buttonClass} onClick={() => onOpenResolution(plan)}>
        Resolución y mapeo
      </Button>,
    );
  }

  if (plan.status === 'ACTIVE') {
    actions.push(
      <Button key="expire" type="button" variant="ghost-destructive" size="sm" className={buttonClass} onClick={() => onExpire(plan)}>
        Vencer
      </Button>,
    );
  }

  return actions;
}
