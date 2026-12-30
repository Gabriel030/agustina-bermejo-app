import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { TopHeader } from '@/components/TopHeader';
import { menuItemsFor } from '@/routes/roleMenu';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] }, roles: ['DIRECTOR'], logout: vi.fn() }),
}));

const badge = { canSee: true, hasUnseen: false };

vi.mock('@/features/release-notes/hooks/useReleaseNotesBadge', () => ({ useReleaseNotesBadge: () => badge }));

vi.mock('@/features/workspace/hooks/usePendingApprovalsCount', () => ({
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
  beforeEach(() => {
    badge.hasUnseen = false;
  });

  it('marksTheAccountLinkWithAHiddenDotAndAnnouncesUnseenNotes', () => {
    badge.hasUnseen = true;
    renderHeader();

    const account = screen.getByRole('link', { name: /Mi cuenta, hay novedades sin ver/ });
    expect(account.querySelector('[data-testid="release-notes-dot"]')).toHaveAttribute('aria-hidden', 'true');
  });

  it('showsNoDotWhenEverythingWasSeen', () => {
    renderHeader();

    expect(screen.getByRole('link', { name: /Mi cuenta/ }).querySelector('[data-testid="release-notes-dot"]')).toBeNull();
  });

  it('keepsTheMobileControlsInTheCanvasOrderWithoutApprovalsAndTheAvatarLast', async () => {
    renderHeader({ approvalsTo: '/director/aprobaciones', showName: false });

    const menu = screen.getByRole('button', { name: 'Abrir menú' });
    const [search] = await screen.findAllByRole('button', { name: 'Buscar persona', hidden: true });
    const theme = screen.getByRole('button', { name: 'Modo oscuro' });
    const bell = screen.getByRole('button', { name: /^Notificaciones/ });
    const help = screen.getByRole('button', { name: 'Ayuda' });
    const account = screen.getByRole('link', { name: /Mi cuenta/ });
    const inOrder = [menu, search, theme, bell, help, account];
    expect(screen.queryByRole('link', { name: /^Aprobaciones/ })).not.toBeInTheDocument();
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

  it('movesFocusThroughMenuSearchThemeBellHelpAndAccountInOrder', async () => {
    const user = userEvent.setup();
    renderHeader({ approvalsTo: '/director/aprobaciones', showName: false });

    const focused = [];
    for (let step = 0; step < 6; step += 1) {
      await user.tab();
      focused.push(document.activeElement.getAttribute('aria-label') ?? (within(document.activeElement).queryByText('Mi cuenta') ? 'Mi cuenta' : null));
    }
    expect(focused[0]).toBe('Abrir menú');
    expect(focused[1]).toBe('Buscar persona');
    expect(focused[2]).toBe('Modo oscuro');
    expect(focused[3]).toMatch(/^Notificaciones/);
    expect(focused[4]).toBe('Ayuda');
    expect(focused[5]).toBe('Mi cuenta');
  });
});
