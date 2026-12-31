import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import { HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { installFixedClock } from '@/test/fixedClock';
import { renderWithProviders } from '@/test/renderWithProviders';
import { calendarHandler, calendarResponse, classEvent, dueDateEvent, examBoardEvent, holidayEvent } from '@/test/fixtures/studentCalendar';
import { AlumnoCalendario } from '@/features/workspace/pages/AlumnoCalendario';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const originalMatchMedia = window.matchMedia;

installFixedClock({ now: '2026-11-21T12:00:00-03:00' });

beforeEach(() => {
  server.use(calendarHandler());
});

afterEach(() => {
  window.matchMedia = originalMatchMedia;
});

function setViewport(desktop) {
  window.matchMedia = () => ({ matches: desktop, addEventListener() {}, removeEventListener() {} });
}

function respondWith(events, extra = {}) {
  server.use(calendarHandler(() => HttpResponse.json(calendarResponse({ events, ...extra }))));
}

async function renderCalendarAt(route, events, extra) {
  respondWith(events, extra);
  setViewport(true);
  renderWithProviders(<AlumnoCalendario />, { route });
  await screen.findByRole('button', { name: 'sábado 21 de noviembre, hoy, sin eventos' });
}

const teacherExamBoard = examBoardEvent({
  id: 'exam-board-MAT-2026-11-26',
  status: 'SCHEDULED',
  link: null,
  title: 'Mesa de Matemática',
  subjectName: 'Matemática',
});

describe('AlumnoCalendario for the Docente', () => {
  it('shows classes, exam boards and due dates, each with its own label', async () => {
    await renderCalendarAt('/docente/calendario', [classEvent(), teacherExamBoard, dueDateEvent()]);

    expect(screen.getByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Mesa de examen: Mesa de Matemática, 09:00, Programada' })).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Plazo: Plazo para configurar las evaluaciones de Matemática, Todo el día, Vence' }),
    ).toBeInTheDocument();
  });

  it('offers the due-date filter and not the student evaluation filter', async () => {
    await renderCalendarAt('/docente/calendario', [classEvent(), teacherExamBoard, dueDateEvent()]);

    expect(screen.getByRole('button', { name: 'Plazos 1' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Mesas 1' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /^Evaluaciones/ })).not.toBeInTheDocument();
  });

  it('shows the no-teaching status when the Docente has no active sections', async () => {
    await renderCalendarAt('/docente/calendario', [holidayEvent()], { hasActiveEnrollments: false });

    const banner = (await screen.findByText('No tenés comisiones activas')).closest('[role="status"]');
    expect(within(banner).getByText('Cuando te asignen una comisión, vas a ver acá sus clases.')).toBeInTheDocument();
    expect(screen.queryByText('Todavía no estás inscripto a ninguna materia')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Feriado: Día de la Soberanía Nacional, Todo el día' })).toBeInTheDocument();
  });

  it('does not show the no-teaching status when the Docente has active sections', async () => {
    await renderCalendarAt('/docente/calendario', [classEvent()], { hasActiveEnrollments: true });

    expect(screen.queryByText('No tenés comisiones activas')).not.toBeInTheDocument();
  });
});

describe('AlumnoCalendario for the Alumno', () => {
  it('keeps the evaluation filter and does not offer the due-date filter', async () => {
    await renderCalendarAt('/alumno/calendario', [classEvent()]);

    expect(screen.getByRole('button', { name: 'Evaluaciones 0' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /^Plazos/ })).not.toBeInTheDocument();
  });
});
