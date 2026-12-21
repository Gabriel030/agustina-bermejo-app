import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AbsenceTypeSelect } from './AbsenceTypeSelect';

const API = 'http://localhost:8080';
const toastMock = vi.hoisted(() => ({ success: vi.fn(), warning: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

const TYPES = [
  { id: 1, name: 'Injustificada', weight: 1, countsAsAbsence: true, active: true },
  { id: 2, name: 'Enfermedad', weight: 0.5, countsAsAbsence: true, active: true },
  { id: 3, name: 'Paro de transporte', weight: 0, countsAsAbsence: false, active: false },
];

let assigned;

beforeEach(() => {
  vi.clearAllMocks();
  assigned = [];
  server.use(
    http.get(`${API}/attendance/absence-types`, () => HttpResponse.json(TYPES)),
    http.put(`${API}/attendance/:id/absence-type`, async ({ request, params }) => {
      const body = await request.json();
      assigned.push({ id: params.id, body });
      return HttpResponse.json({ attendanceId: Number(params.id), absenceTypeId: body.absenceTypeId, absenceTypeName: 'x' });
    }),
  );
});

function renderSelect(entry = {}) {
  return renderWithProviders(
    <AbsenceTypeSelect
      sectionEnrollmentId={11}
      studentName="Valentina Suárez"
      entry={{ id: 41, classDate: '2026-11-05', status: 'ABSENT', absenceTypeId: null, ...entry }}
    />,
  );
}

describe('AbsenceTypeSelect', () => {
  it('offers only active types plus the option with no type', async () => {
    renderSelect();

    const select = await screen.findByLabelText(/Tipo de inasistencia del 05\/11\/2026 de Valentina Suárez/);
    await waitFor(() => expect(select).toBeEnabled());
    const labels = Array.from(select.querySelectorAll('option')).map((option) => option.textContent);
    expect(labels).toEqual(['Sin tipo (cuenta completa)', 'Injustificada · Falta completa', 'Enfermedad · Media falta']);
    expect(screen.getByText('Sin tipo, la inasistencia cuenta como una falta completa.')).toBeInTheDocument();
  });

  it('assigns the chosen type and confirms it', async () => {
    renderSelect();
    const select = await screen.findByLabelText(/Tipo de inasistencia/);
    await waitFor(() => expect(select).toBeEnabled());

    await userEvent.selectOptions(select, 'Enfermedad · Media falta');

    await waitFor(() => expect(assigned).toEqual([{ id: '41', body: { absenceTypeId: 2 } }]));
    expect(toastMock.success).toHaveBeenCalled();
  });

  it('clears the type sending null', async () => {
    renderSelect({ absenceTypeId: 2, absenceTypeName: 'Enfermedad' });
    const select = await screen.findByLabelText(/Tipo de inasistencia/);
    await waitFor(() => expect(select).toBeEnabled());
    expect(select).toHaveValue('2');
    expect(screen.getByText(/suma 0,5 de falta/)).toBeInTheDocument();

    await userEvent.selectOptions(select, 'Sin tipo (cuenta completa)');

    await waitFor(() => expect(assigned).toEqual([{ id: '41', body: { absenceTypeId: null } }]));
  });

  it('keeps a deactivated type that is already assigned visible but not selectable for others', async () => {
    renderSelect({ absenceTypeId: 3, absenceTypeName: 'Paro de transporte' });
    const select = await screen.findByLabelText(/Tipo de inasistencia/);
    await waitFor(() => expect(select).toHaveValue('3'));

    expect(screen.getByRole('option', { name: /Paro de transporte/ })).toBeDisabled();
    expect(screen.getByText(/no suma al límite/)).toBeInTheDocument();
    expect(screen.getByText(/Este tipo se desactivó después de asignarse/)).toBeInTheDocument();
  });

  it('shows the server error under the field instead of a toast', async () => {
    server.use(
      http.put(`${API}/attendance/:id/absence-type`, () =>
        HttpResponse.json(errorBody('ATTENDANCE_NOT_ABSENCE'), { status: 409 }),
      ),
    );
    renderSelect();
    const select = await screen.findByLabelText(/Tipo de inasistencia/);
    await waitFor(() => expect(select).toBeEnabled());

    await userEvent.selectOptions(select, 'Enfermedad · Media falta');

    expect(await screen.findByRole('alert')).toBeInTheDocument();
    expect(toastMock.error).not.toHaveBeenCalled();
  });
});
