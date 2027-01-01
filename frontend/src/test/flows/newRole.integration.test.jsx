import { beforeAll, beforeEach, describe, expect, it } from 'vitest';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { homeScreenHandlers } from '@/test/mocks/homeScreenHandlers';
import { profileFixture } from '@/test/fixtures/profile';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { GoogleOAuthProvider } from '@react-oauth/google';
import { AuthProvider } from '@/context/AuthContext';
import { ThemeProvider } from '@/context/ThemeContext';
import { AppRouter } from '@/routes/AppRouter';

const API = 'http://localhost:8080';

const roleDetail = (code, label, displayOrder) => ({
  code, label, displayOrder, system: false, staff: true, teaches: false,
  admitsPreceptorAssignment: false, assignableAsOwner: false, moneyAccess: 'NONE',
});

function signInAs(roles, permissionCodes) {
  server.use(
    http.get(`${API}/me`, () => HttpResponse.json(profileFixture({ id: 31, nombre: 'Lucía', roles, roleDetails: [roleDetail('LIBRARIAN', 'Bibliotecaria', 8)] }))),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
  );
}

function renderApp(initialPath = '/login') {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <GoogleOAuthProvider clientId="test-client-id">
      <ThemeProvider>
        <QueryClientProvider client={queryClient}>
          <MemoryRouter initialEntries={[initialPath]}>
            <AuthProvider>
              <AppRouter />
            </AuthProvider>
          </MemoryRouter>
        </QueryClientProvider>
      </ThemeProvider>
    </GoogleOAuthProvider>,
  );
}

async function login(user) {
  await user.type(screen.getByPlaceholderText('DNI o email'), 'prueba.login');
  await user.type(screen.getByPlaceholderText('••••••••'), 'Test1234');
  await user.click(screen.getByRole('button', { name: /ingresar/i }));
}

const menuLinks = (href) => [...document.querySelectorAll(`a[href="${href}"]`)];

describe('a role created from the roles screen', { timeout: 60000 }, () => {
  beforeAll(async () => {
    await Promise.all([
      import('@/layouts/StaffLayout'),
      import('@/features/workspace/pages/StaffHome'),
      import('@/features/academic-structure/pages/Classrooms'),
    ]);
  }, 180000);

  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    server.use(...homeScreenHandlers(), http.get(`${API}/classrooms`, () => HttpResponse.json([])));
  });

  it('signs in to its home and sees only the screens of its permissions', async () => {
    const user = userEvent.setup();
    signInAs(['LIBRARIAN'], ['academicstructure.manage_classrooms']);
    renderApp();
    await login(user);

    expect(await screen.findByRole('heading', { name: 'Hola, Lucía' }, { timeout: 30000 })).toBeInTheDocument();
    expect(screen.getAllByText('Bibliotecaria').length).toBeGreaterThan(0);
    await waitFor(() => expect(menuLinks('/aulas').length).toBeGreaterThan(0));
    expect(menuLinks('/personal')).toHaveLength(0);
    expect(menuLinks('/precios')).toHaveLength(0);
  });

  it('opens a screen it has the permission for', async () => {
    const user = userEvent.setup();
    signInAs(['LIBRARIAN'], ['academicstructure.manage_classrooms']);
    renderApp('/aulas');
    await login(user);

    expect(await screen.findByRole('heading', { name: 'Aulas' }, { timeout: 30000 })).toBeInTheDocument();
  });

  it('is denied a screen it has no permission for', async () => {
    const user = userEvent.setup();
    signInAs(['LIBRARIAN'], ['academicstructure.manage_classrooms']);
    renderApp('/precios');
    await login(user);

    expect(await screen.findByText('No autorizado', {}, { timeout: 30000 })).toBeInTheDocument();
  });

  it('can be chosen by a person who also has another role', async () => {
    const user = userEvent.setup();
    signInAs(['DOCENTE', 'LIBRARIAN'], ['academicstructure.manage_classrooms']);
    renderApp();
    await login(user);

    await user.click(await screen.findByRole('radio', { name: /Bibliotecaria/ }, { timeout: 30000 }));
    await user.click(screen.getByRole('button', { name: 'Entrar como Bibliotecaria' }));

    expect(await screen.findByRole('heading', { name: 'Hola, Lucía' }, { timeout: 30000 })).toBeInTheDocument();
    await waitFor(() => expect(menuLinks('/aulas').length).toBeGreaterThan(0));
    expect(within(document.body).queryByText('No autorizado')).not.toBeInTheDocument();
    expect(sessionStorage.getItem('activeRole.tab')).toBe('LIBRARIAN');
  });
});
