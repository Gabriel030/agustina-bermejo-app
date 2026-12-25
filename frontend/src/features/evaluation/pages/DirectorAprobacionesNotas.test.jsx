import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorAprobacionesNotas } from './DirectorAprobacionesNotas';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

function row(overrides) {
  return {
    sectionKind: 'PROGRAM',
    sectionId: 7,
    gradeType: 'EXAM',
    sequenceNumber: 1,
    subjectName: 'Álgebra I',
    sectionName: 'Comisión B',
    code: 'ALG-B',
    gradeCount: 31,
    submittedAt: '2026-12-13T10:00:00',
    submittedById: 3,
    submittedByName: 'Pablo Díaz',
    termId: 1,
    termLabel: '2026 C2',
    ...overrides,
  };
}

const rows = [row({}), row({ sectionId: 8, subjectName: 'Bases de Datos', gradeCount: 27, submittedById: 4, submittedByName: 'Laura Giménez' })];

function useInbox(body = rows) {
  server.use(http.get(`${API}/grade-publication/inbox`, () => HttpResponse.json(body)));
}

describe('DirectorAprobacionesNotas', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
    toastMock.error.mockClear();
  });

  it('explains an empty inbox', async () => {
    useInbox([]);
    renderWithProviders(<DirectorAprobacionesNotas />);

    expect(await screen.findByText('Nada para publicar')).toBeInTheDocument();
  });

  it('publishes the selected evaluations together after confirming', async () => {
    useInbox();
    const posted = [];
    server.use(
      http.post(`${API}/grade-publication/inbox/authorize`, async ({ request }) => {
        posted.push(await request.json());
        return HttpResponse.json({ gradeCount: 58, slotCount: 2, studentCount: 40 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAprobacionesNotas />);

    await user.click(await screen.findByRole('checkbox', { name: 'Elegir todas' }));
    expect(screen.getByText('2 seleccionadas')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Publicar 2' }));
    await user.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Publicar' }));

    await waitFor(() => expect(posted).toHaveLength(1));
    expect(posted[0].items).toHaveLength(2);
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('2 evaluaciones publicadas (58 notas)'));
  });

  it('keeps the dialog and the selection when publishing fails', async () => {
    useInbox();
    server.use(http.post(`${API}/grade-publication/inbox/authorize`, () => HttpResponse.json(errorBody('GRADE_ITEM_SUBMISSION_NOT_PENDING'), { status: 409 })));
    const user = userEvent.setup();
    renderWithProviders(<DirectorAprobacionesNotas />);

    await user.click(await screen.findByRole('checkbox', { name: 'Elegir Parcial 1 de Álgebra I' }));
    await user.click(screen.getByRole('button', { name: 'Publicar 1' }));
    await user.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Publicar' }));

    expect(await screen.findByText('No se publicó ninguna.')).toBeInTheDocument();
    expect(screen.getByText('1 seleccionada')).toBeInTheDocument();
  });

  it('returns an evaluation to the teacher with a required reason', async () => {
    useInbox();
    server.use(
      http.get(`${API}/grade-publication/inbox/detail`, () => HttpResponse.json([{ dni: '40111222', studentName: 'Acosta, Lucía', score: '8' }])),
      http.get(`${API}/grade-publication/inbox/history`, () => HttpResponse.json([])),
    );
    const posted = [];
    server.use(
      http.post(`${API}/program-sections/7/grade-items/return`, async ({ request }) => {
        posted.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAprobacionesNotas />);

    await user.click((await screen.findAllByRole('button', { name: 'Revisar' }))[0]);
    await user.click(await screen.findByRole('button', { name: 'Devolver al docente' }));
    const dialog = await screen.findByRole('dialog', { name: 'Devolver al docente' });
    await user.click(within(dialog).getByRole('button', { name: 'Devolver' }));
    expect(await within(dialog).findByText('El motivo es obligatorio.')).toBeInTheDocument();
    await user.type(within(dialog).getByRole('textbox'), 'Faltan recuperatorios');
    await user.click(within(dialog).getByRole('button', { name: 'Devolver' }));

    await waitFor(() => expect(posted).toEqual([{ gradeType: 'EXAM', sequenceNumber: 1, reason: 'Faltan recuperatorios' }]));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Devuelta al docente'));
  });
  it('shows the pending count as a pill next to the title', async () => {
    useInbox();
    renderWithProviders(<DirectorAprobacionesNotas />);

    expect(await screen.findByText('2 pendientes')).toBeInTheDocument();
  });

  it('shows the pending pill in singular when one evaluation is waiting', async () => {
    useInbox([row({})]);
    renderWithProviders(<DirectorAprobacionesNotas />);

    expect(await screen.findByText('1 pendiente')).toBeInTheDocument();
  });

  it('shows the error inside the return dialog and keeps it open when returning fails', async () => {
    useInbox();
    server.use(
      http.get(`${API}/grade-publication/inbox/detail`, () => HttpResponse.json([{ dni: '40111222', studentName: 'Acosta, Lucía', score: '8' }])),
      http.get(`${API}/grade-publication/inbox/history`, () => HttpResponse.json([])),
      http.post(`${API}/program-sections/7/grade-items/return`, () => HttpResponse.json(errorBody('GRADE_ITEM_SUBMISSION_NOT_PENDING'), { status: 409 })),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAprobacionesNotas />);

    await user.click((await screen.findAllByRole('button', { name: 'Revisar' }))[0]);
    await user.click(await screen.findByRole('button', { name: 'Devolver al docente' }));
    const dialog = await screen.findByRole('dialog', { name: 'Devolver al docente' });
    await user.type(within(dialog).getByRole('textbox'), 'Faltan recuperatorios');
    await user.click(within(dialog).getByRole('button', { name: 'Devolver' }));

    expect(await within(dialog).findByRole('alert')).toBeInTheDocument();
    expect(toastMock.error).not.toHaveBeenCalled();
  });
});
