import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { setupStatusCompleteHandler, setupStatusHalfwayHandler } from '@/test/mocks/onboardingHandlers';
import { PrimerosPasosPrompt } from '@/features/onboarding/components/PrimerosPasosPrompt';
import { seededPermissionsHandler } from '@/test/mocks/seededPermissionsHandler';

let currentUser;

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: currentUser }),
}));

function renderPrompt(role) {
  currentUser = { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: [role] };
  server.use(seededPermissionsHandler(role));
  renderWithProviders(<PrimerosPasosPrompt fallback={<p>Todo al día</p>} />, { route: `/${role.toLowerCase()}/inicio` });
}

describe('PrimerosPasosPrompt', () => {
  it('showsTheProgressInsteadOfAllClearWhenStepsArePending', async () => {
    server.use(setupStatusHalfwayHandler);
    renderPrompt('DIRECTOR');

    expect(await screen.findByRole('button', { name: 'Abrir Primeros pasos' })).toBeInTheDocument();
    expect(screen.getByText(/5 de 14 pasos hechos/)).toBeInTheDocument();
    expect(screen.queryByText('Todo al día')).not.toBeInTheDocument();
  });

  it('showsTheFallbackWhenEveryStepIsDone', async () => {
    server.use(setupStatusCompleteHandler);
    renderPrompt('DIRECTOR');

    expect(await screen.findByText('Todo al día')).toBeInTheDocument();
  });

  it('showsTheFallbackForARoleThatDoesNotConfigureTheInstitute', async () => {
    renderPrompt('DOCENTE');

    expect(await screen.findByText('Todo al día')).toBeInTheDocument();
  });
});
