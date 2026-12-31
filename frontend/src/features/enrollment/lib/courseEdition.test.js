import { describe, expect, it } from 'vitest';
import { courseEditionOptions } from './courseEdition';

const TODAY = '2027-07-20';

describe('courseEditionOptions', () => {
  it('tells editions apart by start, modality and free seats', () => {
    const labels = courseEditionOptions([
      { id: 1, startDate: '2027-07-05', teachingMode: 'IN_PERSON', full: false, availableSeats: 1 },
      { id: 2, startDate: '2027-08-16', teachingMode: 'ONLINE', full: true, availableSeats: 0 },
      { id: 3, startDate: null, teachingMode: null, full: false, availableSeats: null },
    ], TODAY).map((option) => option.label);

    expect(labels).toEqual([
      'Empezó el 05/07/2027 · Presencial · 1 lugar libre',
      'Empieza el 16/08/2027 · Virtual · Sin cupo: lista de espera',
      'Sin fecha de inicio · Con cupo',
    ]);
  });

  it('numbers editions that would otherwise read the same', () => {
    const twin = { startDate: '2027-08-16', teachingMode: 'ONLINE', full: false, availableSeats: 4 };
    const labels = courseEditionOptions([
      { ...twin, id: 1, endDate: '2027-11-30' },
      { ...twin, id: 2 },
    ], TODAY).map((option) => option.label);

    expect(labels).toEqual([
      'Empieza el 16/08/2027 · Virtual · 4 lugares libres · hasta el 30/11/2027 · opción 1',
      'Empieza el 16/08/2027 · Virtual · 4 lugares libres · opción 2',
    ]);
  });
});
