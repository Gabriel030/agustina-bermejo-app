import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { areaVerdict, healthAreas } from '@/features/platform/lib/healthAreas';

function AreaCard({ area, verdict }) {
  return (
    <Card className="flex min-h-24 flex-col gap-2 p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h3 className="font-heading text-size-14 font-semibold text-ink">{area.title}</h3>
        {verdict && <StatusPill tone={verdict.tone}>{verdict.label}</StatusPill>}
      </div>
      <p className="text-size-14 font-semibold tabular-nums text-ink">{area.headline}</p>
      {area.detail && <p className="text-size-13 tabular-nums text-ink-soft">{area.detail}</p>}
    </Card>
  );
}

export function HealthAreaSummary({ report, state }) {
  const verdict = areaVerdict(state);
  return (
    <div role="group" aria-label="Resumen por área" className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
      {healthAreas(report).map((area) => (
        <AreaCard key={area.id} area={area} verdict={verdict} />
      ))}
    </div>
  );
}
