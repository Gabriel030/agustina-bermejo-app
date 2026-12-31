import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorTomarAsistencia } from './PreceptorTomarAsistencia';
import { PROGRAM_CYCLE, SECTIONS } from '@/features/announcements/pages/staffReadReceiptsFixtures';

const API = 'http://localhost:8080';

function standing() {
  return {
    absencePercent: 10,
    allowedAbsences: 5,
    classesHeld: 10,
    classesWithoutSchedule: 0,
    countableAbsences: 1,
    exceedsAbsenceLimit: false,
    maxAbsencePercent: 25,
    pendingJustificationAbsences: 0,
    remainingAbsences: 4,
    reinstated: false,
  };
}

function student(enrollmentId, studentName) {
  return { enrollmentId, studentId: enrollmentId, studentName, dni: `3000000${enrollmentId}`, absenceCount: 1, atRisk: false, attendancePercent: 0.9, absenceStanding: standing() };
}

function mockBackend({ access = 'ALLOWED', onSave = () => {} } = {}) {
  server.use(
    http.get(`${API}/academic-offering-cycles/15`, () => HttpResponse.json(PROGRAM_CYCLE)),
    http.get(`${API}/academic-offering-cycles/15/sections`, () => HttpResponse.json(SECTIONS)),
    http.get(`${API}/program-sections/31/covering-attendance`, () =>
      HttpResponse.json({
        access,
        teachers: [{ instructorId: 7, fullName: 'Marcela Ríos', status: access === 'ALLOWED' ? 'ABSENT' : null }],
        roster: [student(1, 'Acosta, Lucía'), student(2, 'Benítez, Tomás')],
        entries: [],
      }),
    ),
    http.post(`${API}/program-sections/31/covering-attendance`, async ({ request }) => {
      onSave(await request.json());
      return HttpResponse.json([], { status: 201 });
    }),
  );
}

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/preceptor/oferta-academica/ciclos/:cycleId/comisiones/:sectionId/asistencia" element={<PreceptorTomarAsistencia />} />
    </Routes>,
    { route: '/preceptor/oferta-academica/ciclos/15/comisiones/31/asistencia' },
  );
}

describe('PreceptorTomarAsistencia', () => {
  it('marks the selected students and saves them', async () => {
    let body;
    mockBackend({ onSave: (value) => { body = value; } });
    renderPage();
    const user = userEvent.setup();

    await user.click(await screen.findByRole('checkbox', { name: 'Seleccionar a Acosta, Lucía' }));
    await user.click(screen.getByRole('button', { name: 'Marcar presentes' }));
    await user.click(screen.getByRole('button', { name: 'Guardar asistencia' }));

    await waitFor(() => expect(body?.entries).toEqual([{ enrollmentId: 1, status: 'PRESENT' }]));
  });

  it('keeps the list read only until the teacher is marked absent', async () => {
    mockBackend({ access: 'TEACHER_NOT_ABSENT' });
    renderPage();

    expect(await screen.findByRole('checkbox', { name: 'Seleccionar a Acosta, Lucía' })).toBeDisabled();
    expect(screen.getByText(/primero registrá al docente como ausente/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar docente' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar asistencia' })).not.toBeInTheDocument();
  });
});
