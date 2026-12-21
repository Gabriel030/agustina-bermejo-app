import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { TopHeader } from '@/components/TopHeader';
import { menuItemsFor } from '@/routes/roleMenu';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

vi.mock('@/features/workspace', () => ({
  usePendingApprovalsCount: () => 4,
}));

function renderHeader(props = {}) {
  const items = menuItemsFor('director');
  return renderWithProviders(
    <ThemeProvider>
      <TopHeader titulo="Director" items={items} {...props} />
    </ThemeProvider>,
    { route: '/director/inicio' },
  );
}

describe('TopHeader', () => {
  it('keepsTheMobileControlsInTheCanvasOrderWithTheAvatarLast', async () => {
    renderHeader({ approvalsTo: '/director/aprobaciones', showName: false });

    const menu = screen.getByRole('button', { name: 'Abrir menú' });
    const approvals = await screen.findByRole('link', { name: 'Aprobaciones, 4 pendientes' });
    const [search] = await screen.findAllByRole('button', { name: 'Buscar persona', hidden: true });
    const theme = screen.getByRole('button', { name: 'Modo oscuro' });
    const bell = screen.getByRole('button', { name: /^Notificaciones/ });
    const help = screen.getByRole('button', { name: 'Ayuda' });
    const account = screen.getByRole('link', { name: /Mi cuenta/ });
    const inOrder = [menu, approvals, search, theme, bell, help, account];
    inOrder.slice(1).forEach((node, index) => {
      expect(inOrder[index].compareDocumentPosition(node) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    });
  });

  it('hidesTheUserNameWhenTheTopBarOwnsTheShell', () => {
    renderHeader({ showName: false });

    const account = screen.getByRole('link', { name: /Mi cuenta/ });
    expect(account.querySelector('div.hidden')).not.toBeNull();
    expect(account.querySelector('div.sm\\:block')).toBeNull();
  });

  it('movesFocusThroughMenuShortcutSearchThemeBellHelpAndAccountInOrder', async () => {
    const user = userEvent.setup();
    renderHeader({ approvalsTo: '/director/aprobaciones', showName: false });
    await screen.findByRole('link', { name: 'Aprobaciones, 4 pendientes' });

    const focused = [];
    for (let step = 0; step < 7; step += 1) {
      await user.tab();
      focused.push(document.activeElement.getAttribute('aria-label') ?? (within(document.activeElement).queryByText('Mi cuenta') ? 'Mi cuenta' : null));
    }
    expect(focused[0]).toBe('Abrir menú');
    expect(focused[1]).toBe('Aprobaciones, 4 pendientes');
    expect(focused[2]).toBe('Buscar persona');
    expect(focused[3]).toBe('Modo oscuro');
    expect(focused[4]).toMatch(/^Notificaciones/);
    expect(focused[5]).toBe('Ayuda');
    expect(focused[6]).toBe('Mi cuenta');
  });
});
