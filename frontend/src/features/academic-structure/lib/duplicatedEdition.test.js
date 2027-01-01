import { describe, expect, it } from 'vitest';
import { duplicatedEdition } from './duplicatedEdition';

describe('duplicatedEdition', () => {
  it('copies the setup without dates, enrolments or ended instructors', () => {
    const result = duplicatedEdition({
      cycle: { teachingMode: 'HYBRID', capacity: 20, startDate: '2027-03-01', registrationEnd: '2027-02-01T00:00:00' },
      sections: [{
        id: 5,
        name: 'Turno noche',
        subjectName: 'Soporte vital',
        preceptors: [{ personId: 9 }],
        slots: [{ classroomId: 2, classroomName: 'Aula 2', dayOfWeek: 'MONDAY', startTime: '18:00:00', endTime: '20:00:00' }],
      }],
      assignmentsBySection: { 5: [{ instructorId: 1, role: 'LEAD' }] },
      subjects: [{ id: 30, name: 'Soporte vital' }],
    });

    expect(result).toEqual({
      values: { name: 'Turno noche', teachingMode: 'HYBRID', capacity: 20, preceptorIds: [9] },
      drafts: { 30: { instructorId: 1, slots: [{ classroomId: 2, dayOfWeek: 'MONDAY', startTime: '18:00', endTime: '20:00' }] } },
    });
  });
});
