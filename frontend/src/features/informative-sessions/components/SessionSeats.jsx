import { ProgressBar } from '@/components/ProgressBar';
import { StatusPill } from '@/components/StatusPill';
import { isSessionFull } from '@/features/enrollment';

export function SessionSeats({ session, showFullPill = false }) {
  const full = isSessionFull(session);
  const limited = session.capacity != null;
  const percent = limited ? Math.round((session.registrationCount * 100) / session.capacity) : 0;
  return (
    <div className="flex items-center justify-between gap-3">
      <div className="min-w-0 flex-1">
        {limited ? (
          <ProgressBar
            value={percent}
            label={`${session.registrationCount} de ${session.capacity}`}
            showValue={false}
            tone={full ? 'warning' : 'accent'}
            className="[&_span]:font-semibold [&_span]:tabular-nums [&_span]:text-size-13 [&_span]:text-ink"
          />
        ) : (
          <span className="text-size-13 font-semibold tabular-nums text-ink">
            {session.registrationCount} <span className="font-medium text-ink-soft">sin tope</span>
          </span>
        )}
      </div>
      {showFullPill && full && <StatusPill tone="warning">Completa</StatusPill>}
    </div>
  );
}
