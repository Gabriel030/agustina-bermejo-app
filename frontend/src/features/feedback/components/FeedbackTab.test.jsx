import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { renderWithProviders } from '@/test/renderWithProviders';
import { server } from '@/test/mocks/server';
import { feedbackConfigDisabledHandler } from '@/test/mocks/feedbackHandlers';
import { Toaster } from '@/components/ui/toaster';
import { StaffLayout } from '@/layouts/StaffLayout';
import { PlatformLayout } from '@/layouts/PlatformLayout';
import { PublicLayout } from '@/layouts/PublicLayout';
import { ThemeProvider } from '@/context/ThemeContext';
import { FeedbackTab } from './FeedbackTab';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

vi.mock('@/pwa/SystemBar', () => ({ SystemBar: () => null }));

const MINIMIZED_KEY = 'feedbackTab:minimized';
const FEEDBACK_CONFIG_KEY = ['me', 'feedback-config'];

afterEach(() => {
  window.localStorage.clear();
  vi.restoreAllMocks();
});

function renderTabWithClient(route = '/director/inicio') {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[route]}>
        <FeedbackTab />
        <Toaster />
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return queryClient;
}

function feedbackRegion() {
  return screen.queryByRole('region', { name: 'Feedback' });
}

describe('FeedbackTab', () => {
  it('rendersInsideRoleShellAndNotInPublicLayout', async () => {
    renderWithProviders(
      <ThemeProvider>
        <StaffLayout role="director" />
      </ThemeProvider>,
      { route: '/director/inicio' },
    );
    expect(await screen.findByRole('region', { name: 'Feedback' })).toBeInTheDocument();
  });

  it('isNotRenderedInPublicLayout', async () => {
    renderWithProviders(
      <Routes>
        <Route element={<PublicLayout />}>
          <Route path="/legal/terminos" element={<h1>Contenido</h1>} />
        </Route>
      </Routes>,
      { route: '/legal/terminos' },
    );
    await screen.findByRole('heading', { name: 'Contenido' });
    expect(feedbackRegion()).not.toBeInTheDocument();
  });

  it('isHiddenInPlatformLayoutAndGates', async () => {
    renderWithProviders(
      <ThemeProvider>
        <PlatformLayout />
      </ThemeProvider>,
      { route: '/plataforma' },
    );
    await screen.findByRole('main');
    expect(feedbackRegion()).not.toBeInTheDocument();
  });

  it('isHiddenWhenConfigDisabled', async () => {
    server.use(feedbackConfigDisabledHandler);
    const queryClient = renderTabWithClient();
    await waitFor(() => expect(queryClient.getQueryState(FEEDBACK_CONFIG_KEY)?.status).toBe('success'));
    expect(feedbackRegion()).not.toBeInTheDocument();
  });

  it('minimizesAndRemembersPerDevice', async () => {
    const user = userEvent.setup();
    renderTabWithClient();
    await user.click(await screen.findByRole('button', { name: 'Minimizar la etiqueta de feedback' }));

    expect(screen.getByRole('button', { name: 'Mostrar feedback' })).toBeInTheDocument();
    expect(window.localStorage.getItem(MINIMIZED_KEY)).toBe('true');
  });

  it('keepsMinimizedStateAfterRemount', async () => {
    window.localStorage.setItem(MINIMIZED_KEY, 'true');
    renderTabWithClient();
    expect(await screen.findByRole('button', { name: 'Mostrar feedback' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Minimizar la etiqueta de feedback' })).not.toBeInTheDocument();
  });

  it('restoresTheTabWhenMinimizedIconIsTouched', async () => {
    const user = userEvent.setup();
    window.localStorage.setItem(MINIMIZED_KEY, 'true');
    renderTabWithClient();
    await user.click(await screen.findByRole('button', { name: 'Mostrar feedback' }));

    expect(screen.getByRole('button', { name: 'Enviar feedback' })).toBeInTheDocument();
    expect(window.localStorage.getItem(MINIMIZED_KEY)).toBe('false');
  });

  it('reservesRailWidthSoItNeverCoversContent', async () => {
    renderWithProviders(
      <ThemeProvider>
        <StaffLayout role="director" />
      </ThemeProvider>,
      { route: '/director/inicio' },
    );
    const region = await screen.findByRole('region', { name: 'Feedback' });
    expect(screen.getByRole('main').nextElementSibling).toBe(region);
    expect(region).toHaveClass('w-7');
  });

  it('isHiddenInPrint', async () => {
    renderTabWithClient();
    expect(await screen.findByRole('region', { name: 'Feedback' })).toHaveClass('print:hidden');
  });

  it('opensTheFormFromTheTab', async () => {
    const user = userEvent.setup();
    renderTabWithClient();
    await user.click(await screen.findByRole('button', { name: 'Enviar feedback' }));
    const dialog = await screen.findByRole('dialog', { name: 'Enviar feedback' });
    expect(within(dialog).getByRole('textbox', { name: 'Título' })).toBeInTheDocument();
  });

  it('opensAsBottomSheetOnMobile', async () => {
    const user = userEvent.setup();
    vi.spyOn(window, 'matchMedia').mockImplementation((query) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    }));
    renderTabWithClient();
    await user.click(await screen.findByRole('button', { name: 'Enviar feedback' }));
    expect(await screen.findByRole('dialog', { name: 'Enviar feedback' })).toHaveAttribute('data-side', 'bottom');
  });

  it('platformLayoutNeverRequestsFeedbackConfig', async () => {
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter initialEntries={['/plataforma']}>
          <ThemeProvider>
            <PlatformLayout />
          </ThemeProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );
    await screen.findByRole('main');
    expect(queryClient.getQueryCache().find({ queryKey: FEEDBACK_CONFIG_KEY })).toBeUndefined();
  });
});
