import { describe, expect, it } from 'vitest';
import { studentUpcomingEvents } from '@/features/workspace/lib/studentUpcomingEvents';

const NOW = new Date(2026, 10, 21, 15, 0);

function event(overrides) {
  return { id: 'e', type: 'CLASS', date: '2026-11-21', startTime: '18:00', endTime: '20:00', title: 'Clase', place: null, status: 'SCHEDULED', ...overrides };
}

describe('studentUpcomingEvents', () => {
  it('dropsATodayClassThatAlreadyEnded', () => {
    const ended = event({ id: 'ended', startTime: '10:00', endTime: '12:00' });
    const upcoming = event({ id: 'upcoming' });
    expect(studentUpcomingEvents([ended, upcoming], NOW).map((item) => item.id)).toEqual(['upcoming']);
  });

  it('keepsATodayClassThatIsStillRunning', () => {
    const running = event({ id: 'running', startTime: '14:00', endTime: '16:00' });
    expect(studentUpcomingEvents([running], NOW)).toHaveLength(1);
  });

  it('keepsAllDayEventsOfToday', () => {
    const allDay = event({ id: 'holiday', type: 'HOLIDAY', startTime: null, endTime: null });
    expect(studentUpcomingEvents([allDay], NOW)).toHaveLength(1);
  });

  it('keepsEndedLookingEventsOfFutureDays', () => {
    const tomorrow = event({ id: 'tomorrow', date: '2026-11-22', startTime: '08:00', endTime: '09:00' });
    expect(studentUpcomingEvents([tomorrow], NOW)).toHaveLength(1);
  });

  it('mapsEvaluationEventsToTheEvaluationType', () => {
    const evaluation = event({ id: 'eval', type: 'EVALUATION', date: '2026-11-25', startTime: null, endTime: null, title: 'Parcial 2' });
    expect(studentUpcomingEvents([evaluation], NOW)[0]).toMatchObject({ id: 'eval', type: 'evaluation', title: 'Parcial 2' });
  });

  it('namesTheSubjectInTheSubtitleOfEvaluations', () => {
    const evaluation = event({ id: 'eval', type: 'EVALUATION', date: '2026-11-25', startTime: null, endTime: null, title: 'Parcial 2', subjectName: 'Didáctica General' });
    expect(studentUpcomingEvents([evaluation], NOW)[0].subtitle).toBe('Didáctica General');
  });

  it('keepsOnlyEventsWithinTheNextTwoWeeks', () => {
    const inside = event({ id: 'inside', date: '2026-12-05', startTime: null, endTime: null });
    const outside = event({ id: 'outside', date: '2026-12-06', startTime: null, endTime: null });
    expect(studentUpcomingEvents([inside, outside], NOW).map((item) => item.id)).toEqual(['inside']);
  });

  it('doesNotCapTheNumberOfEventsInsideTheWindow', () => {
    const many = Array.from({ length: 9 }, (_, index) => event({ id: `e${index}`, date: '2026-11-25', startTime: null, endTime: null }));
    expect(studentUpcomingEvents(many, NOW)).toHaveLength(9);
  });
});
