import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { setupStatusHalfwayHandler, setupStatusCompleteHandler, uiState } from '@/test/mocks/onboardingHandlers';
import { seededPermissionsHandler } from '@/test/mocks/seededPermissionsHandler';
import { PrimerosPasosDialog } from '@/features/onboarding/components/PrimerosPasosDialog';

let currentUser;

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: currentUser }),
}));

function renderDialog(role = 'ADMINISTRATIVO') {
  currentUser = { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: [role] };
  const onOpenChange = vi.fn();
  server.use(seededPermissionsHandler(role));
  renderWithProviders(<PrimerosPasosDialog open onOpenChange={onOpenChange} />, { route: `/${role.toLowerCase()}/inicio` });
  return { user: userEvent.setup(), onOpenChange };
}

describe('PrimerosPasosDialog', () => {
  beforeEach(() => {
    server.use(setupStatusHalfwayHandler);
  });

  it('showsProgressAndStartsOnTheFirstPendingStepOfTheRole', async () => {
    renderDialog();

    expect(await screen.findByText('36% listo · 5 de 14 pasos hechos')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /Docentes y preceptores/ })).toBeInTheDocument();
    expect(screen.getByText('Pendiente')).toBeInTheDocument();
  });

  it('marksAStepAsDoneWhenTheServerReportsIt', async () => {
    const { user } = renderDialog();
    await screen.findByText(/listo ·/);

    await user.click(screen.getByRole('button', { name: /Feriados del año/ }));

    expect(screen.getByText('Hecho')).toBeInTheDocument();
  });

  it('listsTheMissingPrerequisitesOfAPendingStep', async () => {
    server.use(http.get('http://localhost:8080/onboarding/setup-status', () => HttpResponse.json({ steps: [{ id: 'team', done: false, count: 0 }], billingMode: 'FULL' })));
    const { user } = renderDialog();
    await screen.findByText(/listo ·/);

    await user.click(screen.getByRole('button', { name: /Cohorte/ }));

    expect(screen.getByText(/Antes conviene terminar: Carrera, Período lectivo, Docentes y preceptores/)).toBeInTheDocument();
  });

  it('tellsWhoDoesTheStepWhenTheRoleHasNoScreenForIt', async () => {
    const { user } = renderDialog();
    await screen.findByText(/listo ·/);

    await user.click(screen.getByRole('checkbox', { name: 'Solo mis pasos' }));
    await user.click(screen.getByRole('button', { name: /Armá tu equipo/ }));

    expect(screen.getByText('Lo hace ADMIN. Pedíselo a esa persona.')).toBeInTheDocument();
  });

  it('showsOnlyTheStepsOfTheRoleByDefault', async () => {
    renderDialog('PRECEPTOR');
    await screen.findByText(/listo ·/);

    expect(screen.getByRole('button', { name: /Ciclo y comisiones/ })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Armá tu equipo/ })).not.toBeInTheDocument();
  });

  it('closesAndGoesToTheScreenOfTheStep', async () => {
    const { user, onOpenChange } = renderDialog();
    await screen.findByText(/listo ·/);

    await user.click(screen.getByRole('button', { name: /Ir a esta pantalla · Personal/ }));

    expect(onOpenChange).toHaveBeenCalledWith(false);
  });

  it('savesDismissedWhenTheCheckboxIsChecked', async () => {
    const saved = [];
    server.use(
      http.get('http://localhost:8080/me/ui-state/:key', () => HttpResponse.json(uiState('onboarding.primeros-pasos', { seenAt: '2026-12-01T10:00:00Z', dismissed: false }))),
      http.put('http://localhost:8080/me/ui-state/:key', async ({ request }) => {
        const body = await request.json();
        saved.push(body.value.dismissed);
        return HttpResponse.json(uiState('onboarding.primeros-pasos', body.value));
      }),
    );
    const { user } = renderDialog();
    await screen.findByText(/listo ·/);

    await user.click(screen.getByRole('checkbox', { name: 'No mostrar al iniciar sesión' }));

    await waitFor(() => expect(saved).toEqual([true]));
  });

  it('showsFullProgressWhenEverythingIsDone', async () => {
    server.use(setupStatusCompleteHandler);
    renderDialog();

    expect(await screen.findByText('100% listo · 14 de 14 pasos hechos')).toBeInTheDocument();
  });
});
