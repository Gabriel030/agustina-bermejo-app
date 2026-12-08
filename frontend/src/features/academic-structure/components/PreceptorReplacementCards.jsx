import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';
import {
  REPLACEMENT_ACTION_LABELS,
  formatIsoDate,
  replacementActionFor,
  replacementCommissionNames,
  replacementStatus,
} from '@/features/academic-structure/lib/preceptorReplacement';

function ReplacementCard({ coverage, onAction }) {
  const names = replacementCommissionNames(coverage);
  const status = replacementStatus(coverage);
  const action = replacementActionFor(coverage);
  return (
    <li className="flex flex-col gap-3 rounded-control border border-border bg-card p-4">
      <div className="flex flex-col gap-1">
        <h3 className="text-size-14 font-semibold text-ink">
          {coverage.holderName} → {coverage.replacementName}
        </h3>
        <span className="text-size-12 text-ink-soft">
          {names.length} {pluralize(names.length, 'asignación', 'asignaciones')} · {names.join(' · ')}
        </span>
      </div>
      <dl className="grid grid-cols-2 gap-2 text-size-13">
        <div className="flex flex-col">
          <dt className="text-size-12 text-ink-faint">Desde</dt>
          <dd className="tabular-nums text-ink-soft">{formatIsoDate(coverage.startsOn)}</dd>
        </div>
        <div className="flex flex-col">
          <dt className="text-size-12 text-ink-faint">Hasta</dt>
          <dd className="tabular-nums text-ink-soft">{formatIsoDate(coverage.endsOn)}</dd>
        </div>
      </dl>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <StatusPill tone={status.tone}>{status.text}</StatusPill>
        {action && (
          <Button type="button" variant="outline" className="min-h-11" onClick={() => onAction({ coverage, action })}>
            {REPLACEMENT_ACTION_LABELS[action]}
          </Button>
        )}
      </div>
    </li>
  );
}

export function PreceptorReplacementCards({ coverages, onAction }) {
  return (
    <ul className="flex flex-col gap-3">
      {coverages.map((coverage) => (
        <ReplacementCard key={coverage.id} coverage={coverage} onAction={onAction} />
      ))}
    </ul>
  );
}
