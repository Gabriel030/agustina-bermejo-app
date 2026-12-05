import { describe, expect, it } from 'vitest';
import { buildSessionSchema, toFormValues, toSessionPayload } from '@/features/informative-sessions/lib/sessionForm';

const NOW = new Date('2026-12-04T15:00:00Z').getTime();
const valid = { title: 'Charla', date: '2026-12-12', time: '10:00', modality: 'ONLINE', place: 'https://meet.example/a', programId: '', capacity: '' };

function messagesFor(values, options = {}) {
  const result = buildSessionSchema({ now: () => NOW, ...options }).safeParse({ ...valid, ...values });
  return result.success ? {} : Object.fromEntries(result.error.issues.map((issue) => [issue.path[0], issue.message]));
}

describe('sessionForm', () => {
  it('acceptsAValidSessionWithoutCapacityOrProgram', () => {
    expect(messagesFor({})).toEqual({});
  });

  it.each([
    [{ title: '   ' }, 'title', 'Escribí un título.'],
    [{ date: '' }, 'date', 'Elegí una fecha.'],
    [{ date: '2026-12-03' }, 'date', 'Elegí una fecha futura.'],
    [{ time: '7:5' }, 'time', 'Usá el formato HH:MM.'],
    [{ time: '24:00' }, 'time', 'Usá el formato HH:MM.'],
    [{ place: 'meet.example' }, 'place', 'Usá un enlace que empiece con https://.'],
    [{ capacity: '0' }, 'capacity', 'Ingresá un número entero desde 1.'],
    [{ capacity: '2.5' }, 'capacity', 'Ingresá un número entero desde 1.'],
  ])('rejects %j', (values, field, message) => {
    expect(messagesFor(values)[field]).toBe(message);
  });

  it('rejectsACapacityBelowTheExistingReservations', () => {
    expect(messagesFor({ capacity: '9' }, { registrations: 10 }).capacity).toBe('No puede ser menor a las 10 reservas.');
    expect(messagesFor({ capacity: '10' }, { registrations: 10 })).toEqual({});
  });

  it('doesNotRequireAUrlShapeForInPersonPlaces', () => {
    expect(messagesFor({ modality: 'IN_PERSON', place: 'Sede Centro, aula 3' })).toEqual({});
  });

  it('buildsTheOnlinePayloadWithMeetingUrlAndNoLocation', () => {
    expect(toSessionPayload({ ...valid, programId: '7', capacity: '30' })).toEqual({
      title: 'Charla',
      scheduledAt: '2026-12-12T10:00:00',
      modality: 'ONLINE',
      meetingUrl: 'https://meet.example/a',
      location: null,
      capacity: 30,
      relatedProgramId: 7,
    });
  });

  it('buildsTheInPersonPayloadWithLocationAndNoMeetingUrl', () => {
    expect(toSessionPayload({ ...valid, modality: 'IN_PERSON', place: 'Sede Centro' })).toMatchObject({
      meetingUrl: null,
      location: 'Sede Centro',
      capacity: null,
      relatedProgramId: null,
    });
  });

  it('loadsAnExistingSessionIntoFormFields', () => {
    expect(
      toFormValues({
        title: 'Charla',
        scheduledAt: '2026-12-18T22:00:00Z',
        modality: 'IN_PERSON',
        meetingUrl: null,
        location: 'Sede Norte',
        capacity: 40,
        relatedProgramId: 7,
      }),
    ).toEqual({ title: 'Charla', date: '2026-12-18', time: '19:00', modality: 'IN_PERSON', place: 'Sede Norte', programId: '7', capacity: '40' });
  });
});
