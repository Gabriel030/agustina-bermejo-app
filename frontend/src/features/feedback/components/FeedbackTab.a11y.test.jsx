import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { submitFeedbackRateLimitedHandler } from '@/test/mocks/feedbackHandlers';
import { Toaster } from '@/components/ui/toaster';
import { FeedbackTab } from './FeedbackTab';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

const MINIMIZED_KEY = 'feedbackTab:minimized';

afterEach(() => {
  window.localStorage.clear();
});

function renderTab() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/director/inicio']}>
        <FeedbackTab />
        <Toaster />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

async function openForm(user) {
  await user.click(await screen.findByRole('button', { name: 'Enviar feedback' }));
  return screen.findByRole('dialog', { name: 'Enviar feedback' });
}

describe('FeedbackTab accessibility', () => {
  it('tabHasAccessibleNameWhenMinimized', async () => {
    window.localStorage.setItem(MINIMIZED_KEY, 'true');
    renderTab();
    expect(await screen.findByRole('button', { name: 'Mostrar feedback' })).toBeInTheDocument();
  });

  it('tabAndOpenFormHaveNoAxeViolations', async () => {
    const user = userEvent.setup();
    renderTab();
    await screen.findByRole('button', { name: 'Enviar feedback' });
    expect(await axe(document.body)).toHaveNoViolations();

    await openForm(user);
    expect(await axe(document.body)).toHaveNoViolations();
  });

  it('dialogTrapsFocusAndReturnsItToTab', async () => {
    const user = userEvent.setup();
    renderTab();
    const tab = await screen.findByRole('button', { name: 'Enviar feedback' });
    const dialog = await openForm(user);

    for (let step = 0; step < 12; step += 1) {
      await user.tab();
      expect(dialog).toContainElement(document.activeElement);
    }

    await user.keyboard('{Escape}');
    await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Enviar feedback' })).not.toBeInTheDocument());
    await waitFor(() => expect(tab).toHaveFocus());
  });

  it('focusStartsOnTitleField', async () => {
    const user = userEvent.setup();
    renderTab();
    const dialog = await openForm(user);
    await waitFor(() => expect(within(dialog).getByRole('textbox', { name: 'Título' })).toHaveFocus());
  });

  it('escapeAsksConfirmationWhenDirty', async () => {
    const user = userEvent.setup();
    renderTab();
    const dialog = await openForm(user);
    await user.type(within(dialog).getByRole('textbox', { name: 'Título' }), 'No puedo guardar');
    await user.keyboard('{Escape}');

    const confirmation = await screen.findByRole('alertdialog', { name: '¿Descartar el feedback?' });
    await user.click(within(confirmation).getByRole('button', { name: 'Seguir escribiendo' }));

    await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
    expect(within(screen.getByRole('dialog', { name: 'Enviar feedback' })).getByRole('textbox', { name: 'Título' })).toHaveValue(
      'No puedo guardar',
    );
  });

  it('errorsAreAssociatedToFields', async () => {
    const user = userEvent.setup();
    renderTab();
    const dialog = await openForm(user);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar' }));

    const titleField = within(dialog).getByRole('textbox', { name: 'Título' });
    const titleError = await within(dialog).findByText('Escribí un título de al menos 3 letras.');
    expect(titleField).toHaveAttribute('aria-invalid', 'true');
    expect(titleField.getAttribute('aria-describedby').split(' ')).toContain(titleError.id);
  });

  it('resultIsAnnouncedInLiveRegion', async () => {
    const user = userEvent.setup();
    server.use(submitFeedbackRateLimitedHandler);
    renderTab();
    const dialog = await openForm(user);
    await user.type(within(dialog).getByRole('textbox', { name: 'Título' }), 'No puedo guardar la nota');
    await user.type(within(dialog).getByRole('textbox', { name: 'Detalle' }), 'Al tocar Guardar queda cargando.');
    await user.click(within(dialog).getByRole('button', { name: 'Enviar' }));

    const failure = await within(dialog).findByRole('alert');
    expect(failure).toHaveTextContent('No pudimos enviarlo.');
  });
});
