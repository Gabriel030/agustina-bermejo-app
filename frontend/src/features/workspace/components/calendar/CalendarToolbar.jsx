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

const MONTH_NAMES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
const YEAR_SPAN = 2;

const WEEK_START_OPTIONS = [
  { value: WEEK_STARTS.MONDAY, label: 'Lunes' },
  { value: WEEK_STARTS.SUNDAY, label: 'Domingo' },
];

function yearOptions(selectedYear, todayYear) {
  const first = Math.min(selectedYear, todayYear - YEAR_SPAN);
  const last = Math.max(selectedYear, todayYear + YEAR_SPAN);
  return Array.from({ length: last - first + 1 }, (_, index) => first + index);
}

export function CalendarToolbar({ view, title, selectedDate, todayYear, onChangeView, onToday, onShift, onSelectMonth, weekStart, onChangeWeekStart }) {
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
        <NativeSelect aria-label="Mes" value={selectedDate.getMonth()} onChange={(event) => onSelectMonth(selectedDate.getFullYear(), Number(event.target.value))} className="w-auto first-letter:uppercase">
          {MONTH_NAMES.map((name, index) => (
            <option key={name} value={index}>
              {name}
            </option>
          ))}
        </NativeSelect>
        <NativeSelect aria-label="Año" value={selectedDate.getFullYear()} onChange={(event) => onSelectMonth(Number(event.target.value), selectedDate.getMonth())} className="w-auto">
          {yearOptions(selectedDate.getFullYear(), todayYear).map((year) => (
            <option key={year} value={year}>
              {year}
            </option>
          ))}
        </NativeSelect>
        <h2 aria-live="polite" className={view === 'week' ? 'font-heading text-size-17 font-bold text-ink first-letter:uppercase' : 'sr-only'}>
          {title}
        </h2>
      </div>
      <div className="flex flex-wrap items-center gap-3">
      <KpiSegmentedGroup label="La semana empieza el">
        {WEEK_START_OPTIONS.map(({ value, label }) => (
          <KpiFilterChip key={value} variant="segmented" label={label} pressed={weekStart === value} onClick={() => onChangeWeekStart(value)} className="min-h-11 sm:min-h-0" />
        ))}
      </KpiSegmentedGroup>
      <KpiSegmentedGroup label="Vista del calendario">
        {VIEWS.map(({ value, label }) => (
          <KpiFilterChip key={value} variant="segmented" label={label} pressed={view === value} onClick={() => onChangeView(value)} className="min-h-11 sm:min-h-0" />
        ))}
      </KpiSegmentedGroup>
      </div>
    </div>
  );
}
