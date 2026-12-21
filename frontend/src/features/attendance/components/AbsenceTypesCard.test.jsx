import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AbsenceTypesCard } from './AbsenceTypesCard';

const API = 'http://localhost:8080';
const toastMock = vi.hoisted(() => ({ success: vi.fn(), warning: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

let types;
let requests;

beforeEach(() => {
  vi.clearAllMocks();
  requests = [];
  types = [
    { id: 1, name: 'Injustificada', weight: 1, countsAsAbsence: true, active: true },
    { id: 2, name: 'Enfermedad', weight: 0.5, countsAsAbsence: true, active: true },
    { id: 3, name: 'Paro de transporte', weight: 0, countsAsAbsence: false, active: false },
  ];
  server.use(
    http.get(`${API}/attendance/absence-types`, () => HttpResponse.json(types)),
    http.post(`${API}/attendance/absence-types`, async ({ request }) => {
      const body = await request.json();
      requests.push({ method: 'POST', body });
      if (body.name === 'Injustificada') return HttpResponse.json(errorBody('ABSENCE_TYPE_NAME_TAKEN'), { status: 409 });
      return HttpResponse.json({ id: 9, ...body, countsAsAbsence: body.weight > 0, active: true }, { status: 201 });
    }),
    http.put(`${API}/attendance/absence-types/:id/active`, async ({ request, params }) => {
      requests.push({ method: 'PUT-active', id: params.id, body: await request.json() });
      return HttpResponse.json({ ...types[1], active: false });
    }),
    http.put(`${API}/attendance/absence-types/:id`, async ({ request, params }) => {
      requests.push({ method: 'PUT', id: params.id, body: await request.json() });
      return HttpResponse.json({ ...types[1] });
    }),
  );
});

describe('AbsenceTypesCard', () => {
  it('lists the types with their weight and filters them by state with counters', async () => {
    renderWithProviders(<AbsenceTypesCard />);

    expect(await screen.findByText('Enfermedad')).toBeInTheDocument();
    expect(screen.getByText('Media falta')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Desactivados/ })).toHaveTextContent('1');

    await userEvent.click(screen.getByRole('button', { name: /Desactivados/ }));

    expect(screen.queryByText('Enfermedad')).not.toBeInTheDocument();
    expect(screen.getByText('Paro de transporte')).toBeInTheDocument();
  });

  it('tells the user when only one type exists', async () => {
    types = [types[0]];
    renderWithProviders(<AbsenceTypesCard />);

    expect(await screen.findByText('Solo existe «Injustificada»')).toBeInTheDocument();
  });

  it('creates a type with the half absence shortcut', async () => {
    renderWithProviders(<AbsenceTypesCard />);
    await screen.findByText('Enfermedad');

    await userEvent.click(screen.getByRole('button', { name: /Nuevo/ }));
    await userEvent.type(await screen.findByLabelText('Nombre'), 'Mesa de examen');
    await userEvent.click(screen.getByRole('radio', { name: /Media falta/ }));
    await userEvent.click(screen.getByRole('button', { name: 'Crear tipo' }));

    await waitFor(() => expect(requests).toEqual([{ method: 'POST', body: { name: 'Mesa de examen', weight: 0.5 } }]));
    expect(toastMock.success).toHaveBeenCalledWith('Tipo creado');
  });

  it('sends a custom weight typed with a comma', async () => {
    renderWithProviders(<AbsenceTypesCard />);
    await screen.findByText('Enfermedad');

    await userEvent.click(screen.getByRole('button', { name: /Nuevo/ }));
    await userEvent.type(await screen.findByLabelText('Nombre'), 'Tardanza');
    await userEvent.click(screen.getByRole('radio', { name: /Otro valor/ }));
    await userEvent.type(screen.getByLabelText('Valor de la ponderación'), '0,25');
    await userEvent.click(screen.getByRole('button', { name: 'Crear tipo' }));

    await waitFor(() => expect(requests[0].body).toEqual({ name: 'Tardanza', weight: 0.25 }));
  });

  it('blocks the save with an empty name and with a weight out of range', async () => {
    renderWithProviders(<AbsenceTypesCard />);
    await screen.findByText('Enfermedad');

    await userEvent.click(screen.getByRole('button', { name: /Nuevo/ }));
    await userEvent.click(await screen.findByRole('button', { name: 'Crear tipo' }));
    expect(await screen.findByText('Escribí un nombre.')).toBeInTheDocument();

    await userEvent.type(screen.getByLabelText('Nombre'), 'Tardanza');
    await userEvent.click(screen.getByRole('radio', { name: /Otro valor/ }));
    await userEvent.type(screen.getByLabelText('Valor de la ponderación'), '1,5');
    await userEvent.click(screen.getByRole('button', { name: 'Crear tipo' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/entre 0 y 1/);
    expect(requests).toEqual([]);
  });

  it('shows the server message when the name is already taken and keeps the panel open', async () => {
    renderWithProviders(<AbsenceTypesCard />);
    await screen.findByText('Enfermedad');

    await userEvent.click(screen.getByRole('button', { name: /Nuevo/ }));
    await userEvent.type(await screen.findByLabelText('Nombre'), 'Injustificada');
    await userEvent.click(screen.getByRole('button', { name: 'Crear tipo' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/nombre/i);
    expect(screen.getByLabelText('Nombre')).toHaveValue('Injustificada');
  });

  it('opens a row, shows its current weight and saves the edit', async () => {
    renderWithProviders(<AbsenceTypesCard />);

    await userEvent.click(await screen.findByText('Enfermedad'));
    const panel = await screen.findByRole('dialog');
    expect(within(panel).getByRole('radio', { name: /Media falta/ })).toBeChecked();

    await userEvent.click(within(panel).getByRole('radio', { name: /Falta completa/ }));
    await userEvent.click(within(panel).getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(requests).toEqual([{ method: 'PUT', id: '2', body: { name: 'Enfermedad', weight: 1 } }]));
  });

  it('asks for confirmation before deactivating a type', async () => {
    renderWithProviders(<AbsenceTypesCard />);

    await userEvent.click(await screen.findByText('Enfermedad'));
    await userEvent.click(await screen.findByRole('button', { name: 'Desactivar tipo' }));
    expect(requests).toEqual([]);
    expect(await screen.findByText(/Hoy: Activo\. Nuevo: Desactivado/)).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Desactivar' }));

    await waitFor(() => expect(requests).toEqual([{ method: 'PUT-active', id: '2', body: { active: false } }]));
    expect(toastMock.success).toHaveBeenCalledWith('Tipo desactivado');
  });
});
