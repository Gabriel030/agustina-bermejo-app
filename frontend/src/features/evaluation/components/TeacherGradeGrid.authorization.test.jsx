import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { TeacherGradeGrid } from './TeacherGradeGrid';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

function gridWith(columns, circuit = 'SECRETARIAT_AUTHORIZATION') {
  return {
    sectionId: 7,
    correctionDeadline: '2026-12-18',
    evaluationSchemeName: 'Cuatrimestral',
    minRegularGrade: 6,
    minApprovalGrade: 7,
    promotionMinGrade: 8,
    gradePublicationCircuit: circuit,
    columns,
    students: [
      {
        enrollmentId: 11,
        lastname: 'Benítez',
        name: 'Lucía',
        dni: '42007315',
        condition: 'REGULAR',
        finalEnabled: true,
        pendingRequirements: [],
        grades: [{ gradeItemId: 1, type: 'EXAM', sequenceNumber: 1, score: 7, date: '2026-09-16T10:00:00', comments: null, published: false, corrected: false, version: 0 }],
      },
    ],
  };
}

const draftColumn = { type: 'EXAM', sequenceNumber: 1, date: null, published: false, publishedAt: null, submissionStatus: null, returnReason: null, returnedByName: null, returnedAt: null };

function useGrid(body) {
  server.use(http.get(`${API}/program-sections/7/grade-grid`, () => HttpResponse.json(body)));
}

describe('TeacherGradeGrid with authorization circuit', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
    toastMock.error.mockClear();
  });

  it('sends a loaded column to authorization instead of publishing it', async () => {
    useGrid(gridWith([draftColumn]));
    const posted = [];
    server.use(
      http.post(`${API}/program-sections/7/grade-items/submit`, async ({ request }) => {
        posted.push(await request.json());
        return HttpResponse.json({ gradeCount: 1, studentCount: 1 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<TeacherGradeGrid sectionId="7" kind="PROGRAM" />);

    expect(screen.queryByRole('button', { name: 'Publicar Parcial 1' })).not.toBeInTheDocument();
    await user.click(await screen.findByRole('button', { name: 'Enviar Parcial 1 a autorización' }));
    await user.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Enviar' }));

    await waitFor(() => expect(posted).toEqual([{ gradeType: 'EXAM', sequenceNumber: 1 }]));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('1 nota enviada a autorización'));
  });

  it('shows a pending column locked with its explanation and no action', async () => {
    useGrid(gridWith([{ ...draftColumn, submissionStatus: 'PENDING_AUTHORIZATION' }]));
    renderWithProviders(<TeacherGradeGrid sectionId="7" kind="PROGRAM" />);

    expect(await screen.findByText('Pendiente de autorización')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Enviar Parcial 1/ })).not.toBeInTheDocument();
    expect(screen.getByLabelText('Parcial 1 de Benítez, Lucía')).toHaveAttribute('readonly');
  });

  it('shows who returned the column and when next to the reason', async () => {
    useGrid(gridWith([{ ...draftColumn, submissionStatus: 'RETURNED', returnReason: 'Faltan dos recuperatorios', returnedByName: 'Marta Ríos', returnedAt: '2026-12-14T09:30:00' }]));
    renderWithProviders(<TeacherGradeGrid sectionId="7" kind="PROGRAM" />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Devuelto por Marta Ríos el 14 de dic de 2026');
  });

  it('shows the return reason and lets the teacher resend a returned column', async () => {
    useGrid(gridWith([{ ...draftColumn, submissionStatus: 'RETURNED', returnReason: 'Faltan dos recuperatorios' }]));
    renderWithProviders(<TeacherGradeGrid sectionId="7" kind="PROGRAM" />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Parcial 1 fue devuelto: «Faltan dos recuperatorios»');
    expect(screen.getByText('Devuelta')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reenviar Parcial 1 a autorización' })).toBeEnabled();
    expect(screen.getByLabelText('Parcial 1 de Benítez, Lucía')).not.toHaveAttribute('readonly');
  });

  it('keeps publishing directly when the subject does not require authorization', async () => {
    useGrid(gridWith([draftColumn], 'DIRECT'));
    renderWithProviders(<TeacherGradeGrid sectionId="7" kind="PROGRAM" />);

    expect(await screen.findByRole('button', { name: 'Publicar Parcial 1' })).toBeEnabled();
    expect(screen.queryByRole('button', { name: /a autorización/ })).not.toBeInTheDocument();
  });
});
