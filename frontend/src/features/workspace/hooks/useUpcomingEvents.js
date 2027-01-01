import { isCustomStaffRoleBase } from '@/lib/appPaths';
import { useMesas } from '@/features/evaluation';
import { useComisionesDictadas, useHolidays, useTerminos } from '@/features/academic-structure';
import { toCard } from '@/features/workspace/lib/homeCards';
import { upcomingEvents, upcomingWindow } from '@/features/workspace/lib/upcomingEvents';

const UPCOMING_CARD = { id: 'upcomingEvents', title: 'Próximos eventos', icon: 'calendar' };

const CALENDAR_DESTINATION_BY_ROLE = {
  docente: '/calendario',
  director: '/oferta-academica/calendario',
  preceptor: '/oferta-academica/calendario',
  administrativo: '/calendario',
};

function withoutDuplicateHolidays(holidays) {
  return [...new Map(holidays.map((holiday) => [holiday.id, holiday])).values()];
}

function asLoadingWhenPending(query) {
  return query.isPending ? { ...query, isLoading: true } : query;
}

export function useUpcomingEvents(role) {
  const now = new Date();
  const { from, to } = upcomingWindow(now);
  const boards = useMesas('SCHEDULED');
  const holidaysOfStartYear = useHolidays(Number(from.slice(0, 4)));
  const holidaysOfEndYear = useHolidays(Number(to.slice(0, 4)));
  const terms = useTerminos();
  const showsClasses = role === 'docente';
  const sections = useComisionesDictadas(showsClasses);
  const sources = [boards, holidaysOfStartYear, holidaysOfEndYear, terms, ...(showsClasses ? [sections] : [])];

  return toCard({ ...UPCOMING_CARD, calendarTo: CALENDAR_DESTINATION_BY_ROLE[role] ?? (isCustomStaffRoleBase(role) ? '/calendario' : undefined) }, sources.map(asLoadingWhenPending), () => {
    const events = upcomingEvents(
      {
        boards: boards.data ?? [],
        holidays: withoutDuplicateHolidays([...(holidaysOfStartYear.data ?? []), ...(holidaysOfEndYear.data ?? [])]),
        terms: terms.data ?? [],
        sections: showsClasses ? (sections.data ?? []) : [],
        role,
      },
      now,
    );
    return { events };
  });
}
