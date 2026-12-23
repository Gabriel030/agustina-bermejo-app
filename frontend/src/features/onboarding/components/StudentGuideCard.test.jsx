import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { uiState, uiStateErrorHandler, uiStateSaveErrorHandler, uiStateSavedHandler } from '@/test/mocks/onboardingHandlers';
import { contractObject } from '@/test/fixtures/fromContract';
import { Toaster } from '@/components/ui/toaster';
import { useUiState } from '@/features/onboarding/hooks/useUiState';
import { StudentGuideCard } from '@/features/onboarding/components/StudentGuideCard';

const API = 'http://localhost:8080';
const GUIDE_KEY = 'onboarding.alumno-guia';

function SavedStateProbe() {
  const saved = useUiState(GUIDE_KEY);
  return <p>{saved.isFetching ? 'cargando estado' : 'estado listo'}</p>;
}

function mountGuide() {
  return renderWithProviders(
    <>
      <h1>Hola</h1>
      <SavedStateProbe />
      <StudentGuideCard />
      <Toaster />
    </>,
    { route: '/alumno/inicio' },
  );
}

function modulesWithBilling(mode) {
  return http.get(`${API}/me/modules`, () => HttpResponse.json(contractObject('/me/modules', { billing: { mode } })));
}

describe('StudentGuideCard', () => {
  it('showsALoadingPlaceholderUntilTheSavedStateArrives', async () => {
    mountGuide();
    expect(screen.getByText('Cargando la guía')).toBeInTheDocument();
    await screen.findByRole('region', { name: 'Empezá por acá' });
    expect(screen.queryByText('Cargando la guía')).not.toBeInTheDocument();
  });

  it('showsThreeStepsWithPaymentsWhenNothingWasSaved', async () => {
    server.use(modulesWithBilling('FULL'));
    mountGuide();
    const steps = await screen.findByRole('list', { name: 'Pasos de la guía' });
    const titles = within(steps).getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent);
    expect(titles).toEqual(['Completá tu perfil', 'Mirá tu calendario', 'Revisá tus pagos']);
    expect(within(steps).getByRole('link', { name: 'Ver mis pagos' })).toHaveAttribute('href', '/alumno/pagos');
  });

  it('showsSubjectsInsteadOfPaymentsWhenBillingIsOff', async () => {
    server.use(modulesWithBilling('OFF'));
    mountGuide();
    const steps = await screen.findByRole('list', { name: 'Pasos de la guía' });
    expect(within(steps).getByRole('link', { name: 'Ver mis materias' })).toHaveAttribute('href', '/alumno/mis-carreras');
    expect(within(steps).queryByRole('link', { name: 'Ver mis pagos' })).not.toBeInTheDocument();
  });

  it('showsNothingWhenTheStudentAlreadyHidTheGuide', async () => {
    server.use(uiStateSavedHandler);
    mountGuide();
    await screen.findByText('estado listo');
    expect(screen.queryByRole('heading', { name: 'Empezá por acá' })).not.toBeInTheDocument();
  });

  it('showsNothingWhenTheSavedStateFailsToLoad', async () => {
    server.use(uiStateErrorHandler);
    mountGuide();
    await screen.findByText('estado listo');
    expect(screen.queryByRole('heading', { name: 'Empezá por acá' })).not.toBeInTheDocument();
  });

  it('savesTheGuideAsDismissedAndOffersToUndoWhenHiding', async () => {
    let saved = null;
    server.use(
      http.put(`${API}/me/ui-state/:key`, async ({ params, request }) => {
        const body = await request.json();
        saved = { key: params.key, value: body.value };
        return HttpResponse.json(uiState(params.key, body.value));
      }),
    );
    const user = userEvent.setup();
    mountGuide();
    await user.click(await screen.findByRole('button', { name: 'Ocultar guía' }));
    expect(await screen.findByRole('button', { name: 'Deshacer' })).toBeInTheDocument();
    expect(saved).toEqual({ key: GUIDE_KEY, value: { dismissed: true } });
    expect(screen.queryByRole('heading', { name: 'Empezá por acá' })).not.toBeInTheDocument();
  });

  it('showsTheGuideAgainWhenUndoingTheHide', async () => {
    const user = userEvent.setup();
    mountGuide();
    await user.click(await screen.findByRole('button', { name: 'Ocultar guía' }));
    await user.click(await screen.findByRole('button', { name: 'Deshacer' }));
    expect(await screen.findByRole('heading', { name: 'Empezá por acá' })).toBeInTheDocument();
  });

  it('keepsTheGuideAndExplainsHowToRetryWhenHidingFails', async () => {
    server.use(uiStateSaveErrorHandler);
    const user = userEvent.setup();
    mountGuide();
    await user.click(await screen.findByRole('button', { name: 'Ocultar guía' }));
    const guide = await screen.findByRole('region', { name: 'Empezá por acá' });
    expect(await within(guide).findByRole('alert')).toHaveTextContent('No pudimos ocultar la guía');
    expect(screen.getByRole('button', { name: 'Ocultar guía' })).toBeEnabled();
  });

  it('movesFocusToThePageTitleAfterHiding', async () => {
    const user = userEvent.setup();
    mountGuide();
    await user.click(await screen.findByRole('button', { name: 'Ocultar guía' }));
    await waitFor(() => expect(screen.getByRole('heading', { level: 1 })).toHaveFocus());
  });
});
