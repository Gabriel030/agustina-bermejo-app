import { ChevronLeft, ChevronRight } from 'lucide-react';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Button } from '@/components/ui/button';
import { NativeSelect } from '@/components/ui/native-select';
import { WEEK_STARTS } from '@/features/workspace/lib/studentCalendar';

const VIEWS = [
  { value: 'month', label: 'Mes' },
  { value: 'week', label: 'Semana' },
  { value: 'agenda', label: 'Agenda' },
];

export function CalendarToolbar({ view, title, onChangeView, onToday, onShift, weekStart, onChangeWeekStart }) {
  const unitLabel = view === 'week' ? 'Semana' : 'Mes';
  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <div className="flex items-center gap-2">
        <Button variant="outline" onClick={onToday} className="max-md:min-h-11">
          Hoy
        </Button>
        <Button variant="outline" size="icon" className="max-md:size-11" aria-label={`${unitLabel} anterior`} onClick={() => onShift(-1)}>
          <ChevronLeft aria-hidden="true" />
        </Button>
        <Button variant="outline" size="icon" className="max-md:size-11" aria-label={`${unitLabel} siguiente`} onClick={() => onShift(1)}>
          <ChevronRight aria-hidden="true" />
        </Button>
        <h2 aria-live="polite" className="font-heading text-size-17 font-bold text-ink first-letter:uppercase">
          {title}
        </h2>
      </div>
      <div className="flex flex-wrap items-center gap-3">
      <label htmlFor="calendar-week-start" className="flex items-center gap-2 text-size-13 text-ink-soft">
        La semana empieza el
        <NativeSelect id="calendar-week-start" value={weekStart} onChange={(event) => onChangeWeekStart(Number(event.target.value))} className="w-auto">
          <option value={WEEK_STARTS.MONDAY}>lunes</option>
          <option value={WEEK_STARTS.SUNDAY}>domingo</option>
        </NativeSelect>
      </label>
      <KpiSegmentedGroup label="Vista del calendario">
        {VIEWS.map(({ value, label }) => (
          <KpiFilterChip key={value} variant="segmented" label={label} pressed={view === value} onClick={() => onChangeView(value)} className="min-h-11 sm:min-h-0" />
        ))}
      </KpiSegmentedGroup>
      </div>
    </div>
  );
}
