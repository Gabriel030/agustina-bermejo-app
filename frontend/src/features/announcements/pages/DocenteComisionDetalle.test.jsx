import { describe, expect, it } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DocenteComisionDetalle } from './DocenteComisionDetalle';
import { rosterEntryFixture } from '@/test/fixtures/rosterEntries';

const API = 'http://localhost:8080';
const SECTION_ID = 7;

const UN_ANIO_ADELANTE = new Date(Date.now() + 365 * 24 * 60 * 60 * 1000).toISOString();
const UN_ANIO_ATRAS = new Date(Date.now() - 365 * 24 * 60 * 60 * 1000).toISOString();

function unaConfig(extra = {}) {
  return {
    id: 1,
    subjectSectionId: SECTION_ID,
    subjectName: 'Análisis Matemático I',
    sectionName: 'C1',
    status: 'APPROVED',
    tpCount: 0,
    examCountExpected: 2,
    termStartDate: UN_ANIO_ATRAS,
    termEndDate: UN_ANIO_ADELANTE,
    instructors: [],
    canEdit: true,
    ...extra,
  };
}

function unAviso(extra = {}) {
  return {
    id: 10,
    sectionType: 'PROGRAM',
    sectionId: SECTION_ID,
    title: 'Cambio de aula del jueves',
    body: 'La clase del jueves se dicta en el Aula 204.',
    category: 'SCHEDULING',
    urgent: false,
    expiresAt: null,
    audienceLabel: 'Toda la comisión',
    audience: { key: 'ALL', instances: [], quantifier: null, threshold: null },
    recipientCount: 25,
    readCount: 0,
    readTracked: true,
    status: 'SENT',
    scheduledFor: null,
    sentAt: '2026-09-23T10:00:00',
    createdBy: 'Ana Docente',
    createdAt: '2026-09-23T10:00:00',
    updatedAt: null,
    ...extra,
  };
}

function montar(route = `/docente/mis-comisiones/${SECTION_ID}`) {
  return renderWithProviders(
    <Routes>
      <Route path="/docente/mis-comisiones/:sectionId" element={<DocenteComisionDetalle />} />
    </Routes>,
    { route },
  );
}

function mockearConfig(config = unaConfig()) {
  server.use(
    http.get(`${API}/me/section-evaluation-configs/${SECTION_ID}`, () => HttpResponse.json(config)),
    http.get(`${API}/holidays`, () => HttpResponse.json([])),
  );
}

function mockearAvisos(avisos) {
  server.use(http.get(`${API}/subject-sections/${SECTION_ID}/announcements`, () => HttpResponse.json(avisos)));
}

