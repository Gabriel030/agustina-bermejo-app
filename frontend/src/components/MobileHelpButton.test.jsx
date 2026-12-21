import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { MobileHelpButton } from '@/components/MobileHelpButton';
import { ThemeProvider } from '@/context/ThemeContext';

let currentUser;

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: currentUser, logout: vi.fn() }),
}));

function renderButton() {
  const user = userEvent.setup();
  render(
    <ThemeProvider>
      <MemoryRouter initialEntries={['/director/inicio']}>
        <MobileHelpButton hiddenFrom="lg:hidden" />
      </MemoryRouter>
    </ThemeProvider>,
  );
  return user;
}

describe('MobileHelpButton', () => {
  beforeEach(() => {
    currentUser = { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] };
  });

  it('rendersAFortyFourPixelHelpButtonForStaffHiddenOnDesktop', () => {
    renderButton();

    const help = screen.getByRole('button', { name: 'Ayuda' });
    expect(help).toHaveAttribute('aria-haspopup', 'dialog');
    expect(help).toHaveClass('h-11', 'w-11', 'lg:hidden');
  });

  it('opensTheHelpDialogWithTheManualAndClosesWithEscapeReturningFocus', async () => {
    const user = renderButton();

    await user.click(screen.getByRole('button', { name: 'Ayuda' }));
    const helpDialog = await screen.findByRole('dialog', { name: 'Ayuda' });
    expect(within(helpDialog).getByRole('link', { name: 'Manual de ayuda' })).toHaveAttribute('href', '/ayuda');

    await user.keyboard('{Escape}');
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.getByRole('button', { name: 'Ayuda' })).toHaveFocus();
  });

  it('hidesTheHelpButtonForStudents', () => {
    currentUser = { id: 1, nombre: 'Ana', apellido: 'Perez', roles: ['ALUMNO'] };
    renderButton();

    expect(screen.queryByRole('button', { name: 'Ayuda' })).not.toBeInTheDocument();
  });
});
