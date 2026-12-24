import { useState } from 'react';
import { CalendarPlus, SlidersHorizontal } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { MissingHolidaysNotice } from '@/features/academic-structure';
import { CalendarEventDetail } from '@/features/workspace/components/calendar/CalendarEventDetail';
import { STUDENT_FILTER_TYPES, TEACHER_FILTER_TYPES } from '@/features/workspace/components/calendar/calendarEventMeta';
import { CalendarExportPanel } from '@/features/workspace/components/calendar/CalendarExportPanel';
import { CalendarDayAgenda } from '@/features/workspace/components/calendar/CalendarDayAgenda';
import { CalendarFilters } from '@/features/workspace/components/calendar/CalendarFilters';
import { CalendarMonthGrid, CalendarWeekColumns, CalendarWeekStrip } from '@/features/workspace/components/calendar/CalendarGrid';
import { CalendarLegend } from '@/features/workspace/components/calendar/CalendarLegend';
import { CalendarMonthAgenda } from '@/features/workspace/components/calendar/CalendarMonthAgenda';
import { CalendarLoadError, CalendarNoEnrollmentsBanner, CalendarNoTeachingBanner, CalendarSkeleton } from '@/features/workspace/components/calendar/CalendarStates';
import { CalendarToolbar } from '@/features/workspace/components/calendar/CalendarToolbar';
import { useLocation } from 'react-router-dom';
import { useReturnFocus } from '@/features/workspace/hooks/useReturnFocus';
import { useStudentCalendarState } from '@/features/workspace/hooks/useStudentCalendarState';
import { formatDayLong, formatMonthTitle, formatUpdatedAt, formatWeekTitle } from '@/features/workspace/lib/studentCalendar';

const STAFF_SEGMENTS = ['docente', 'preceptor', 'administrativo', 'subdirector', 'director'];

function CalendarHeaderAction({ updatedLabel, canExport, onOpenExport }) {
  return (
    <div className="flex flex-wrap items-center gap-3">
      {updatedLabel && <span className="text-size-12 text-ink-soft tabular-nums">{updatedLabel}</span>}
      {canExport && (
        <Button variant="primary" onClick={onOpenExport} className="max-md:min-h-11">
          <CalendarPlus aria-hidden="true" />
          Agregar a mi calendario
        </Button>
      )}
    </div>
  );
}

function CalendarBody({ state, onSelectEvent }) {
  const { view, isDesktop, eventsByDay, todayKey, selectedKey, monthKey } = state;
  const common = { eventsByDay, todayKey, selectedKey, onSelectDay: state.selectDay, onSelectEvent };
  if (view === 'agenda') {
    return <CalendarMonthAgenda monthDays={state.monthDays} eventsByDay={eventsByDay} todayKey={todayKey} onSelectEvent={onSelectEvent} />;
  }
  if (view === 'week') {
    return isDesktop ? (
      <CalendarWeekColumns days={state.weekDays} {...common} />
    ) : (
      <CalendarWeekStrip days={state.weekDays} {...common} />
    );
  }
  return <CalendarMonthGrid days={state.gridDays} monthKey={monthKey} compact={!isDesktop} {...common} />;
}

function SelectedDayBlock({ state, onSelectEvent, stacked = false }) {
  return (
    <section aria-labelledby="calendar-selected-day" className="flex flex-col gap-3">
      <h2 id="calendar-selected-day" className="font-heading text-size-14 font-semibold text-ink first-letter:uppercase">
        {formatDayLong(state.selectedKey, state.todayKey)}
      </h2>
      <CalendarDayAgenda events={state.selectedDayEvents} onSelectEvent={onSelectEvent} stacked={stacked} />
    </section>
  );
}

function FiltersBlock({ state, types }) {
  return (
    <CalendarFilters
      types={types}
      activeTypes={state.activeTypes}
      counts={state.counts}
      subject={state.subject}
      subjects={state.subjects}
      onToggleType={state.toggleType}
      onChangeSubject={state.setSubject}
    />
  );
}

