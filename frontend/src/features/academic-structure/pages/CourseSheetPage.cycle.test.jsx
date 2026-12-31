import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CourseSheetPage } from './CourseSheetPage';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const { toastMock } = vi.hoisted(() => ({ toastMock: { success: vi.fn(), error: vi.fn() } }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['DIRECTOR'] } }) }));

const API = 'http://localhost:8080';

const CURRENT_SLOT = {
  classroomId: 3,
  classroomName: 'Aula 3',
  dayOfWeek: 'MONDAY',
  startTime: '18:30:00',
  endTime: '20:30:00',
};

function aSection(extra = {}) {
  return {
    id: 15,
    name: 'Comisión A',
    subjectName: 'Community Manager',
    status: 'ACTIVE',
    instructors: [],
    pendingApproval: false,
    pendingModification: null,
    lastRejectionReason: null,
    capacity: 30,
    shift: 'EVENING',
    preceptors: [],
    slots: [CURRENT_SLOT],
    ...extra,
  };
}

function mockApprovedCourseOffer(sections = [aSection()]) {
  server.use(
    http.get(`${API}/courses/10`, () => HttpResponse.json({ id: 10, name: 'Community Manager', durationMonths: 4 })),
    http.get(`${API}/academic-offering-cycles`, () =>
      HttpResponse.json([
        { id: 22, status: 'APPROVED', termId: 7, termName: 'Ciclo lectivo 2027', courseId: 10, createdByName: 'Preceptor Demo' },
      ]),
    ),
    http.get(`${API}/academic-offering-cycles/22/sections`, () => HttpResponse.json(sections)),
    http.get(`${API}/classrooms`, () =>
      HttpResponse.json([
        { id: 3, name: 'Aula 3', capacity: 40, status: 'ACTIVE' },
        { id: 4, name: 'Aula 4', capacity: 40, status: 'ACTIVE' },
      ]),
    ),
  );
}

function renderDetail(role) {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/oferta-academica/cursos/:cursoId" element={<CourseSheetPage />} />
    </Routes>,
    { route: `/${role}/oferta-academica/cursos/10?comision=22` },
  );
}

describe('CourseSheetPage cycle', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
  });

  it('shows a rejected course cycle with its reason and the option to fix it', async () => {
    server.use(
      http.get(`${API}/courses/10`, () => HttpResponse.json({ id: 10, name: 'Primeros auxilios', durationMonths: 4 })),
      http.get(`${API}/academic-offering-cycles`, () =>
        HttpResponse.json([
          {
            id: 22,
            status: 'REJECTED',
            termId: 7,
            termName: 'Ciclo lectivo 2027',
            courseId: 10,
            createdByName: 'Preceptor Demo',
            rejectionReason: 'El aula elegida no tiene camillas',
          },
        ]),
      ),
      http.get(`${API}/academic-offering-cycles/22/sections`, () => HttpResponse.json([])),
    );

    renderDetail('preceptor');

    expect(await screen.findByText('El aula elegida no tiene camillas')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Corregir y reenviar' })).toBeInTheDocument();
  });

  it('does not offer the director a resume action that only the preceptor can open', async () => {
    server.use(
      http.get(`${API}/courses/10`, () => HttpResponse.json({ id: 10, name: 'Primeros auxilios', durationMonths: 4 })),
      http.get(`${API}/academic-offering-cycles`, () =>
        HttpResponse.json([
          {
            id: 22,
            status: 'REJECTED',
            termId: 7,
            termName: 'Ciclo lectivo 2027',
            courseId: 10,
            createdByName: 'Preceptor Demo',
            rejectionReason: 'El aula elegida no tiene camillas',
          },
        ]),
      ),
      http.get(`${API}/academic-offering-cycles/22/sections`, () => HttpResponse.json([])),
    );

    renderDetail('director');

    expect(await screen.findByText('El aula elegida no tiene camillas')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Corregir y reenviar' })).not.toBeInTheDocument();
  });

  it('offers the schedule change to the preceptor for a section of an approved cycle', async () => {
    mockApprovedCourseOffer();
    renderDetail('preceptor');

    expect(await screen.findByRole('link', { name: 'Inscriptos' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Modificar horario' })).toBeEnabled();
  });

  it('does not offer the schedule change to the ADMIN', async () => {
    mockApprovedCourseOffer();
    renderDetail('director');

    expect(await screen.findByRole('link', { name: 'Inscriptos' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Modificar horario' })).not.toBeInTheDocument();
  });

  it('disables the schedule change while a course request is pending', async () => {
    mockApprovedCourseOffer([
      aSection({
        pendingApproval: true,
        pendingModification: {
          replacesSchedule: true,
          requestedAt: '2027-03-10T12:00:00Z',
          slots: [{ ...CURRENT_SLOT, classroomId: 4, classroomName: 'Aula 4' }],
        },
      }),
    ]);
    renderDetail('preceptor');

    expect(await screen.findByRole('button', { name: 'Modificar horario' })).toBeDisabled();
    expect(screen.getByText('Cambio de horario pendiente de aprobación')).toBeInTheDocument();
  });

  it('sends the schedule request to the course-sections endpoint and never to subject-sections', async () => {
    mockApprovedCourseOffer();
    const courseBodies = [];
    let subjectSectionCalls = 0;
    server.use(
      http.post(`${API}/course-sections/15/modification-request`, async ({ request }) => {
        courseBodies.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
      http.post(`${API}/subject-sections/:id/modification-request`, () => {
        subjectSectionCalls += 1;
        return HttpResponse.json({ code: 'UNEXPECTED_SUBJECT_SECTION_REQUEST' }, { status: 500 });
      }),
    );
    const user = userEvent.setup();
    renderDetail('preceptor');

    await user.click(await screen.findByRole('button', { name: 'Modificar horario' }));
    const dialog = within(await screen.findByRole('dialog'));
    await user.selectOptions(dialog.getByLabelText('Aula'), '4');
    await user.click(dialog.getByRole('button', { name: 'Continuar' }));
    await user.click(dialog.getByRole('button', { name: 'Enviar pedido de aprobación' }));

    await vi.waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Pedido enviado al ADMIN'));
    expect(courseBodies).toEqual([
      { slots: [{ classroomId: 4, dayOfWeek: 'MONDAY', startTime: '18:30', endTime: '20:30' }] },
    ]);
    expect(subjectSectionCalls).toBe(0);
  });
});
