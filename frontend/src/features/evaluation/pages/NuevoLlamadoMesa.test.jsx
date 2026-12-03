import { describe, expect, it } from 'vitest';
import { fireEvent, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { examBoardFixture } from '@/test/fixtures/examBoards';
import { installFixedClock } from '@/test/fixedClock';
import { createExamBoardHandler, examBoardCreationHandlers, examBoardHolidayHandler, examBoardOptionsForbiddenHandler } from '@/test/mocks/examBoardCreationHandlers';
import { NuevoLlamadoMesa } from './NuevoLlamadoMesa';

const ROUTE = '/preceptor/mesas-de-examen/nuevo';

installFixedClock({ advanceWithRealTime: true });

function renderPage(role = 'preceptor') {
  server.use(...examBoardCreationHandlers);
  return renderWithProviders(<NuevoLlamadoMesa role={role} />, { route: ROUTE });
}

function setDateTime(label, value) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}

async function fillRequiredFields({ examDate = '2026-12-01T09:00' } = {}) {
  await userEvent.selectOptions(await screen.findByLabelText('Materia'), 'Didáctica');
  await userEvent.selectOptions(screen.getByLabelText('Período'), '2026 · Primer cuatrimestre');
  setDateTime('Fecha y hora del examen', examDate);
}

describe('NuevoLlamadoMesa', () => {
  it('createsTheBoardWithItsTribunalInOnePostAndOffersTheNextActions', async () => {
    let posted;
    renderPage();
    server.use(
      createExamBoardHandler(async ({ request }) => {
        posted = await request.json();
        return HttpResponse.json(examBoardFixture({ id: 77, tribunalInstructorIds: posted.tribunalInstructorIds }), { status: 201 });
      }),
    );
    const user = userEvent.setup();
    await fillRequiredFields();
    await user.type(screen.getByLabelText(/^Aula/), 'Aula 4');
    await user.click(screen.getByRole('button', { name: 'Ana Pérez' }));
    await user.click(screen.getByRole('button', { name: 'Luis Gómez' }));
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));

    expect(await screen.findByText('Paso 2 de 2')).toBeInTheDocument();
    expect(screen.getByText('Ana Pérez, Luis Gómez')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Crear mesa' }));

    expect(await screen.findByText('Mesa creada')).toBeInTheDocument();
    expect(posted).toEqual({
      subjectId: 3,
      courseSubjectId: null,
      termId: 1,
      examDate: '2026-12-01T09:00:00',
      registrationStart: null,
      registrationEnd: null,
      classroom: 'Aula 4',
      tribunalInstructorIds: [11, 12],
    });
    expect(screen.getByRole('link', { name: 'Ver la mesa' })).toHaveAttribute('href', '/preceptor/mesas-de-examen?mesa=77');

    await user.click(screen.getByRole('button', { name: 'Crear otro llamado' }));
    expect(await screen.findByRole('button', { name: 'Siguiente' })).toBeInTheDocument();
    expect(screen.getByLabelText('Materia')).toHaveValue('');
  });

  it('blocksAPastExamDateWithAnErrorLinkedToItsField', async () => {
    renderPage();
    const user = userEvent.setup();
    await fillRequiredFields({ examDate: '2026-11-01T09:00' });
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));

    const field = screen.getByLabelText('Fecha y hora del examen');
    expect(await screen.findByText('La fecha del examen ya pasó.')).toBeInTheDocument();
    expect(field).toHaveAttribute('aria-invalid', 'true');
    expect(field.getAttribute('aria-describedby')).toContain('exam-board-date-error');
    expect(screen.queryByText('Paso 2 de 2')).not.toBeInTheDocument();
  });

  it('warnsAboutAWeekendWithoutBlockingTheNextStep', async () => {
    renderPage();
    const user = userEvent.setup();
    await fillRequiredFields({ examDate: '2026-12-05T09:00' });

    expect(await screen.findByText(/cae en fin de semana/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));

    expect(await screen.findByText('Paso 2 de 2')).toBeInTheDocument();
  });

  it('blocksARegistrationWindowThatClosesAfterTheExam', async () => {
    renderPage();
    const user = userEvent.setup();
    await fillRequiredFields();
    setDateTime(/^Cierra la inscripción/, '2026-12-02T09:00');
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));

    expect(await screen.findByText('La inscripción no puede cerrar después del examen.')).toBeInTheDocument();
  });

  it('showsTheHolidayErrorFromTheServerInTheConfirmationStep', async () => {
    renderPage();
    server.use(examBoardHolidayHandler);
    const user = userEvent.setup();
    await fillRequiredFields({ examDate: '2026-12-08T09:00' });
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await user.click(await screen.findByRole('button', { name: 'Crear mesa' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('La fecha del examen cae en un feriado.');
    expect(screen.getByRole('button', { name: 'Volver' })).toBeEnabled();
    expect(screen.queryByText('Mesa creada')).not.toBeInTheDocument();
  });

  it('goesBackToTheFormKeepingTheTypedValues', async () => {
    renderPage();
    const user = userEvent.setup();
    await fillRequiredFields();
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await user.click(await screen.findByRole('button', { name: 'Volver' }));

    await waitFor(() => expect(screen.getByLabelText('Fecha y hora del examen')).toHaveValue('2026-12-01T09:00'));
  });

  it('showsTheNoAccessStateWhenTheRoleCannotManageBoards', () => {
    renderPage('docente');

    expect(screen.getByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.getByText(/evaluation\.manage_exam_boards/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Siguiente' })).not.toBeInTheDocument();
  });

  it('showsALoadErrorWhenTheOptionsFail', async () => {
    server.use(examBoardOptionsForbiddenHandler, ...examBoardCreationHandlers);
    renderWithProviders(<NuevoLlamadoMesa role="preceptor" />, { route: ROUTE });

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });
});
