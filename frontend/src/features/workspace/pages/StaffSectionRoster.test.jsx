import { describe, expect, it, vi } from 'vitest';
import { writeTabRole } from '@/lib/activeRole';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route, useLocation } from 'react-router-dom';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { StaffSectionRoster } from './StaffSectionRoster';
import { rosterEntryFixture } from '@/test/fixtures/rosterEntries';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

const PROGRAM_CYCLE = {
  id: 15,
  status: 'APPROVED',
  termId: 7,
  termName: '2.º cuatr. 2026',
  programId: 6,
  programName: 'Tecnicatura en Gestión Cultural',
  courseId: null,
  courseName: null,
  createdByName: 'Paula Roldán',
  createdAt: '2026-08-01T10:00:00',
  decidedAt: null,
  decidedByName: null,
  rejectionReason: null,
};

const SECTIONS = [
  {
    id: 31,
    name: 'Com. B',
    subjectName: 'Historia del Arte',
    capacity: 40,
    status: 'ACTIVE',
    pendingApproval: false,
    lastRejectionReason: null,
    instructors: [{ name: 'Peña', role: 'LEAD' }],
    slots: [{ dayOfWeek: 'TUESDAY', startTime: '18:30:00', endTime: '20:30:00', classroomId: 4, classroomName: 'Aula 2' }],
  },
];

const ENTRIES = [
  rosterEntryFixture({ enrollmentId: 101, studentId: 11, dni: '40.123.456', attendancePercent: 70.8 }, { countableAbsences: 7, exceedsAbsenceLimit: true, remainingAbsences: 0 }),
  rosterEntryFixture({ enrollmentId: 102, studentId: 12, studentName: 'Benítez, Lucía', dni: '41.222.333', attendancePercent: 95.8 }, { countableAbsences: 1, remainingAbsences: 2 }),
  rosterEntryFixture({ enrollmentId: 103, studentId: 13, studentName: 'Cabrera, Julieta', dni: '42.555.666' }),
];

let requestedUrl;

function mockBackend({ entries = ENTRIES, reportStatus = 200 } = {}) {
  requestedUrl = undefined;
  server.use(
    http.get(`${API}/academic-offering-cycles/15`, () => HttpResponse.json(PROGRAM_CYCLE)),
    http.get(`${API}/academic-offering-cycles/15/sections`, () => HttpResponse.json(SECTIONS)),
    http.get(`${API}/program-sections/31/attendance/absence-report`, ({ request }) => {
      requestedUrl = new URL(request.url);
      return reportStatus === 200 ? HttpResponse.json(entries) : HttpResponse.json(errorBody('error'), { status: reportStatus });
    }),
  );
}

function CurrentLocation() {
  const location = useLocation();
  return <div data-testid="location">{`${location.pathname}${location.search}`}</div>;
}

function renderRoster(role = 'preceptor') {
  writeTabRole(role.toUpperCase());
  return renderWithProviders(
    <>
      <Routes>
        <Route path={`/oferta-academica/ciclos/:cycleId/comisiones/:sectionId/inscriptos`} element={<StaffSectionRoster />} />
        <Route path="*" element={null} />
      </Routes>
      <CurrentLocation />
    </>,
    { route: `/oferta-academica/ciclos/15/comisiones/31/inscriptos` },
  );
}

