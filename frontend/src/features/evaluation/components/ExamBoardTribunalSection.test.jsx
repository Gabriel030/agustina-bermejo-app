import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardFixture } from '@/test/fixtures/examBoards';
import { examBoardTribunalChangeFixture } from '@/test/mocks/examBoardTribunalHandlers';
import { ExamBoardTribunalSection } from './ExamBoardTribunalSection';

const API = 'http://localhost:8080';

const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast }));

globalThis.ResizeObserver ??= class {
  observe() {}
  unobserve() {}
  disconnect() {}
};

const INSTRUCTORS = [
  { id: 11, name: 'Ana Pérez' },
  { id: 12, name: 'Luis Gómez' },
  { id: 13, name: 'Rosa Díaz' },
];

function board(overrides = {}) {
  return examBoardFixture({
    id: 6,
    presidentInstructorId: 11,
    tribunalMembers: [
      { instructorId: 11, name: 'Ana Pérez', role: 'PRESIDENT' },
      { instructorId: 12, name: 'Luis Gómez', role: 'MEMBER' },
    ],
    ...overrides,
  });
}

function renderSection(props = {}) {
  server.use(http.get(`${API}/instructors`, () => HttpResponse.json(INSTRUCTORS)));
  const user = userEvent.setup();
  renderWithProviders(<ExamBoardTribunalSection board={board()} tribunalReason={null} bookReason={null} {...props} />);
  return user;
}

function captureTribunalRequests() {
  const sent = { tribunal: null, bookAndFolio: null };
  server.use(
    http.put(`${API}/exam-boards/6/tribunal`, async ({ request }) => {
      sent.tribunal = await request.json();
      return HttpResponse.json(board());
    }),
    http.put(`${API}/exam-boards/6/book-and-folio`, async ({ request }) => {
      sent.bookAndFolio = await request.json();
      return HttpResponse.json(board());
    }),
  );
  return sent;
}

