import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { StudentCurrentSubjects } from './StudentCurrentSubjects';

const slot = (dayOfWeek, startTime, endTime) => ({ dayOfWeek, startTime, endTime, classroomName: 'Aula 3' });

const SUBJECT = {
  id: 7,
  subjectName: 'Bases de Datos',
  subjectCode: 'BD-204',
  sectionName: 'Comisión B',
  status: 'ENROLLED',
  instructorTitular: 'Marcos Giménez',
  curricularYear: 2,
  slots: [slot('MONDAY', '19:00:00', '21:00:00')],
};

function renderSubjects(subjects) {
  return renderWithProviders(<StudentCurrentSubjects subjects={subjects} hasProgram isLoading={false} isError={false} />);
}

describe('StudentCurrentSubjects', () => {
  it('shows the real slot of each enrolled section in the schedule column', () => {
    renderSubjects([SUBJECT]);

    expect(screen.getByText('Lunes 19:00–21:00')).toBeInTheDocument();
  });

  it('shows Horario a confirmar when the enrolled section has no slots', () => {
    renderSubjects([{ ...SUBJECT, slots: [] }]);

    expect(screen.getByText('Horario a confirmar')).toBeInTheDocument();
  });
});