describe('StaffSectionRoster', () => {
  it('lists every enrolled student without asking the backend to filter by absences', async () => {
    mockBackend();
    renderRoster();

    expect(await screen.findByText('Acosta, Joaquín')).toBeInTheDocument();
    expect(screen.getByText('Benítez, Lucía')).toBeInTheDocument();
    expect(screen.getByText('Cabrera, Julieta')).toBeInTheDocument();
    expect(requestedUrl.searchParams.has('minAbsences')).toBe(false);
    expect(screen.getByText('Historia del Arte · Com. B · Mar 18:30 · Prof. Peña')).toBeInTheDocument();
  });

  it('summarises enrolled, at risk and average attendance', async () => {
    mockBackend();
    renderRoster();

    await screen.findByText('Acosta, Joaquín');
    expect(screen.getByText('Inscriptos').nextElementSibling).toHaveTextContent('3');
    expect(screen.getByText('Libres por inasistencias', { selector: 'div' }).nextElementSibling).toHaveTextContent('1');
    expect(screen.getByText('Asist. media').nextElementSibling).toHaveTextContent('88,9%');
  });

  it('marks only students at risk with the risk pill', async () => {
    mockBackend();
    renderRoster();

    const row = (await screen.findByText('Acosta, Joaquín')).closest('tr');
    expect(within(row).getByText('Libre por inasistencias')).toBeInTheDocument();
    expect(within(screen.getByText('Benítez, Lucía').closest('tr')).queryByText('Libre por inasistencias')).not.toBeInTheDocument();
  });

  it('filters by risk from the student column header', async () => {
    mockBackend();
    const user = userEvent.setup();
    renderRoster();

    await screen.findByText('Acosta, Joaquín');
    await user.click(screen.getByRole('button', { name: 'Filtrar por riesgo' }));
    await user.click(await screen.findByRole('checkbox', { name: /No libre/ }));

    expect(screen.getByText('Acosta, Joaquín')).toBeInTheDocument();
    expect(screen.queryByText('Benítez, Lucía')).not.toBeInTheDocument();
  });

  it('searches by name or document number', async () => {
    mockBackend();
    const user = userEvent.setup();
    renderRoster();

    await screen.findByText('Acosta, Joaquín');
    await user.type(screen.getByPlaceholderText('Buscar por nombre o DNI'), '42.555');

    expect(screen.getByText('Cabrera, Julieta')).toBeInTheDocument();
    expect(screen.queryByText('Acosta, Joaquín')).not.toBeInTheDocument();
  });

  it('opens the student record under the role of the current user', async () => {
    mockBackend();
    const user = userEvent.setup();
    renderRoster('administrativo');

    await user.click(await screen.findByText('Benítez, Lucía'));

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/alumnos/12'));
  });

  it('shows the empty state when the section has no enrolled students', async () => {
    mockBackend({ entries: [] });
    renderRoster();

    expect(await screen.findByText('Esta comisión todavía no tiene inscriptos')).toBeInTheDocument();
  });

  it('offers a retry when the report cannot be loaded', async () => {
    mockBackend({ reportStatus: 500 });
    renderRoster();

    expect(await screen.findByText('No se pudieron cargar los inscriptos')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('links the breadcrumb back to the offering under the role of the current user', async () => {
    mockBackend();
    renderRoster('administrativo');

    const link = await screen.findByRole('link', { name: 'Tecnicatura en Gestión Cultural' });
    expect(link).toHaveAttribute('href', '/oferta-academica/carreras/6');
    expect(screen.getByRole('link', { name: 'Oferta académica' })).toHaveAttribute('href', '/oferta-academica');
  });

  it('opens the announcements and read receipts of the section from the header button', async () => {
    mockBackend();
    renderRoster('director');

    await userEvent.click(await screen.findByRole('button', { name: 'Avisos y lectura' }));

    expect(screen.getByTestId('location')).toHaveTextContent('/oferta-academica/ciclos/15/comisiones/31/avisos');
  });

  describe('class book access', () => {
    function mockPermissions(codes) {
      server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
    }

    it.each(['preceptor', 'director'])('opens the class book of the section for the %s', async (role) => {
    writeTabRole(role.toUpperCase());
      mockBackend();
      mockPermissions(['attendance.read_section']);
      renderRoster(role);

      const button = await screen.findByRole('button', { name: 'Libro de temas' });
      await waitFor(() => expect(button).toBeEnabled());
      await userEvent.click(button);

      expect(screen.getByTestId('location')).toHaveTextContent(`/libro-de-temas/31`);
      expect(screen.getByTestId('location')).not.toHaveTextContent('type=COURSE');
    });

    it('keeps the course type when the section belongs to a course', async () => {
      server.use(
        http.get(`${API}/academic-offering-cycles/15`, () => HttpResponse.json({ ...PROGRAM_CYCLE, programId: null, programName: null, courseId: 9, courseName: 'Curso de Fotografía' })),
        http.get(`${API}/academic-offering-cycles/15/sections`, () => HttpResponse.json(SECTIONS)),
        http.get(`${API}/course-sections/31/attendance/absence-report`, () => HttpResponse.json(ENTRIES)),
      );
      mockPermissions(['attendance.read_section']);
      renderRoster('preceptor');

      const button = await screen.findByRole('button', { name: 'Libro de temas' });
      await waitFor(() => expect(button).toBeEnabled());
      await userEvent.click(button);

      expect(screen.getByTestId('location')).toHaveTextContent('/libro-de-temas/31?type=COURSE');
    });

    it('hides the class book without permission to read the section', async () => {
      mockBackend();
      mockPermissions(['attendance.reinstate']);
      renderRoster('preceptor');

      await screen.findByText('Acosta, Joaquín');
      expect(screen.queryByRole('button', { name: 'Libro de temas' })).not.toBeInTheDocument();
    });
  });

  describe('reinstatement', () => {
    function mockPermissions(codes) {
      server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
    }

    it('offers the reinstatement only for free students when the user can reinstate', async () => {
      mockBackend();
      mockPermissions(['attendance.reinstate']);
      renderRoster('subdirector');

      await screen.findByText('Acosta, Joaquín');
      expect(await screen.findAllByRole('button', { name: 'Reincorporar a Acosta, Joaquín' })).not.toHaveLength(0);
      expect(screen.queryByRole('button', { name: /Reincorporar a Benítez/ })).not.toBeInTheDocument();
    });

    it('sends the reason and refreshes the roster when the student is reinstated', async () => {
      mockBackend();
      mockPermissions(['attendance.reinstate']);
      const bodies = [];
      server.use(
        http.post(`${API}/program-section-enrollments/101/reinstatement`, async ({ request }) => {
          bodies.push(await request.json());
          return HttpResponse.json({ id: 1, programEnrollmentId: 101, reason: 'Certificado', reinstatedById: 5, createdAt: '2026-12-20T10:00:00' }, { status: 201 });
        }),
      );
      const user = userEvent.setup();
      renderRoster('subdirector');

      await user.click((await screen.findAllByRole('button', { name: 'Reincorporar a Acosta, Joaquín' }))[0]);
      const dialog = await screen.findByRole('dialog');
      await user.click(within(dialog).getByRole('button', { name: 'Reincorporar' }));
      expect(await within(dialog).findByText('Indicá el motivo de la reincorporación.')).toBeInTheDocument();
      expect(bodies).toEqual([]);

      await user.type(within(dialog).getByLabelText('Motivo de la reincorporación'), 'Certificado médico');
      await user.click(within(dialog).getByRole('button', { name: 'Reincorporar' }));

      await waitFor(() => expect(bodies).toEqual([{ reason: 'Certificado médico' }]));
    });

    it('shows the server message when the cap was reached', async () => {
      mockBackend();
      mockPermissions(['attendance.reinstate']);
      server.use(
        http.post(`${API}/program-section-enrollments/101/reinstatement`, () =>
          HttpResponse.json(errorBody('REINSTATEMENT_LIMIT_REACHED'), { status: 409 }),
        ),
      );
      const user = userEvent.setup();
      renderRoster('subdirector');

      await user.click((await screen.findAllByRole('button', { name: 'Reincorporar a Acosta, Joaquín' }))[0]);
      const dialog = await screen.findByRole('dialog');
      await user.type(within(dialog).getByLabelText('Motivo de la reincorporación'), 'Certificado');
      await user.click(within(dialog).getByRole('button', { name: 'Reincorporar' }));

      expect(await within(dialog).findByRole('alert')).toHaveTextContent('tope de reincorporaciones');
      expect(within(dialog).getByText('Alcanzó el tope de reincorporaciones')).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Reincorporar' })).toBeDisabled();
    });

    it('shows reinstated students with their own pill and no button', async () => {
      mockBackend({
        entries: [rosterEntryFixture({ enrollmentId: 101, studentId: 11 }, { countableAbsences: 7, exceedsAbsenceLimit: true, reinstated: true })],
      });
      mockPermissions(['attendance.reinstate']);
      renderRoster('subdirector');

      expect(await screen.findByText('Reincorporado')).toBeInTheDocument();
      expect(screen.queryByText('Libre por inasistencias', { selector: 'span' })).not.toBeInTheDocument();
      expect(screen.queryByRole('button', { name: /Reincorporar a/ })).not.toBeInTheDocument();
    });

    it('tells the preceptor it is read only because the decision belongs to management', async () => {
      mockBackend();
      mockPermissions([]);
      renderRoster('preceptor');

      expect(await screen.findByText(/la deciden la Dirección y la Subdirección/)).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: /Reincorporar a/ })).not.toBeInTheDocument();
    });
  });
});
