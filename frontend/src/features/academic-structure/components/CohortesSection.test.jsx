import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CohortesSection } from './CohortesSection';
import { myModulesFixture } from '@/test/fixtures/myModules';

const API = 'http://localhost:8080';

describe('CohortesSection — load failure', () => {
  it('shows the error state, blocks creating a cohort and reloads on retry', async () => {
    let calls = 0;
    server.use(
      http.get(`${API}/programs/7/cohorts`, () => {
        calls += 1;
        return calls === 1 ? new HttpResponse(null, { status: 500 }) : HttpResponse.json([]);
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<CohortesSection programId={7} />);

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar las cohortes');
    expect(screen.getByRole('button', { name: /Nueva cohorte/ })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Sin cohortes')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});

describe('CohortesSection — billing mode', () => {
  function mockMode(mode) {
    server.use(
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture(mode))),
      http.get(`${API}/programs/7/cohorts`, () => HttpResponse.json([])),
    );
  }

  it('does not offer to create cohorts in mirror mode nor asks for templates', async () => {
    let askedTemplates = false;
    mockMode('MIRROR');
    server.use(
      http.get(`${API}/programs/7/year-billing-templates`, () => {
        askedTemplates = true;
        return new HttpResponse(null, { status: 404 });
      }),
    );
    renderWithProviders(<CohortesSection programId={7} />);

    expect(await screen.findByText('No se pueden crear cohortes mientras tu instituto no facture desde la plataforma.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Nueva cohorte/ })).not.toBeInTheDocument();
    expect(askedTemplates).toBe(false);
  });

  it('offers to create cohorts when billing is off and opens the side panel', async () => {
    mockMode('OFF');
    const user = userEvent.setup();
    renderWithProviders(<CohortesSection programId={7} programName="Carrera de prueba" />);

    expect(await screen.findByText('Creá una cohorte de ingreso para empezar a recibir inscripciones.')).toBeInTheDocument();
    const buttons = await screen.findAllByRole('button', { name: /Nueva cohorte/ });
    expect(buttons).toHaveLength(2);
    await user.click(buttons[1]);

    const panel = await screen.findByRole('dialog', { name: 'Nueva cohorte de ingreso' });
    expect(panel).toHaveTextContent('Carrera de prueba');
  });
});
