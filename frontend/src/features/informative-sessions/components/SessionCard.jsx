import { Button } from '@/components/ui/button';
import { GlassCard } from '@/components/GlassCard';
import { SessionSeats } from '@/features/informative-sessions/components/SessionSeats';
import { describeSchedule } from '@/features/informative-sessions/lib/sessionSchedule';
import { MODALITY_LABELS } from '@/features/informative-sessions/lib/sessionForm';

export function SessionCard({ session, programName, showFullPill, onOpen }) {
  const schedule = describeSchedule(session);
  const place = session.modality === 'IN_PERSON' && session.location ? session.location : MODALITY_LABELS[session.modality];
  return (
    <GlassCard interactive className="flex flex-col gap-2.5 p-4" onClick={() => onOpen(session)}>
      <div className="flex items-start gap-3">
        <span
          role="img"
          aria-label={schedule.accessibleLabel}
          className="flex w-13 flex-none flex-col items-center rounded-control border border-border py-1 text-center leading-tight"
        >
          <b className="font-heading text-size-16 font-bold text-ink">{schedule.dayNumber}</b>
          <span className="text-size-12 font-bold tracking-wider text-ink-faint uppercase">{schedule.monthShort}</span>
        </span>
        <div className="min-w-0 flex-1">
          <Button
            type="button"
            variant="ghost"
            size="inline"
            className="justify-start text-left font-heading text-size-14 leading-snug font-semibold text-ink hover:bg-transparent"
            onClick={(event) => {
              event.stopPropagation();
              onOpen(session);
            }}
          >
            {session.title}
          </Button>
          {programName && <div className="text-size-13 text-ink-soft">{programName}</div>}
        </div>
      </div>
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-size-13 text-ink-soft">
        <span>{place}</span>
        <span className="tabular-nums">{schedule.time}</span>
      </div>
      <SessionSeats session={session} showFullPill={showFullPill} />
    </GlassCard>
  );
}
