import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { usePlatformOverview } from '@/features/platform/hooks/usePlatformOverview';
import { HEALTH_STATES, HEALTH_STATE_ORDER, healthStateOf, lastReportAgeText, reasonsSummary } from '@/features/platform/lib/instanceHealth';
import { ENVIRONMENT_LABELS, PLATFORM_BASE_PATH } from '@/features/platform/lib/instituteView';
import { cn } from '@/lib/utils';

const COUNT_TONE_CLASS = { danger: 'text-danger-ink', warning: 'text-warning-ink' };

function StateCount({ state, count }) {
  const { label, tone } = HEALTH_STATES[state];
  return (
    <div className="flex min-h-11 flex-col justify-center gap-0.5 rounded-control border border-border px-3 py-2">
      <span className="text-size-12 font-semibold text-ink-soft">{label}</span>
      <b className={cn('text-size-22 leading-tight tabular-nums text-ink', count > 0 && COUNT_TONE_CLASS[tone])}>{count}</b>
    </div>
  );
}

function AttentionRow({ item }) {
  const state = healthStateOf(item.health.state);
  const summary = reasonsSummary(item.health);
  return (
    <li className="flex min-h-11 flex-wrap items-center gap-x-3 gap-y-1 py-2">
      <Link to={`${PLATFORM_BASE_PATH}/institutos/${item.instituteId}`} className="inline-flex min-h-11 items-center font-bold text-ink hover:underline">
        {item.name}
      </Link>
      <StatusPill tone={state.tone}>{state.label}</StatusPill>
      {summary && (
        <span className="text-size-13 text-ink-soft">
          {summary.first}
          {summary.more > 0 && ` (+${summary.more})`}
        </span>
      )}
      <span className="text-size-12 tabular-nums text-ink-faint">Último reporte: {lastReportAgeText(item.lastReportAt)}</span>
    </li>
  );
}

function OverviewContent({ overview, environmentLabel }) {
  return (
    <Card as="section" aria-label={`Resumen de salud de ${environmentLabel}`} className="flex flex-col gap-3 p-4">
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-6">
        {HEALTH_STATE_ORDER.map((state) => (
          <StateCount key={state} state={state} count={overview.counts[state] ?? 0} />
        ))}
      </div>
      {overview.attention.length > 0 && (
        <div className="flex flex-col">
          <h2 className="font-heading text-size-14 font-semibold text-ink">Requieren atención</h2>
          <ul className="divide-y divide-border">
            {overview.attention.map((item) => (
              <AttentionRow key={item.instituteId} item={item} />
            ))}
          </ul>
        </div>
      )}
    </Card>
  );
}

export function PlatformOverviewStrip({ environment }) {
  const query = usePlatformOverview(environment);
  const environmentLabel = ENVIRONMENT_LABELS[environment];

  if (query.isLoading) {
    return (
      <div role="status" aria-label="Cargando el resumen de salud">
        <Skeleton className="h-24 w-full" />
      </div>
    );
  }
  if (query.isError) return <LoadErrorState error={query.error} onRetry={query.refetch} resource="el resumen de salud" />;
  if (query.data.total === 0) return null;
  return <OverviewContent overview={query.data} environmentLabel={environmentLabel} />;
}
