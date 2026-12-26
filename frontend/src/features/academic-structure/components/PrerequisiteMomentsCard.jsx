import { Card } from '@/components/Card';
import { formatDate } from '@/lib/billing';
import { formatDecimal } from '@/lib/formatNumber';
import { PrerequisiteMomentFields } from '@/features/academic-structure/components/PrerequisiteMomentFields';

export function PrerequisiteMomentsCard({ prerequisite, values, creation, disabled, removeAction, onChange }) {
  return (
    <Card className="flex flex-col gap-3 p-3">
      <div className="flex items-start justify-between gap-3">
        <div className="flex min-w-0 flex-col gap-0.5">
          <b className="break-words text-size-13-5 font-bold text-ink">{prerequisite.prerequisiteSubjectName}</b>
          {prerequisite.minGrade != null && (
            <span className="text-size-12 tabular-nums text-ink-faint">Nota mínima {formatDecimal(prerequisite.minGrade)}</span>
          )}
          {creation && (
            <span className="text-size-12 text-ink-faint">
              Cargada por {creation.actorName} el {formatDate(creation.occurredAt)}
            </span>
          )}
        </div>
        {removeAction}
      </div>
      <PrerequisiteMomentFields
        idPrefix={`prerequisite-${prerequisite.id}`}
        values={values}
        disabled={disabled}
        onChange={onChange}
      />
    </Card>
  );
}
