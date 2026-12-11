import { beforeEach, describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { delay, http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { SectionScheduleApprovalsPanel } from '@/features/academic-structure/components/SectionScheduleApprovalsPanel';

const API = 'http://localhost:8080';
const SECTION_TITLE = 'Matemática I · Comisión A';

const pendingRequest = {
  sectionKind: 'PROGRAM',
  sectionId: 7,
  sectionName: 'Comisión A',
  subjectName: 'Matemática I',
  offeringName: 'Primer año 2026',
  cycleId: 3,
  requestedByName: 'Lucía Gómez',
  requestedAt: new Date().toISOString(),
  replacesSchedule: true,
  currentSlots: [{ classroomId: 1, classroomName: 'Aula 2', dayOfWeek: 'MONDAY', startTime: '08:00:00', endTime: '10:00:00' }],
  proposedSlots: [{ classroomId: 2, classroomName: 'Aula 5', dayOfWeek: 'WEDNESDAY', startTime: '14:00:00', endTime: '16:00:00' }],
};

const LONG_REASON = 'El aula propuesta ya está reservada';

function pendingWith(list) {
  server.use(http.get(`${API}/section-modification-requests/pending`, () => HttpResponse.json(list)));
}

describe('SectionScheduleApprovalsPanel', () => {
  beforeEach(() => {
    server.use(
      http.post(`${API}/subject-sections/:id/modification-request/preview`, () => HttpResponse.json({ conflicts: [] })),
    );
  });

  it('shows the current and the proposed schedule of each pending request', async () => {
    pendingWith([pendingRequest]);
    renderWithProviders(<SectionScheduleApprovalsPanel />);

    expect(await screen.findByText(SECTION_TITLE)).toBeInTheDocument();
    expect(screen.getByText(/08:00–10:00/)).toBeInTheDocument();
    expect(screen.getByText(/14:00–16:00/)).toBeInTheDocument();
    expect(screen.getByText('Reemplaza el horario')).toBeInTheDocument();
    expect(screen.getByText('1 pendiente')).toBeInTheDocument();
  });

  it('says there is nothing pending when the list is empty', async () => {
    pendingWith([]);
    renderWithProviders(<SectionScheduleApprovalsPanel />);

    expect(await screen.findByText('Ningún cambio de horario esperando tu decisión')).toBeInTheDocument();
  });

  it('shows an error instead of the empty state when the list fails to load', async () => {
    server.use(http.get(`${API}/section-modification-requests/pending`, () => HttpResponse.json(errorBody('INTERNAL'), { status: 500 })));
    renderWithProviders(<SectionScheduleApprovalsPanel />);

    expect(await screen.findByText('No pudimos cargar los cambios de horario')).toBeInTheDocument();
    expect(screen.queryByText('Ningún cambio de horario esperando tu decisión')).not.toBeInTheDocument();
  });

  it('shows the conflicts of the proposed schedule before approving', async () => {
    pendingWith([pendingRequest]);
    server.use(
      http.post(`${API}/subject-sections/:id/modification-request/preview`, () =>
        HttpResponse.json({
          conflicts: [{ type: 'INSTRUCTOR_BUSY', conflictingSectionLabel: 'Álgebra · Comisión B', slotIndex: 0 }],
        }),
      ),
    );
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Aprobar el horario de ${SECTION_TITLE}` }));

    expect(await screen.findByText('El docente tiene otra clase en ese horario · Álgebra · Comisión B · franja 1')).toBeInTheDocument();
  });

  it('approves only after confirming and removes the request from the list', async () => {
    let list = [pendingRequest];
    const approvedSectionIds = [];
    server.use(
      http.get(`${API}/section-modification-requests/pending`, () => HttpResponse.json(list)),
      http.post(`${API}/subject-sections/:id/modification-request/approve`, ({ params }) => {
        approvedSectionIds.push(Number(params.id));
        list = [];
        return new HttpResponse(null, { status: 204 });
      }),
    );
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Aprobar el horario de ${SECTION_TITLE}` }));
    expect(approvedSectionIds).toHaveLength(0);
    await user.click(await screen.findByRole('button', { name: 'Confirmar aprobación' }));

    await waitFor(() => expect(approvedSectionIds).toEqual([7]));
    expect(await screen.findByText('Ningún cambio de horario esperando tu decisión')).toBeInTheDocument();
  });

  it('does not reject without a reason of at least the minimum length', async () => {
    pendingWith([pendingRequest]);
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Rechazar el horario de ${SECTION_TITLE}` }));
    const confirm = await screen.findByRole('button', { name: 'Rechazar horario' });

    expect(confirm).toBeDisabled();
    await user.type(screen.getByPlaceholderText('Motivo del rechazo'), 'corto');
    expect(confirm).toBeDisabled();
  });

  it('sends the rejection reason to the reject endpoint', async () => {
    let list = [pendingRequest];
    const rejections = [];
    server.use(
      http.get(`${API}/section-modification-requests/pending`, () => HttpResponse.json(list)),
      http.post(`${API}/subject-sections/:id/modification-request/reject`, async ({ params, request }) => {
        rejections.push({ id: Number(params.id), body: await request.json() });
        list = [];
        return new HttpResponse(null, { status: 204 });
      }),
    );
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Rechazar el horario de ${SECTION_TITLE}` }));
    await user.type(screen.getByPlaceholderText('Motivo del rechazo'), LONG_REASON);
    await user.click(screen.getByRole('button', { name: 'Rechazar horario' }));

    await waitFor(() => expect(rejections).toEqual([{ id: 7, body: { reason: LONG_REASON } }]));
  });

  it('shows the domain message when the cycle was already closed', async () => {
    pendingWith([pendingRequest]);
    server.use(
      http.post(`${API}/subject-sections/:id/modification-request/approve`, () =>
        HttpResponse.json(errorBody('SECTION_MODIFICATION_CYCLE_CLOSED'), { status: 409 }),
      ),
    );
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Aprobar el horario de ${SECTION_TITLE}` }));
    await user.click(await screen.findByRole('button', { name: 'Confirmar aprobación' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('El ciclo ya cerró y no se puede modificar el horario de sus comisiones.');
  });

  it('omits the requester when the request has none', async () => {
    pendingWith([{ ...pendingRequest, requestedByName: '' }]);
    renderWithProviders(<SectionScheduleApprovalsPanel />);

    expect(await screen.findByText(/Primer año 2026/)).toBeInTheDocument();
    expect(screen.queryByText(/pedido por/)).not.toBeInTheDocument();
  });

  it('keeps the reason and shows the domain error inside the dialog when the rejection fails', async () => {
    pendingWith([pendingRequest]);
    server.use(
      http.post(`${API}/subject-sections/:id/modification-request/reject`, () =>
        HttpResponse.json(errorBody('SECTION_MODIFICATION_NOT_PENDING'), { status: 409 }),
      ),
    );
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Rechazar el horario de ${SECTION_TITLE}` }));
    await user.type(screen.getByPlaceholderText('Motivo del rechazo'), LONG_REASON);
    await user.click(screen.getByRole('button', { name: 'Rechazar horario' }));

    expect(await screen.findByText('La modificación de la comisión no está pendiente.')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('Motivo del rechazo')).toHaveValue(LONG_REASON);
    expect(screen.getByRole('button', { name: 'Rechazar horario' })).toBeInTheDocument();
  });

  it('keeps the approval dialog disabled while the conflicts are still loading', async () => {
    pendingWith([pendingRequest]);
    server.use(
      http.post(`${API}/subject-sections/:id/modification-request/preview`, async () => {
        await delay('infinite');
        return HttpResponse.json({ conflicts: [] });
      }),
    );
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Aprobar el horario de ${SECTION_TITLE}` }));

    expect(await screen.findByRole('button', { name: 'Confirmar aprobación' })).toBeDisabled();
  });

  it('blocks the approval when the conflicts fail to load and allows retrying them', async () => {
    pendingWith([pendingRequest]);
    let previewCalls = 0;
    server.use(
      http.post(`${API}/subject-sections/:id/modification-request/preview`, () => {
        previewCalls += 1;
        if (previewCalls === 1) {
          return HttpResponse.json(errorBody('INTERNAL'), { status: 500 });
        }
        return HttpResponse.json({ conflicts: [] });
      }),
    );
    renderWithProviders(<SectionScheduleApprovalsPanel />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: `Aprobar el horario de ${SECTION_TITLE}` }));

    expect(await screen.findByText('No pudimos revisar los conflictos del nuevo horario.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar aprobación' })).toBeDisabled();

    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Sin conflictos con el nuevo horario.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar aprobación' })).toBeEnabled();
  });

  describe('course and subject requests that share a section id', () => {
    const COURSE_TITLE = 'Primeros auxilios · Comisión A';
    const courseRequest = {
      ...pendingRequest,
      sectionKind: 'COURSE',
      subjectName: 'Primeros auxilios',
      offeringName: 'Curso de primeros auxilios 2027',
    };
    const subjectRequest = { ...pendingRequest, sectionKind: 'PROGRAM' };

    it('lists both requests separately and marks the course one', async () => {
      pendingWith([subjectRequest, courseRequest]);
      renderWithProviders(<SectionScheduleApprovalsPanel />);

      expect(await screen.findByText(SECTION_TITLE)).toBeInTheDocument();
      expect(screen.getByText(COURSE_TITLE)).toBeInTheDocument();
      expect(screen.getByText('Curso')).toBeInTheDocument();
      expect(screen.getByText('2 pendientes')).toBeInTheDocument();
    });

    it('approves a course request through the course-sections endpoint only', async () => {
      const approvals = [];
      let subjectApprovals = 0;
      pendingWith([courseRequest]);
      server.use(
        http.post(`${API}/course-sections/:id/modification-request/approve`, ({ params }) => {
          approvals.push(Number(params.id));
          return new HttpResponse(null, { status: 204 });
        }),
        http.post(`${API}/subject-sections/:id/modification-request/approve`, () => {
          subjectApprovals += 1;
          return new HttpResponse(null, { status: 204 });
        }),
      );
      renderWithProviders(<SectionScheduleApprovalsPanel />);
      const user = userEvent.setup();

      await user.click(await screen.findByRole('button', { name: `Aprobar el horario de ${COURSE_TITLE}` }));
      await user.click(await screen.findByRole('button', { name: 'Confirmar aprobación' }));

      await waitFor(() => expect(approvals).toEqual([7]));
      expect(subjectApprovals).toBe(0);
    });

    it('previews the conflicts of a course request through the course-sections endpoint', async () => {
      const previewedKinds = [];
      pendingWith([courseRequest]);
      server.use(
        http.post(`${API}/course-sections/:id/modification-request/preview`, () => {
          previewedKinds.push('COURSE');
          return HttpResponse.json({
            conflicts: [{ type: 'CLASSROOM_OCCUPIED', conflictingSectionLabel: 'Taller de RCP · Comisión B', slotIndex: 0 }],
          });
        }),
        http.post(`${API}/subject-sections/:id/modification-request/preview`, () => {
          previewedKinds.push('PROGRAM');
          return HttpResponse.json({ conflicts: [] });
        }),
      );
      renderWithProviders(<SectionScheduleApprovalsPanel />);
      const user = userEvent.setup();

      await user.click(await screen.findByRole('button', { name: `Aprobar el horario de ${COURSE_TITLE}` }));

      expect(await screen.findByText('El aula ya está ocupada · Taller de RCP · Comisión B · franja 1')).toBeInTheDocument();
      expect(previewedKinds).toEqual(['COURSE']);
    });

    it('rejects a course request through the course-sections endpoint with its reason', async () => {
      const rejections = [];
      let subjectRejections = 0;
      pendingWith([courseRequest]);
      server.use(
        http.post(`${API}/course-sections/:id/modification-request/reject`, async ({ params, request }) => {
          rejections.push({ id: Number(params.id), body: await request.json() });
          return new HttpResponse(null, { status: 204 });
        }),
        http.post(`${API}/subject-sections/:id/modification-request/reject`, () => {
          subjectRejections += 1;
          return new HttpResponse(null, { status: 204 });
        }),
      );
      renderWithProviders(<SectionScheduleApprovalsPanel />);
      const user = userEvent.setup();

      await user.click(await screen.findByRole('button', { name: `Rechazar el horario de ${COURSE_TITLE}` }));
      await user.type(screen.getByPlaceholderText('Motivo del rechazo'), LONG_REASON);
      await user.click(screen.getByRole('button', { name: 'Rechazar horario' }));

      await waitFor(() => expect(rejections).toEqual([{ id: 7, body: { reason: LONG_REASON } }]));
      expect(subjectRejections).toBe(0);
    });

    it('rejects a subject request through the subject-sections endpoint when a course request shares its id', async () => {
      const rejections = [];
      let courseRejections = 0;
      pendingWith([subjectRequest, courseRequest]);
      server.use(
        http.post(`${API}/subject-sections/:id/modification-request/reject`, async ({ params, request }) => {
          rejections.push({ id: Number(params.id), body: await request.json() });
          return new HttpResponse(null, { status: 204 });
        }),
        http.post(`${API}/course-sections/:id/modification-request/reject`, () => {
          courseRejections += 1;
          return new HttpResponse(null, { status: 204 });
        }),
      );
      renderWithProviders(<SectionScheduleApprovalsPanel />);
      const user = userEvent.setup();

      await user.click(await screen.findByRole('button', { name: `Rechazar el horario de ${SECTION_TITLE}` }));
      await user.type(screen.getByPlaceholderText('Motivo del rechazo'), LONG_REASON);
      await user.click(screen.getByRole('button', { name: 'Rechazar horario' }));

      await waitFor(() => expect(rejections).toEqual([{ id: 7, body: { reason: LONG_REASON } }]));
      expect(courseRejections).toBe(0);
    });
  });
});