describe('ExamBoardTribunalSection', () => {
  it('given a board with president and vocal, then both are preselected and the save bar is hidden', async () => {
    renderSection();

    expect(await screen.findAllByRole('option', { name: 'Rosa Díaz' })).not.toHaveLength(0);
    expect(screen.getByLabelText(/Presidente/)).toHaveValue('11');
    expect(screen.getByLabelText('Vocal 1')).toHaveValue('12');
    expect(screen.queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
  });

  it('given the president is cleared, when saving, then it shows the missing president error and sends nothing', async () => {
    const user = renderSection();
    const sent = captureTribunalRequests();
    await screen.findAllByRole('option', { name: 'Rosa Díaz' });

    await user.selectOptions(screen.getByLabelText(/Presidente/), '');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText('Falta el presidente.')).toBeInTheDocument();
    expect(sent.tribunal).toBeNull();
  });

  it('given a vocal equal to the president, when saving, then it shows that the person already belongs to the tribunal', async () => {
    const user = renderSection();
    const sent = captureTribunalRequests();
    await screen.findAllByRole('option', { name: 'Rosa Díaz' });

    await user.selectOptions(screen.getByLabelText('Vocal 1'), '11');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText('Ya integra el tribunal.')).toBeInTheDocument();
    expect(sent.tribunal).toBeNull();
  });

  it('given a new empty vocal, when saving, then it asks to choose a teacher', async () => {
    const user = renderSection();
    await screen.findAllByRole('option', { name: 'Rosa Díaz' });

    await user.click(screen.getByRole('button', { name: 'Agregar vocal' }));
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText('Elegí un docente.')).toBeInTheDocument();
  });

  it('given a changed tribunal and book, when saving, then both requests carry the new values', async () => {
    const user = renderSection();
    const sent = captureTribunalRequests();
    await screen.findAllByRole('option', { name: 'Rosa Díaz' });

    await user.selectOptions(screen.getByLabelText(/Presidente/), '13');
    await user.click(screen.getByRole('button', { name: 'Agregar vocal' }));
    await user.selectOptions(screen.getByLabelText('Vocal 2'), '11');
    await user.type(screen.getByLabelText(/Libro/), ' 12 ');
    await user.type(screen.getByLabelText(/Folio/), '87');
    expect(screen.getByText('2 cambios sin guardar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(sent.bookAndFolio).toEqual({ bookNumber: '12', folioNumber: '87' }));
    expect(sent.tribunal).toEqual({ presidentInstructorId: 13, memberInstructorIds: [12, 11] });
    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Cambios guardados.'));
  });

  it('given only the book changed, when saving, then the tribunal request is not sent', async () => {
    const user = renderSection();
    const sent = captureTribunalRequests();
    await screen.findAllByRole('option', { name: 'Rosa Díaz' });

    await user.type(screen.getByLabelText(/Libro/), '9');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(sent.bookAndFolio).toEqual({ bookNumber: '9', folioNumber: null }));
    expect(sent.tribunal).toBeNull();
  });

  it('given the server rejects the tribunal, when saving, then it shows the translated message and keeps the changes', async () => {
    const user = renderSection();
    server.use(
      http.put(`${API}/exam-boards/6/tribunal`, () =>
        HttpResponse.json(errorBody('EXAM_BOARD_TRIBUNAL_INSTRUCTOR_NOT_QUALIFIED'), { status: 409 }),
      ),
    );
    await screen.findAllByRole('option', { name: 'Rosa Díaz' });

    await user.selectOptions(screen.getByLabelText(/Presidente/), '13');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText(/no tiene asignación en la materia de la mesa/)).toBeInTheDocument();
    expect(screen.getByLabelText(/Presidente/)).toHaveValue('13');
  });

  it('given changes, when discarding, then the saved values come back and the bar disappears', async () => {
    const user = renderSection();
    await screen.findAllByRole('option', { name: 'Rosa Díaz' });

    await user.selectOptions(screen.getByLabelText(/Presidente/), '13');
    await user.click(screen.getByRole('button', { name: 'Descartar' }));

    expect(screen.getByLabelText(/Presidente/)).toHaveValue('11');
    expect(screen.queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
  });

  it('given a tribunal reason and a book reason, then both are read only with the reasons shown', async () => {
    renderSection({ tribunalReason: 'Solo se puede cambiar una mesa programada.', bookReason: 'La mesa está cancelada.' });

    expect(await screen.findByText('Solo se puede cambiar una mesa programada.')).toBeInTheDocument();
    expect(screen.getByText('La mesa está cancelada.')).toBeInTheDocument();
    expect(screen.queryByLabelText(/Presidente/)).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Agregar vocal' })).not.toBeInTheDocument();
    expect(screen.getByLabelText(/Libro/)).toBeDisabled();
    expect(screen.getByText('Ana Pérez')).toBeInTheDocument();
  });

  it('given a tribunal reason but an editable book, then the book can still be saved', async () => {
    const user = renderSection({ tribunalReason: 'Con notas cargadas no se puede modificar el tribunal.' });
    const sent = captureTribunalRequests();

    await user.type(await screen.findByLabelText(/Folio/), '3');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(sent.bookAndFolio).toEqual({ bookNumber: null, folioNumber: '3' }));
  });

  it('given tribunal changes, when opening the history, then they are listed with the replaced person and the actor', async () => {
    const user = renderSection();
    server.use(
      http.get(`${API}/exam-boards/6/tribunal-changes`, () =>
        HttpResponse.json([
          examBoardTribunalChangeFixture({ id: 2, type: 'MEMBER_REPLACED', instructorName: 'Rosa Díaz', previousInstructorName: 'Luis Gómez' }),
          examBoardTribunalChangeFixture({ id: 1 }),
        ]),
      ),
    );

    await user.click(await screen.findByRole('button', { name: /Cambios del tribunal/ }));

    expect(await screen.findByText(/Vocal reemplazado/)).toBeInTheDocument();
    expect(screen.getByText(/reemplaza a Luis Gómez/)).toBeInTheDocument();
    expect(screen.getByText(/Presidente asignado/)).toBeInTheDocument();
    expect(screen.getAllByText(/Marcela Quiroga/)).toHaveLength(2);
  });

  it('given no tribunal changes, when opening the history, then it says so', async () => {
    const user = renderSection();
    server.use(http.get(`${API}/exam-boards/6/tribunal-changes`, () => HttpResponse.json([])));

    await user.click(await screen.findByRole('button', { name: /Cambios del tribunal/ }));

    expect(await screen.findByText('Todavía no hubo cambios en el tribunal.')).toBeInTheDocument();
  });

  it('given the history fails to load, when opening it, then it shows an error', async () => {
    const user = renderSection();
    server.use(http.get(`${API}/exam-boards/6/tribunal-changes`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));

    await user.click(await screen.findByRole('button', { name: /Cambios del tribunal/ }));

    expect(await screen.findByText('No pudimos cargar los cambios del tribunal.')).toBeInTheDocument();
  });
});
