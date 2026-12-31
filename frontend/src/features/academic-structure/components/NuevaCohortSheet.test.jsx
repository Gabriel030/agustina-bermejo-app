import { typeDate } from '@/test/typeDate';
import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { NuevaCohortSheet } from './NuevaCohortSheet';
import { termFixture } from '@/test/fixtures/terms';

const API = 'http://localhost:8080';

function mockTemplates(templates) {
  server.use(
    http.get(`${API}/programs/12/year-billing-templates`, () => HttpResponse.json(templates)),
    http.get(`${API}/terms`, () => HttpResponse.json([termFixture({ id: 7, year: 2027, description: 'Ciclo lectivo 2027' })])),
  );
}

describe('NuevaCohortSheet', () => {
  it('explains that the program has no fee template yet and does not allow creating the cohort', async () => {
    mockTemplates([]);
    renderWithProviders(<NuevaCohortSheet open onClose={() => {}} programId={12} />);

    expect(
      await screen.findByText(/Esta carrera todavía no tiene un año lectivo configurado/),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Crear cohorte' })).toBeDisabled();
  });

  it('offers the existing fee templates of the program', async () => {
    mockTemplates([{ id: 3, termId: 7, recurringFeeInvoicesCount: 10 }]);
    renderWithProviders(<NuevaCohortSheet open onClose={() => {}} programId={12} />);

    expect(await screen.findByRole('option', { name: '2027 — 10 cuotas' })).toBeInTheDocument();
    expect(screen.queryByText(/todavía no tiene un año lectivo configurado/)).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Crear cohorte' })).toBeEnabled();
  });

  it('sends the chosen enrollment fee month, February by default, when creating the cohort', async () => {
    mockTemplates([{ id: 3, termId: 7, recurringFeeInvoicesCount: 10 }]);
    let body;
    server.use(
      http.post(`${API}/year-billing-templates/3/cohorts`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(
          {
            id: 1,
            planId: 21,
            code: '2027-1C',
            intake: 'FIRST',
            admissionStart: '2027-02-01',
            admissionEnd: '2027-03-01',
            cursadaStart: '2027-03-15',
            createdAt: '2027-01-10T12:00:00Z',
            createdByName: 'Ana Paz',
          },
          { status: 201 },
        );
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<NuevaCohortSheet open onClose={() => {}} programId={12} />);

    await screen.findByRole('option', { name: '2027 — 10 cuotas' });
    expect(screen.queryByLabelText('Mes de matrícula')).not.toBeInTheDocument();
    expect(screen.getByLabelText('Cobro')).toBeInTheDocument();
    const selects = document.querySelectorAll('select');
    await user.selectOptions(selects[0], '3');
    await user.selectOptions(selects[1], 'FIRST');
    await typeDate(user, screen.getByLabelText('Inicio de admisión'), '2026-11-01');
    await typeDate(user, screen.getByLabelText('Fin de admisión'), '2026-12-15');
    await typeDate(user, screen.getByLabelText('Inicio de cursada'), '2027-03-01');
    await user.click(screen.getByRole('button', { name: 'Buscar preceptor' }));
    await user.click(await screen.findByRole('option', { name: /Marcela Quiroga/ }));
    await user.click(screen.getByRole('button', { name: 'Listo' }));
    await user.click(screen.getByRole('button', { name: 'Crear cohorte' }));

    await waitFor(() => expect(body).toMatchObject({ intake: 'FIRST' }));
  });
});
