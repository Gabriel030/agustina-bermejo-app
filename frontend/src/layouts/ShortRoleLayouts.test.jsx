import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { server } from '@/test/mocks/server';
import { platformFeedbackCounts, platformFeedbackPage } from '@/test/fixtures/platformFeedback';
import { platformFeedbackListHandler } from '@/test/mocks/platformFeedbackHandlers';
import { ThemeProvider } from '@/context/ThemeContext';
import { StaffLayout } from '@/layouts/StaffLayout';
import { PlatformLayout } from '@/layouts/PlatformLayout';

const DirectorLayout = () => <StaffLayout role="director" />;
const DocenteLayout = () => <StaffLayout role="docente" />;
const PreceptorLayout = () => <StaffLayout role="preceptor" />;
const AdministrativoLayout = () => <StaffLayout role="administrativo" />;

const authState = { roles: ['DOCENTE'] };

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({
    usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: authState.roles },
    roles: authState.roles,
    logout: vi.fn(),
  }),
}));

function renderLayout(Layout, role, route) {
  authState.roles = [role];
  return renderWithProviders(
    <ThemeProvider>
      <Layout />
    </ThemeProvider>,
    { route },
  );
}

function barLinks() {
  const bar = screen.getByRole('navigation', { name: 'Principal' });
  expect(within(bar).queryAllByRole('button')).toEqual([]);
  return within(bar).getAllByRole('link').map((link) => link.textContent);
}

describe('short role layouts', () => {
  it('shows the teacher entries with the home as plain links in the top bar', () => {
    renderLayout(DocenteLayout, 'DOCENTE', '/docente/inicio');

    expect(barLinks()).toEqual(['Inicio', 'Calendario', 'Mis comisiones', 'Tomar asistencia', 'Mesas de examen (finales)']);
  });

  it('shows the preceptor groups in the top bar with the students as a loose link', async () => {
    renderLayout(PreceptorLayout, 'PRECEPTOR', '/preceptor/inicio');

    await screen.findByRole('button', { name: 'Ingreso' });
    const bar = screen.getByRole('navigation', { name: 'Principal' });
    const labels = [...bar.children].map((node) => (node.matches('a') ? node : node.querySelector('button')).textContent);
    expect(labels).toEqual(['Inicio', 'Alumnos', 'Ingreso', 'Cursada', 'Oferta y calendario']);
  });

  it('shows the platform admin entries as plain links in the top bar without home', () => {
    renderLayout(PlatformLayout, 'PLATFORM_ADMIN', '/platform_admin/modulos');

    expect(barLinks()).toEqual(['Institutos', 'Módulos', 'Feedback', 'Auditoría', 'Backups']);
  });

  it('shows the count of new feedback next to the platform feedback entry', async () => {
    server.use(platformFeedbackListHandler(platformFeedbackPage([], { counts: platformFeedbackCounts({ NEW: 3, SEEN: 2 }) })));
    renderLayout(PlatformLayout, 'PLATFORM_ADMIN', '/platform_admin/modulos');

    expect(await screen.findByRole('link', { name: 'Feedback, 3 nuevos' })).toHaveTextContent('Feedback3');
  });

  it.each([
    [DocenteLayout, 'DOCENTE', '/docente/inicio', 'lg:flex', 'lg:hidden'],
    [PlatformLayout, 'PLATFORM_ADMIN', '/platform_admin/modulos', 'lg:flex', 'lg:hidden'],
    [PreceptorLayout, 'PRECEPTOR', '/preceptor/inicio', 'min-[1220px]:flex', 'min-[1220px]:hidden'],
    [DirectorLayout, 'DIRECTOR', '/director/inicio', 'min-[1280px]:flex', 'min-[1280px]:hidden'],
    [AdministrativoLayout, 'ADMINISTRATIVO', '/administrativo/inicio', 'min-[1220px]:flex', 'min-[1220px]:hidden'],
  ])('renders one top bar with the drawer header hidden from the same width', (Layout, role, route, barClass, drawerClass) => {
    renderLayout(Layout, role, route);

    expect(screen.getAllByRole('navigation', { name: 'Principal' })).toHaveLength(1);
    expect(screen.getByRole('navigation', { name: 'Principal' }).parentElement).toHaveClass(barClass);
    const trigger = screen.getByRole('button', { name: 'Abrir menú' });
    expect(trigger).toHaveClass(drawerClass);
    expect(trigger.closest('.pt-4.px-4')).toHaveClass(drawerClass);
  });

  it('marks the active route as current', () => {
    renderLayout(DocenteLayout, 'DOCENTE', '/mis-comisiones');

    const bar = screen.getByRole('navigation', { name: 'Principal' });
    expect(within(bar).getByRole('link', { name: 'Mis comisiones' })).toHaveAttribute('aria-current', 'page');
  });
});
