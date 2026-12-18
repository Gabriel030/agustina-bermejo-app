import { useMyCalendar } from '@/features/workspace/hooks/useMyCalendar';
import { toCard } from '@/features/workspace/lib/homeCards';
import { studentUpcomingEvents, studentUpcomingRange } from '@/features/workspace/lib/studentUpcomingEvents';

const UPCOMING_CARD = { id: 'upcomingEvents', title: 'Próximos eventos', icon: 'calendar', calendarTo: '/alumno/calendario' };

export function useStudentUpcomingEvents() {
  const now = new Date();
  const { from, to } = studentUpcomingRange(now);
  const calendar = useMyCalendar(from, to);
  const source = calendar.isPending ? { ...calendar, isLoading: true } : calendar;

  return toCard(UPCOMING_CARD, [source], () => ({ events: studentUpcomingEvents(calendar.data?.events ?? [], now) }));
}