describe('DocenteComisionDetalle', () => {
  it('sin query param abre la pestaña Evaluación', async () => {
    mockearConfig();
    mockearAvisos([]);
    montar();

    expect(await screen.findByRole('heading', { name: 'Análisis Matemático I · C1' })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Evaluación' })).toHaveAttribute('data-state', 'active');
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('con ?tab=avisos muestra la tabla de avisos', async () => {
    mockearConfig();
    mockearAvisos([unAviso()]);
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    expect(await screen.findByText('Cambio de aula del jueves')).toBeInTheDocument();
    expect(screen.getByRole('table')).toBeInTheDocument();
  });

  it('un curso suelto ofrece Avisos, Alumnos y Notas pero no Evaluación', async () => {
    server.use(
      http.get(`${API}/me/teaching-sections`, () =>
        HttpResponse.json([{ id: SECTION_ID, type: 'COURSE', subjectName: 'Illustrator', sectionName: 'Turno noche', termStartDate: '2024-03-04T00:00:00', termEndDate: '2024-12-13T00:00:00' }]),
      ),
      http.get(`${API}/course-sections/${SECTION_ID}/announcements`, () => HttpResponse.json([unAviso()])),
    );
    montar(`/docente/mis-comisiones/${SECTION_ID}?type=COURSE`);

    expect(await screen.findByRole('heading', { name: 'Illustrator · Turno noche' })).toBeInTheDocument();
    expect(screen.getAllByRole('tab').map((tab) => tab.textContent)).toEqual(['Avisos', 'Alumnos', 'Notas']);
  });

  it('con ?tab=alumnos muestra los alumnos con su riesgo de faltas', async () => {
    mockearConfig();
    server.use(
      http.get(`${API}/program-sections/${SECTION_ID}/roster`, () =>
        HttpResponse.json([
          rosterEntryFixture({ attendancePercent: 75 }, { countableAbsences: 3, remainingAbsences: 0 }),
        ]),
      ),
    );
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=alumnos`);

    expect(await screen.findByText('Acosta, Joaquín')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Alumnos' })).toHaveAttribute('data-state', 'active');
    expect(screen.getByText('3 de 3 inasistencias permitidas')).toBeInTheDocument();
    expect(screen.getByText('Al límite')).toBeInTheDocument();
  });

  it('con ?tab=notas muestra la grilla de notas de la comisión de carrera', async () => {
    mockearConfig();
    server.use(
      http.get(`${API}/program-sections/${SECTION_ID}/grade-grid`, () =>
        HttpResponse.json({
          sectionId: SECTION_ID,
          correctionDeadline: '2026-12-18',
          gradePublicationCircuit: 'DIRECT',
          columns: [{ type: 'EXAM', sequenceNumber: 1, date: null }],
          students: [{ enrollmentId: 3, lastname: 'Rossi', name: 'Camila', dni: '42114673', condition: 'IN_PROGRESS', finalEnabled: false, pendingRequirements: [], grades: [] }],
        }),
      ),
    );
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=notas`);

    expect(await screen.findByLabelText('Parcial 1 de Rossi, Camila')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Notas' })).toHaveAttribute('data-state', 'active');
  });

  it('una comisión cerrada no ofrece acciones sobre los avisos', async () => {
    mockearConfig(unaConfig({ termEndDate: UN_ANIO_ATRAS }));
    mockearAvisos([unAviso()]);
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByText('Cambio de aula del jueves'));

    expect(screen.queryByRole('button', { name: 'Nuevo aviso' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Eliminar' })).not.toBeInTheDocument();
  });

  it('tocar la fila despliega el mensaje del aviso', async () => {
    mockearConfig();
    mockearAvisos([unAviso()]);
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByText('Cambio de aula del jueves'));

    expect(screen.getByText('Mensaje')).toBeInTheDocument();
    expect(screen.getByText('La clase del jueves se dicta en el Aula 204.')).toBeInTheDocument();
  });

  it('the row toggle is a keyboard button that reports whether the notice is expanded', async () => {
    mockearConfig();
    mockearAvisos([unAviso()]);
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    const toggle = await screen.findByRole('button', { name: 'Ver detalle: Cambio de aula del jueves' });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    toggle.focus();
    await user.keyboard('{Enter}');

    expect(await screen.findByRole('button', { name: 'Ver detalle: Cambio de aula del jueves', expanded: true })).toBeInTheDocument();
    expect(screen.getByText('Mensaje')).toBeInTheDocument();
  });

  it('un aviso programado avisa que el segmento se calcula al enviarlo', async () => {
    mockearConfig();
    mockearAvisos([unAviso({ status: 'SCHEDULED', sentAt: null, scheduledFor: '2026-12-01T08:00:00' })]);
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByText('Cambio de aula del jueves'));

    expect(screen.getByText(/se calcula en el momento del envío/)).toBeInTheDocument();
  });

  it('tocar el pill de audiencia abre los destinatarios y no despliega la fila', async () => {
    mockearConfig();
    mockearAvisos([unAviso({ audienceLabel: 'Desaprobaron 2° parcial' })]);
    server.use(
      http.get(`${API}/announcements/10/recipients`, () =>
        HttpResponse.json([{ studentId: 1, file: 'A-1042', name: 'Valentina Suárez', readAt: null }]),
      ),
    );
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByRole('button', { name: 'Ver destinatarios: Desaprobaron 2° parcial' }));

    const dialogo = await screen.findByRole('dialog');
    expect(within(dialogo).getByText('A-1042')).toBeInTheDocument();
    expect(within(dialogo).getByText('Valentina Suárez')).toBeInTheDocument();
    expect(screen.queryByText('Mensaje')).not.toBeInTheDocument();
  });

  it('con error de la query muestra el card de error y no el estado vacío', async () => {
    mockearConfig();
    server.use(
      http.get(`${API}/subject-sections/${SECTION_ID}/announcements`, () => new HttpResponse(null, { status: 500 })),
    );
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    expect(await screen.findByText('No pudimos cargar los avisos')).toBeInTheDocument();
    expect(screen.queryByText(/Todavía no publicaste avisos/)).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('una comisión de un ciclo anterior sin configuración muestra la ficha en vez de una pantalla en blanco', async () => {
    server.use(
      http.get(`${API}/me/section-evaluation-configs/${SECTION_ID}`, () => new HttpResponse(null, { status: 404 })),
      http.get(`${API}/me/teaching-sections`, () =>
        HttpResponse.json([
          { id: SECTION_ID, type: 'PROGRAM', subjectName: 'Pedagogía', sectionName: 'Comisión A', termStartDate: '2024-03-04T00:00:00', termEndDate: '2024-12-13T00:00:00' },
        ]),
      ),
    );
    montar();

    expect(await screen.findByRole('heading', { name: 'Pedagogía · Comisión A' })).toBeInTheDocument();
    expect(screen.getByText('Esta comisión no tiene configuración de evaluación')).toBeInTheDocument();
  });

  it('una comisión que no es del docente o no existe muestra un estado de error', async () => {
    server.use(
      http.get(`${API}/me/section-evaluation-configs/${SECTION_ID}`, () => new HttpResponse(null, { status: 403 })),
      http.get(`${API}/me/teaching-sections`, () => HttpResponse.json([])),
    );
    montar();

    expect(await screen.findByText('No encontramos esta comisión')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Volver a Mis comisiones' })).toBeInTheDocument();
  });

  it('lets the teacher send a draft past the deadline and warns it will be flagged as late', async () => {
    mockearConfig(
      unaConfig({
        status: 'DRAFT',
        canEdit: true,
        canSubmit: true,
        submissionWouldBeLate: true,
        submittedAfterDeadline: false,
        evaluationConfigDeadline: '2026-03-16',
        termStartDate: '2026-03-02T00:00:00',
        termEndDate: '2026-12-18T00:00:00',
        hasFinal: true,
        tpCount: 1,
        tp1DueDate: '2026-04-24',
        exam1Date: '2026-05-15',
        exam2Date: '2026-09-11',
        finalCall1Date: '2026-12-02',
        finalCall2Date: '2026-12-16',
        minRegularGrade: 4,
        minApprovalGrade: 4,
        promotionMinGrade: 7,
      }),
    );
    montar();

    expect(await screen.findByText(/El plazo venció el 16.*marcada como fuera de plazo/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Enviar a aprobación' })).toBeEnabled();
  });

  it('una configuración rechazada muestra el motivo y se puede reenviar', async () => {
    mockearConfig(
      unaConfig({
        status: 'REJECTED',
        rejectionReason: 'El 2do llamado cae fuera del ciclo',
        canEdit: true,
        canSubmit: true,
        hasFinal: true,
        tpCount: 1,
        tp1DueDate: '2026-04-24',
        exam1Date: '2026-05-15',
        exam2Date: '2026-09-11',
        finalCall1Date: '2026-12-02',
        finalCall2Date: '2026-12-10',
        termEndDate: '2026-12-11T00:00:00',
      }),
    );
    montar();

    expect(await screen.findByText(/El 2do llamado cae fuera del ciclo/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reenviar a aprobación' })).toBeEnabled();
  });

  it('un error de fecha del backend se explica con su motivo', async () => {
    mockearConfig(unaConfig({ status: 'DRAFT', canEdit: true, canSubmit: true, hasFinal: true }));
    server.use(
      http.put(`${API}/me/section-evaluation-configs/${SECTION_ID}`, () =>
        HttpResponse.json(errorBody('EVALUATION_DATE_ON_HOLIDAY'), { status: 400 }),
      ),
    );
    const user = userEvent.setup();
    montar();

    await user.click(await screen.findByRole('button', { name: 'Guardar borrador' }));

    expect(await screen.findByText(/Una de las fechas cae en un feriado/)).toBeInTheDocument();
  });

  it('marca la fecha que cae después del cierre del cuatrimestre', async () => {
    mockearConfig(
      unaConfig({
        status: 'DRAFT',
        canEdit: true,
        canSubmit: true,
        hasFinal: true,
        termStartDate: '2026-03-02T00:00:00',
        termEndDate: '2026-12-11T00:00:00',
        finalCall2Date: '2026-12-16',
      }),
    );
    montar();

    expect(await screen.findByText('Fuera del cuatrimestre')).toBeInTheDocument();
  });

  it('si el esquema no tiene final no pide llamados a final', async () => {
    mockearConfig(unaConfig({ status: 'DRAFT', canEdit: true, canSubmit: true, hasFinal: false }));
    montar();

    expect(await screen.findByText('Parciales')).toBeInTheDocument();
    expect(screen.queryByText('1er llamado a final')).not.toBeInTheDocument();
  });

  it('el diálogo de borrado nombra el aviso y enfoca la salida segura', async () => {
    mockearConfig();
    mockearAvisos([unAviso()]);
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByText('Cambio de aula del jueves'));
    await user.click(screen.getByRole('button', { name: 'Eliminar' }));

    const dialogo = await screen.findByRole('dialog');
    expect(within(dialogo).getByText('Eliminar “Cambio de aula del jueves”')).toBeInTheDocument();
    expect(within(dialogo).getByRole('button', { name: 'Volver' })).toHaveFocus();
  });

  async function expandScheduled(user, extra = {}) {
    mockearConfig();
    mockearAvisos([unAviso({ status: 'SCHEDULED', sentAt: null, scheduledFor: '2099-01-01T08:00:00', ...extra })]);
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);
    await user.click(await screen.findByText('Cambio de aula del jueves'));
  }

  it('sendNowAsksForConfirmationWithRecipientCount', async () => {
    let published = false;
    server.use(
      http.get(`${API}/announcements/10/publish-preview`, () => HttpResponse.json({ recipientCount: 31 })),
      http.post(`${API}/announcements/10/publish`, () => {
        published = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    await expandScheduled(user);

    await user.click(screen.getByRole('button', { name: 'Enviar ahora' }));
    const dialog = await screen.findByRole('dialog');
    expect(await within(dialog).findByText(/Lo van a recibir 31 alumnos/)).toBeInTheDocument();
    expect(published).toBe(false);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar ahora' }));

    await waitFor(() => expect(published).toBe(true));
  });

  it('sendNowIsHiddenForSentAnnouncement', async () => {
    const user = userEvent.setup();
    await expandScheduled(user, { status: 'SENT', sentAt: '2026-03-01T08:00:00', scheduledFor: null });

    expect(screen.queryByRole('button', { name: 'Enviar ahora' })).not.toBeInTheDocument();
  });

  it('sendNowIsHiddenWhenSectionIsClosed', async () => {
    const user = userEvent.setup();
    mockearConfig(unaConfig({ termEndDate: '2020-12-13T00:00:00' }));
    mockearAvisos([unAviso({ status: 'SCHEDULED', sentAt: null, scheduledFor: '2099-01-01T08:00:00' })]);
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByText('Cambio de aula del jueves'));

    expect(screen.queryByRole('button', { name: 'Enviar ahora' })).not.toBeInTheDocument();
  });

  it('cancelSendKeepsAnnouncementAsDraft', async () => {
    let unscheduled = false;
    mockearConfig();
    server.use(
      http.get(`${API}/subject-sections/${SECTION_ID}/announcements`, () =>
        HttpResponse.json([
          unAviso(
            unscheduled
              ? { status: 'DRAFT', sentAt: null }
              : { status: 'SCHEDULED', sentAt: null, scheduledFor: '2099-01-04T10:00:00' },
          ),
        ]),
      ),
      http.post(`${API}/announcements/10/unschedule`, () => {
        unscheduled = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByRole('button', { name: 'Ver detalle: Cambio de aula del jueves' }));
    await user.click(screen.getByRole('button', { name: 'Cancelar envío' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Cancelar envío' }));

    expect(await screen.findByRole('button', { name: 'Publicar aviso' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cancelar envío' })).not.toBeInTheDocument();
  });

  it('draftFilterShowsOnlyDrafts', async () => {
    mockearConfig();
    mockearAvisos([unAviso(), unAviso({ id: 11, title: 'Apunte sin terminar', status: 'DRAFT', sentAt: null })]);
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await screen.findByText('Cambio de aula del jueves');
    await user.click(screen.getByRole('button', { name: 'Borradores' }));

    expect(screen.getByText('Apunte sin terminar')).toBeInTheDocument();
    expect(screen.queryByText('Cambio de aula del jueves')).not.toBeInTheDocument();
  });

  it('publishingDraftWithPastExpiryAsksForNewDate', async () => {
    mockearConfig();
    mockearAvisos([unAviso({ status: 'DRAFT', sentAt: null, expiresAt: '2020-03-01' })]);
    server.use(http.get(`${API}/announcements/10/publish-preview`, () => HttpResponse.json({ recipientCount: 25 })));
    const user = userEvent.setup();
    montar(`/docente/mis-comisiones/${SECTION_ID}?tab=avisos`);

    await user.click(await screen.findByRole('button', { name: 'Ver detalle: Cambio de aula del jueves' }));
    await user.click(screen.getByRole('button', { name: 'Publicar aviso' }));
    const dialog = await screen.findByRole('dialog');

    expect(within(dialog).getByText(/Elegí otra fecha de vencimiento/)).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Cambiar fecha' })).toBeInTheDocument();
    expect(within(dialog).queryByRole('button', { name: 'Publicar aviso' })).not.toBeInTheDocument();
  });
});
