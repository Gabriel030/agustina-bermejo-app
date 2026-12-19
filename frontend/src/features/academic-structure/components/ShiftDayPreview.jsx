import { formatMinutes } from '@/features/academic-structure/lib/classroomModules';
import {
  DAY_END_MINUTES,
  DAY_START_MINUTES,
  activeSegments,
  gapNotes,
  overlapSegments,
  previewSummary,
} from '@/features/academic-structure/lib/shiftRanges';

const SEGMENT_TONES = {
  MORNING: 'bg-warning-bg',
  AFTERNOON: 'bg-accent-soft',
  EVENING: 'bg-neutral-bg',
};
const HOUR_MARKS = [6, 9, 12, 15, 18, 21, 24];
const DAY_SPAN = DAY_END_MINUTES - DAY_START_MINUTES;

function percent(minutes) {
  return Math.max(0, Math.min(100, ((minutes - DAY_START_MINUTES) / DAY_SPAN) * 100));
}

export function ShiftDayPreview({ draft }) {
  const segments = activeSegments(draft);
  const overlaps = overlapSegments(segments);
  const gaps = gapNotes(segments);
  const summary = previewSummary(segments);
  return (
    <div className="flex flex-col gap-2">
      <div role="img" aria-label={`Vista previa de los turnos de ${formatMinutes(DAY_START_MINUTES)} a 24:00: ${summary}`}>
        <div className="relative h-10 rounded-control border border-dashed border-border bg-surface">
          {segments.map((segment) => (
            <div
              key={segment.shift}
              data-testid={`segment-${segment.shift}`}
              className={`absolute inset-y-0 grid place-items-center overflow-hidden whitespace-nowrap rounded-sm border border-border text-size-12 font-bold text-ink ${SEGMENT_TONES[segment.shift]}`}
              style={{ left: `${percent(segment.start)}%`, width: `${percent(segment.end) - percent(segment.start)}%` }}
            >
              {percent(segment.end) - percent(segment.start) > 12 ? segment.label : ''}
            </div>
          ))}
          {overlaps.map((overlap) => (
            <div
              key={`${overlap.start}-${overlap.end}`}
              data-testid="overlap"
              className="absolute inset-y-0 rounded-sm bg-danger/40"
              style={{ left: `${percent(overlap.start)}%`, width: `${percent(overlap.end) - percent(overlap.start)}%` }}
            />
          ))}
        </div>
        <div className="mt-1 flex justify-between text-size-12 text-ink-soft" aria-hidden="true">
          {HOUR_MARKS.map((hour) => (
            <span key={hour}>{String(hour).padStart(2, '0')}</span>
          ))}
        </div>
      </div>
      <p className="text-size-13 text-ink-soft">
        {summary}
        {gaps.length > 0 && ` · ${gaps.join(' · ')}`}
      </p>
    </div>
  );
}
