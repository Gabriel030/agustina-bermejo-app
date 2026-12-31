import { typeDate } from '@/test/typeDate';
import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { myModulesFixture } from '@/test/fixtures/myModules';
import { termFixture } from '@/test/fixtures/terms';
import { NuevaCohortSheet } from './NuevaCohortSheet';

const API = 'http://localhost:8080';

function mockBillingOff({ terms = [termFixture({ id: 7, year: 2027 })], response } = {}) {
  const requests = [];
  const templateCalls = [];
  server.use(
    http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('OFF'))),
    http.get(`${API}/terms`, () => HttpResponse.json(terms)),
    http.get(`${API}/programs/12/year-billing-templates`, () => {
      templateCalls.push(true);
      return new HttpResponse(null, { status: 404 });
    }),
    http.post(`${API}/programs/12/terms/7/cohorts`, async ({ request }) => {
      requests.push(await request.json());
      return (
        response?.() ??
        HttpResponse.json(
          {
            id: 1,
            programId: 12,
            termId: 7,
            planId: 21,
            code: '2027-1C',
            intake: 'FIRST',
            admissionStart: '2027-02-01',
            admissionEnd: '2027-03-31',
            cursadaStart: '2027-04-05',
            createdAt: '2027-01-05T10:00:00',
          },
          { status: 201 },
        )
      );
    }),
  );
  return { requests, templateCalls };
}

async function fillForm(user, { admissionStart = '2027-02-01', admissionEnd = '2027-03-31', cursadaStart = '2027-04-05' } = {}) {
  await screen.findByRole('option', { name: '2027' });
  await user.selectOptions(screen.getByLabelText('Ciclo lectivo'), '7');
  await user.selectOptions(screen.getByLabelText('Semestre de ingreso'), 'FIRST');
  await typeDate(user, screen.getByLabelText('Inicio de admisión'), admissionStart);
  await typeDate(user, screen.getByLabelText('Fin de admisión'), admissionEnd);
  await typeDate(user, screen.getByLabelText('Inicio de cursada'), cursadaStart);
}

const submit = (user) => user.click(screen.getByRole('button', { name: 'Crear cohorte' }));

describe('NuevaCohortSheet — billing off', () => {
  it('creates the cohort from the term without responsible or money data', async () => {
    const { requests, templateCalls } = mockBillingOff();
    const onClose = vi.fn();
    const user = userEvent.setup();
    renderWithProviders(<NuevaCohortSheet open onClose={onClose} programId={12} />);

    await fillForm(user);
    expect(screen.queryByLabelText('Cobro')).not.toBeInTheDocument();
    expect(screen.queryByLabelText(/Descuento/)).not.toBeInTheDocument();
    await submit(user);

    await waitFor(() => expect(onClose).toHaveBeenCalled());
    expect(requests).toEqual([
      { intake: 'FIRST', admissionStart: '2027-02-01', admissionEnd: '2027-03-31', cursadaStart: '2027-04-05' },
    ]);
    expect(templateCalls).toHaveLength(0);
  });

  it('sends the chosen responsible preceptors', async () => {
    const { requests } = mockBillingOff();
    const user = userEvent.setup();
    renderWithProviders(<NuevaCohortSheet open onClose={() => {}} programId={12} />);

    await fillForm(user);
    await user.click(screen.getByRole('button', { name: 'Buscar preceptor' }));
    await user.click(await screen.findByRole('option', { name: /Marcela Quiroga/ }));
    await user.click(screen.getByRole('button', { name: 'Listo' }));
    await submit(user);

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0].responsiblePreceptorIds).toEqual([31]);
  });

  it('shows an error on each missing field and sends nothing', async () => {
    const { requests } = mockBillingOff();
    const user = userEvent.setup();
    renderWithProviders(<NuevaCohortSheet open onClose={() => {}} programId={12} />);

    await screen.findByRole('option', { name: '2027' });
    await submit(user);

    expect(screen.getByText('Elegí el ciclo lectivo.')).toBeInTheDocument();
    expect(screen.getByText('Elegí el semestre de ingreso.')).toBeInTheDocument();
    expect(screen.getByText('Indicá el inicio de admisión.')).toBeInTheDocument();
    expect(screen.getByText('Indicá el fin de admisión.')).toBeInTheDocument();
    expect(screen.getByText('Indicá el inicio de cursada.')).toBeInTheDocument();
    expect(requests).toHaveLength(0);
  });

  it('rejects admission end and course start before admission start keeping what was typed', async () => {
    const { requests } = mockBillingOff();
    const user = userEvent.setup();
    renderWithProviders(<NuevaCohortSheet open onClose={() => {}} programId={12} />);

    await fillForm(user, { admissionEnd: '2027-01-15', cursadaStart: '2027-01-31' });
    await submit(user);

    expect(screen.getByLabelText('Fin de admisión')).toHaveAccessibleDescription('No puede ser anterior al inicio de admisión.');
    expect(screen.getByLabelText('Inicio de cursada')).toHaveAccessibleDescription('No puede ser anterior al inicio de admisión.');
    expect(screen.getByLabelText('Inicio de admisión')).toHaveValue('01/02/2027');
    expect(screen.getByLabelText('Semestre de ingreso')).toHaveValue('FIRST');
    expect(requests).toHaveLength(0);
  });

  it('shows the duplicated cohort conflict inside the panel keeping what was typed', async () => {
    mockBillingOff({
      response: () =>
        HttpResponse.json({ code: 'PROGRAM_COHORT_ALREADY_EXISTS', retryable: false }, { status: 409 }),
    });
    const onClose = vi.fn();
    const user = userEvent.setup();
    renderWithProviders(<NuevaCohortSheet open onClose={onClose} programId={12} />);

    await fillForm(user);
    await submit(user);

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Ya existe una cohorte de 1er semestre en el ciclo 2027.');
    expect(alert).toHaveTextContent('Cambiá el semestre o el ciclo lectivo.');
    expect(screen.getByLabelText('Inicio de cursada')).toHaveValue('05/04/2027');
    expect(onClose).not.toHaveBeenCalled();
  });

  it('tells that there is no term and leads to the terms screen', async () => {
    mockBillingOff({ terms: [] });
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['academicstructure.manage_terms'] })));
    const onClose = vi.fn();
    const user = userEvent.setup();
    renderWithProviders(<NuevaCohortSheet open onClose={onClose} programId={12} />);

    expect(await screen.findByText('Falta el ciclo lectivo')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Crear cohorte' })).not.toBeInTheDocument();
    await user.click(await screen.findByRole('button', { name: 'Ir a ciclos lectivos' }));

    expect(onClose).toHaveBeenCalled();
  });
});
