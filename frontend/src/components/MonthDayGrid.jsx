import { useEffect, useRef, useState } from 'react';
import { NOMBRES_DIA_SEMANA, construirGrillaDeMes, toIsoDate } from '@/lib/calendario';

function chunkWeeks(cells) {
  const weeks = [];
  for (let i = 0; i < cells.length; i += 7) {
    const week = cells.slice(i, i + 7);
    while (week.length < 7) week.push(null);
    weeks.push(week);
  }
  return weeks;
}

const KEY_STEPS = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 };

export function MonthDayGrid({
  year,
  month,
  selectedIso,
  onSelect,
  onNavigate,
  label,
  renderDay,
  emptyCellClassName = '',
  initialFocusDay = 1,
}) {
  const { nombre, celdas } = construirGrillaDeMes(year, month);
  const weeks = chunkWeeks(celdas);
  const daysInMonth = new Date(year, month + 1, 0).getDate();
  const [focusedDay, setFocusedDay] = useState(initialFocusDay);
  const focusRequested = useRef(false);
  const gridRef = useRef(null);

  const selectedInMonth = selectedIso?.startsWith(`${year}-${String(month + 1).padStart(2, '0')}-`)
    ? Number(selectedIso.slice(8, 10))
    : null;
  const tabDay = Math.min(focusedDay, daysInMonth);

  useEffect(() => {
    if (!focusRequested.current) return;
    focusRequested.current = false;
    gridRef.current?.querySelector(`[data-day="${tabDay}"]`)?.focus();
  }, [year, month, tabDay]);

  function moveTo(date) {
    focusRequested.current = true;
    setFocusedDay(date.getDate());
    if (date.getFullYear() !== year || date.getMonth() !== month) {
      onNavigate(date.getFullYear(), date.getMonth());
    }
  }

  function handleKeyDown(event) {
    const day = Number(event.target.dataset?.day);
    if (!day) return;
    const weekdayIndex = (new Date(year, month, day).getDay() + 6) % 7;
    let target = null;
    if (KEY_STEPS[event.key]) target = new Date(year, month, day + KEY_STEPS[event.key]);
    else if (event.key === 'Home') target = new Date(year, month, day - weekdayIndex);
    else if (event.key === 'End') target = new Date(year, month, day + (6 - weekdayIndex));
    else if (event.key === 'PageUp') target = new Date(year, month - 1, Math.min(day, new Date(year, month, 0).getDate()));
    else if (event.key === 'PageDown') target = new Date(year, month + 1, Math.min(day, new Date(year, month + 2, 0).getDate()));
    if (!target) return;
    event.preventDefault();
    moveTo(target);
  }

  return (
    <div
      ref={gridRef}
      role="grid"
      aria-label={label ?? `${nombre} de ${year}`}
      onKeyDown={handleKeyDown}
      className="flex flex-col gap-1.5"
    >
      <div role="row" className="grid grid-cols-7 gap-1.5">
        {NOMBRES_DIA_SEMANA.map((name, index) => (
          <span
            key={`${name}-${index}`}
            role="columnheader"
            className="py-1 text-center text-size-12 font-bold uppercase tracking-widest text-ink-faint"
          >
            {name}
          </span>
        ))}
      </div>
      {weeks.map((week, weekIndex) => (
        <div key={weekIndex} role="row" className="grid grid-cols-7 gap-1.5">
          {week.map((day, dayIndex) => {
            if (day === null) return <div key={dayIndex} role="gridcell" className={emptyCellClassName} />;
            const iso = toIsoDate(year, month, day);
            const selected = selectedInMonth === day;
            return (
              <div key={dayIndex} role="gridcell" aria-selected={selected} className="min-w-0">
                {renderDay({
                  day,
                  iso,
                  dayIndex,
                  selected,
                  monthName: nombre,
                  cellProps: {
                    'data-day': day,
                    tabIndex: tabDay === day ? 0 : -1,
                  },
                  choose: () => {
                    setFocusedDay(day);
                    onSelect(iso);
                  },
                })}
              </div>
            );
          })}
        </div>
      ))}
    </div>
  );
}
