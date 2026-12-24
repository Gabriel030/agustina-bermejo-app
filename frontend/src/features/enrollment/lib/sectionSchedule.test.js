import { describe, expect, it } from 'vitest';
import { describeSchedule, schedulesOverlap } from '@/features/enrollment/lib/sectionSchedule';

const slot = (dayOfWeek, startTime, endTime) => ({ dayOfWeek, startTime, endTime, classroomName: 'Aula 3' });

describe('describeSchedule', () => {
  it('describes a single slot as day and time range', () => {
    expect(describeSchedule([slot('MONDAY', '18:00:00', '20:00:00')])).toBe('Lunes 18:00–20:00');
  });

  it('orders several slots by day and start time, separated by a middle dot', () => {
    const slots = [slot('THURSDAY', '18:00:00', '20:00:00'), slot('TUESDAY', '19:00:00', '21:00:00'), slot('TUESDAY', '08:00:00', '10:00:00')];

    expect(describeSchedule(slots)).toBe('Martes 08:00–10:00 · Martes 19:00–21:00 · Jueves 18:00–20:00');
  });

  it('reads Sunday and Saturday as Sábado and Domingo', () => {
    expect(describeSchedule([slot('SUNDAY', '09:00:00', '10:00:00'), slot('SATURDAY', '09:00:00', '10:00:00')])).toBe(
      'Sábado 09:00–10:00 · Domingo 09:00–10:00',
    );
  });

  it('says Horario a confirmar when the section has no slots', () => {
    expect(describeSchedule([])).toBe('Horario a confirmar');
  });
});

describe('schedulesOverlap', () => {
  it('detects overlap on the same day when the intervals cross', () => {
    expect(schedulesOverlap([slot('TUESDAY', '18:00:00', '20:00:00')], [slot('TUESDAY', '19:00:00', '21:00:00')])).toBe(true);
  });

  it('detects overlap when one interval contains the other', () => {
    expect(schedulesOverlap([slot('TUESDAY', '18:00:00', '22:00:00')], [slot('TUESDAY', '19:00:00', '20:00:00')])).toBe(true);
  });

  it('does not detect overlap when one slot ends exactly where the other starts', () => {
    expect(schedulesOverlap([slot('TUESDAY', '18:00:00', '20:00:00')], [slot('TUESDAY', '20:00:00', '22:00:00')])).toBe(false);
  });

  it('does not detect overlap when the slot starts exactly where the other ends', () => {
    expect(schedulesOverlap([slot('TUESDAY', '20:00:00', '22:00:00')], [slot('TUESDAY', '18:00:00', '20:00:00')])).toBe(false);
  });

  it('does not detect overlap between slots on different days', () => {
    expect(schedulesOverlap([slot('TUESDAY', '18:00:00', '20:00:00')], [slot('WEDNESDAY', '18:00:00', '20:00:00')])).toBe(false);
  });

  it('detects overlap when any pair of slots from both lists collides', () => {
    const enrolled = [slot('MONDAY', '08:00:00', '10:00:00'), slot('TUESDAY', '18:00:00', '20:00:00')];

    expect(schedulesOverlap(enrolled, [slot('TUESDAY', '19:30:00', '21:00:00')])).toBe(true);
  });

  it('does not detect overlap when no pair of slots collides', () => {
    const enrolled = [slot('MONDAY', '08:00:00', '10:00:00'), slot('TUESDAY', '18:00:00', '20:00:00')];

    expect(schedulesOverlap(enrolled, [slot('TUESDAY', '20:00:00', '22:00:00'), slot('MONDAY', '10:00:00', '12:00:00')])).toBe(false);
  });

  it('never reports overlap when one side has no slots', () => {
    expect(schedulesOverlap([], [slot('TUESDAY', '18:00:00', '20:00:00')])).toBe(false);
    expect(schedulesOverlap([slot('TUESDAY', '18:00:00', '20:00:00')], [])).toBe(false);
  });
});
