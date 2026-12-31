import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Link, Route, Routes } from 'react-router-dom';
import { Home } from 'lucide-react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { RoleShell } from '@/layouts/RoleShell';
import { groupMenuItems, menuItemsFor } from '@/routes/roleMenu';

const session = vi.hoisted(() => ({ roles: ['DIRECTOR'] }));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Perez', roles: session.roles }, roles: session.roles, logout: vi.fn() }),
}));

vi.mock('@/features/release-notes/gate/ReleaseNotesGate', () => ({ ReleaseNotesGate: () => <div data-testid="release-notes-gate" /> }));

const ITEMS = [{ to: '/director/inicio', label: 'Inicio', icon: Home }];

function renderShell(route = '/director/inicio') {
  return renderWithProviders(
    <ThemeProvider>
      <RoleShell titulo="Director" items={ITEMS} />
    </ThemeProvider>,
    { route },
  );
}

describe('RoleShell', () => {
  afterEach(() => {
    session.roles = ['DIRECTOR'];
    vi.unstubAllEnvs();
  });

  it('mountsTheReleaseNotesGateInsideTheShell', () => {
    renderShell();

    expect(screen.getByTestId('release-notes-gate')).toBeInTheDocument();
  });

  it('director sees the version label when the build has a version', () => {
    vi.stubEnv('VITE_BUILD_VERSION', 'v1.4.0');

    renderShell();

    expect(screen.getByTestId('version-label')).toHaveTextContent('Versión v1.4.0');
  });

  it('director sees no version label when the build has no version', () => {
    vi.stubEnv('VITE_BUILD_VERSION', '');

    renderShell();

    expect(screen.queryByTestId('version-label')).not.toBeInTheDocument();
  });

  it('non director never sees the version label', () => {
    vi.stubEnv('VITE_BUILD_VERSION', 'v1.4.0');
    session.roles = ['DOCENTE'];

    renderShell();

    expect(screen.queryByTestId('version-label')).not.toBeInTheDocument();
  });

  it('hides the breadcrumb on a single level route', () => {
    renderShell('/alumno/pagos');

    expect(screen.queryByRole('navigation', { name: 'Ruta de navegación' })).not.toBeInTheDocument();
  });

  it('shows the breadcrumb on a route with two levels', () => {
    session.roles = ['ALUMNO'];
    renderShell('/alumno/pagos/notas-de-credito');

    expect(screen.getByRole('navigation', { name: 'Ruta de navegación' })).toBeInTheDocument();
  });

  it('shell wrapper reads the spacing variables', () => {
    const { container } = renderShell();

    expect(container.firstChild).toHaveClass('p-(--shell-pad)', 'gap-(--shell-gap)');
  });

  it('main carries its own padding', () => {
    renderShell();

    expect(screen.getByRole('main')).toHaveClass('px-4', 'py-5', 'sm:py-6');
  });

  it('main reserves scroll padding so focused fields stay clear of the sticky action bar', () => {
    renderShell();

    expect(screen.getByRole('main')).toHaveClass('scroll-pb-32');
  });

  it('mobile header shows the brand mark instead of the page title', () => {
    renderShell();

    const titles = screen.queryAllByText('Inicio').filter((node) => node.className.includes('lg:hidden'));
    expect(titles).toHaveLength(0);
  });

  it('keeps the theme toggle out of the drawer', async () => {
    renderShell();

    await userEvent.click(screen.getByRole('button', { name: 'Abrir menú' }));

    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    expect(within(screen.getByRole('dialog')).queryByRole('button', { name: /Tema/ })).not.toBeInTheDocument();
  });

  it('moves focus to the page heading after navigating', async () => {
    renderWithProviders(
      <ThemeProvider>
        <Routes>
          <Route element={<RoleShell titulo="Director" items={ITEMS} />}>
            <Route path="/director/inicio" element={<Link to="/director/alumnos">Ir</Link>} />
            <Route path="/director/alumnos" element={<h1>Alumnos</h1>} />
          </Route>
        </Routes>
      </ThemeProvider>,
      { route: '/director/inicio' },
    );

    await userEvent.click(screen.getByRole('link', { name: 'Ir' }));

    const heading = await screen.findByRole('heading', { name: 'Alumnos' });
    await waitFor(() => expect(heading).toHaveFocus());
  });
  it('uses the side menu by default', () => {
    renderShell();

    expect(screen.queryByRole('navigation', { name: 'Principal' })).not.toBeInTheDocument();
    expect(screen.getAllByRole('navigation').length).toBeGreaterThan(0);
  });

  it('replaces the side menu with the top bar when the role asks for it', () => {
    const { container } = renderWithProviders(
      <ThemeProvider>
        <RoleShell titulo="Director" items={ITEMS} topNav />
      </ThemeProvider>,
      { route: '/director/inicio' },
    );

    expect(screen.getByRole('navigation', { name: 'Principal' })).toBeInTheDocument();
    expect(container.firstChild).not.toHaveClass('lg:flex-row');
    expect(screen.getByRole('button', { name: 'Abrir menú' })).toBeInTheDocument();
  });

  describe('top bar width option', () => {
    function renderTopBar(topNav) {
      return renderWithProviders(
        <ThemeProvider>
          <RoleShell titulo="Preceptor" items={ITEMS} topNav={topNav} />
        </ThemeProvider>,
        { route: '/director/inicio' },
      );
    }

    it('standard top bar appears from lg and the drawer header disappears from lg', () => {
      renderTopBar(true);

      expect(screen.getByRole('navigation', { name: 'Principal' }).parentElement).toHaveClass('lg:flex');
      expect(screen.getByRole('button', { name: 'Abrir menú' })).toHaveClass('lg:hidden');
    });

    it('director top bar appears from 1280px and keeps the drawer header until then', () => {
      renderTopBar('wideDirector');

      expect(screen.getByRole('navigation', { name: 'Principal' }).parentElement).toHaveClass('min-[1280px]:flex');
      expect(screen.getByRole('button', { name: 'Abrir menú' })).toHaveClass('min-[1280px]:hidden');
    });

    it('wide top bar appears from 1220px and keeps the drawer header until then', () => {
      renderTopBar('wide');

      const bar = screen.getByRole('navigation', { name: 'Principal' }).parentElement;
      expect(bar).toHaveClass('min-[1220px]:flex');
      expect(bar).not.toHaveClass('lg:flex');
      const trigger = screen.getByRole('button', { name: 'Abrir menú' });
      expect(trigger).toHaveClass('min-[1220px]:hidden');
      expect(trigger).not.toHaveClass('lg:hidden');
      expect(trigger.closest('.pt-4.px-4')).toHaveClass('min-[1220px]:hidden');
    });

    it('top bar shows only the AB logo and the avatar initials without the user name', () => {
      renderTopBar('wide');

      const bar = screen.getByRole('navigation', { name: 'Principal' }).parentElement;
      expect(within(bar).getByRole('link', { name: 'Ir al inicio' }).firstElementChild.className).toContain('[&>div:last-child]:hidden');
      expect(within(bar).getByRole('button', { name: 'Mi cuenta' })).not.toHaveTextContent('Ana');
    });

    it('exposes a single main navigation', () => {
      renderTopBar('wide');

      expect(screen.getAllByRole('navigation', { name: 'Principal' })).toHaveLength(1);
    });
  });
  it('shows Grupo > Pantalla from the role menu', () => {
    session.roles = ['ADMINISTRATIVO'];
    renderWithProviders(
      <ThemeProvider>
        <RoleShell titulo="Administrativo" items={menuItemsFor('administrativo')} groups={groupMenuItems('administrativo', menuItemsFor('administrativo'))} topNav="wide" />
      </ThemeProvider>,
      { route: '/crm/resumen' },
    );

    const trail = screen.getByRole('navigation', { name: 'Ruta de navegación' });
    expect(within(trail).getByRole('link', { name: 'Ingreso' })).toHaveAttribute('href', '/solicitudes-de-ingreso');
    expect(within(trail).getByText('Resumen')).toBeInTheDocument();
  });

  it('shows no breadcrumb on Inicio of a role with groups', () => {
    renderWithProviders(
      <ThemeProvider>
        <RoleShell titulo="Administrativo" items={menuItemsFor('administrativo')} groups={groupMenuItems('administrativo', menuItemsFor('administrativo'))} topNav="wide" />
      </ThemeProvider>,
      { route: '/inicio' },
    );

    expect(screen.queryByRole('navigation', { name: 'Ruta de navegación' })).not.toBeInTheDocument();
  });
});