export function AlumnoCalendario() {
  const segment = useLocation().pathname.split('/')[1];
  const isStudent = !STAFF_SEGMENTS.includes(segment);
  const isTeacher = segment === 'docente';
  const filterTypes = isTeacher ? TEACHER_FILTER_TYPES : STUDENT_FILTER_TYPES;
  const state = useStudentCalendarState();
  const [filtersOpen, setFiltersOpen] = useState(false);
  const { query, view, isDesktop } = state;
  const [detailEvent, setDetailEvent] = useState(null);
  const [exportOpen, setExportOpen] = useState(false);
  const detailFocus = useReturnFocus();
  const exportFocus = useReturnFocus();
  const onSelectEvent = (event) => {
    detailFocus.remember();
    state.selectDay(event.date);
    setDetailEvent(event);
  };
  const showDayBlock = view !== 'agenda';
  const title = view === 'week' ? formatWeekTitle(state.selectedDate, state.weekStart) : formatMonthTitle(state.selectedDate);

  let content;
  if (query.isPending) content = <CalendarSkeleton />;
  else if (query.isError) content = <CalendarLoadError onRetry={() => query.refetch()} />;
  else {
    content = (
      <div className="flex flex-col gap-4">
        {isStudent && state.hasNoEnrollments && <CalendarNoEnrollmentsBanner />}
        {isTeacher && state.hasNoEnrollments && <CalendarNoTeachingBanner />}
        <div className="grid items-start gap-4 md:grid-cols-[minmax(0,1fr)_300px]">
          <div className="flex min-w-0 flex-col gap-3">
            <Card className="flex flex-col gap-3 p-3 sm:p-4">
              <div aria-busy={state.isRangeLoading} className={cn('flex flex-col gap-3', state.isRangeLoading && 'opacity-60')}>
                <CalendarBody state={state} onSelectEvent={onSelectEvent} />
              </div>
            </Card>
            <CalendarLegend types={filterTypes} />
            {!isDesktop && showDayBlock && (
              <Card className="p-4">
                <SelectedDayBlock state={state} onSelectEvent={onSelectEvent} />
              </Card>
            )}
          </div>
          {isDesktop && (
            <aside className="flex flex-col gap-4">
              <Card className="p-4">
                <FiltersBlock state={state} types={filterTypes} />
              </Card>
              {showDayBlock && (
                <Card className="p-4">
                  <SelectedDayBlock state={state} onSelectEvent={onSelectEvent} stacked />
                </Card>
              )}
            </aside>
          )}
        </div>
      </div>
    );
  }

  return (
    <PageContainer title="Calendario" action={<CalendarHeaderAction updatedLabel={formatUpdatedAt(state.generatedAt, state.todayKey)} canExport={isStudent} onOpenExport={() => {
          exportFocus.remember();
          setExportOpen(true);
        }} />}>
      <CalendarToolbar view={view} title={title} onChangeView={state.setView} onToday={state.goToToday} onShift={state.shift} selectedDate={state.selectedDate} todayYear={state.today.getFullYear()} onSelectMonth={state.selectMonth} weekStart={state.weekStart} onChangeWeekStart={state.setWeekStart} />
      <MissingHolidaysNotice holidaysPath={`/${segment}/feriados`} />
      {!isDesktop && (
        <div className="flex flex-col gap-3">
          <Button
            variant="outline"
            aria-expanded={filtersOpen}
            aria-controls="calendar-mobile-filters"
            onClick={() => setFiltersOpen((open) => !open)}
            className="min-h-11 self-start"
          >
            <SlidersHorizontal aria-hidden="true" />
            Filtros
            {state.hasActiveFilter && <span role="img" aria-label="con filtros activos" className="size-2 rounded-full bg-primary" />}
          </Button>
          {filtersOpen && (
            <Card id="calendar-mobile-filters" className="p-4">
              <FiltersBlock state={state} types={filterTypes} />
            </Card>
          )}
        </div>
      )}
      {content}
      <CalendarEventDetail event={detailEvent} onClose={() => setDetailEvent(null)} onCloseAutoFocus={detailFocus.restore} isDesktop={isDesktop} />
      <CalendarExportPanel open={exportOpen} onOpenChange={setExportOpen} onCloseAutoFocus={exportFocus.restore} isDesktop={isDesktop} />
    </PageContainer>
  );
}
