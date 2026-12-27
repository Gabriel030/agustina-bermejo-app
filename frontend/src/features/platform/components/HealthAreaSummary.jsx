import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { areaOf, areaVerdict, healthAreas, opensReasons } from '@/features/platform/lib/healthAreas';

function AreaReasons({ area }) {
  if (!area?.reasons?.length) return null;
  return (
    <details open={opensReasons(area)} className="text-size-13 text-ink-soft">
      <summary className="cursor-pointer font-semibold text-ink">Qué pasa</summary>
      <ul className="mt-1 list-disc pl-5">
        {area.reasons.map((reason) => (
          <li key={reason}>{reason}</li>
        ))}
      </ul>
    </details>
  );
}

function AreaCard({ area, state, healthArea }) {
  const verdict = areaVerdict(state, healthArea);
  return (
    <Card role="group" aria-label={area.title} className="flex min-h-24 flex-col gap-2 p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h3 className="font-heading text-size-14 font-semibold text-ink">{area.title}</h3>
        {verdict && <StatusPill tone={verdict.tone}>{verdict.label}</StatusPill>}
      </div>
      <p className="text-size-14 font-semibold tabular-nums text-ink">{area.headline}</p>
      {area.detail && <p className="text-size-13 tabular-nums text-ink-soft">{area.detail}</p>}
      <AreaReasons area={healthArea} />
    </Card>
  );
}

export function HealthAreaSummary({ report, state, areas }) {
  return (
    <div role="group" aria-label="Resumen por área" className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
      {healthAreas(report).map((area) => (
        <AreaCard key={area.id} area={area} state={state} healthArea={areaOf(areas, area.healthArea)} />
      ))}
    </div>
  );
}
