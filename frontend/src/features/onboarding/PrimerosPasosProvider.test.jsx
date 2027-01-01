import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { setupStatusCompleteHandler, setupStatusHalfwayHandler, uiStateSavedHandler } from '@/test/mocks/onboardingHandlers';
import { PrimerosPasosProvider } from '@/features/onboarding/PrimerosPasosProvider';
import { usePrimerosPasos } from '@/features/onboarding/primerosPasosContext';
import { seededPermissionsHandler } from '@/test/mocks/seededPermissionsHandler';

let currentUser;

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: currentUser }),
}));

function OpenProbe() {
  return <p>{usePrimerosPasos().isOpen ? 'abierto' : 'cerrado'}</p>;
}

function renderProvider(role) {
  currentUser = { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: [role] };
  server.use(seededPermissionsHandler(role));
  renderWithProviders(
    <PrimerosPasosProvider>
      <p>Inicio</p>
      <OpenProbe />
    </PrimerosPasosProvider>,
    { route: `/${role.toLowerCase()}/inicio` },
  );
}

describe('PrimerosPasosProvider', () => {
  beforeEach(() => {
    sessionStorage.clear();
    server.use(setupStatusHalfwayHandler);
  });

  it('opensByItselfForADirectorWithPendingSteps', async () => {
    renderProvider('DIRECTOR');

    expect(await screen.findByRole('dialog', { name: 'Primeros pasos' })).toBeInTheDocument();
  });

  it('tellsItsConsumersWhenTheDialogIsOpen', async () => {
    renderProvider('DIRECTOR');

    expect(await screen.findByText('abierto')).toBeInTheDocument();
  });

  it('doesNotOpenAgainInTheSameSessionOnceShown', async () => {
    sessionStorage.setItem('primeros-pasos.shown', '1');
    renderProvider('DIRECTOR');

    await screen.findByText('Inicio');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('doesNotOpenWhenTheUserTurnedItOffForGood', async () => {
    server.use(uiStateSavedHandler);
    renderProvider('DIRECTOR');

    await screen.findByText('Inicio');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('doesNotOpenWhenEveryStepIsDone', async () => {
    server.use(setupStatusCompleteHandler);
    renderProvider('DIRECTOR');

    await screen.findByText('Inicio');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('neverOpensByItselfForAPreceptor', async () => {
    let requested = false;
    server.use(http.get('http://localhost:8080/onboarding/setup-status', () => {
      requested = true;
      return HttpResponse.json({ steps: [], billingMode: 'FULL' });
    }));
    renderProvider('PRECEPTOR');

    await screen.findByText('Inicio');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(requested).toBe(false);
  });
});
