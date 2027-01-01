import { describe, expect, it, vi } from 'vitest';
import { http, HttpResponse } from 'msw';
import { screen } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ForeignStaffScreen } from '@/routes/ForeignStaffScreen';

vi.mock('@/features/identity/routes', async (importOriginal) => {
  const { createElement } = await import('react');
  const { routes } = await importOriginal();
  const element = createElement('p', null, 'staff list');
  const role = routes.role.map((route) => (route.path === 'personal' ? { ...route, element } : route));
  return { routes: { ...routes, role } };
});

const API = 'http://localhost:8080';

function renderScreen() {
  return renderWithProviders(
    <Routes>
      <Route path="/personal" element={<ForeignStaffScreen role="docente" path="personal" />} />
      <Route path="/no-autorizado" element={<p>not allowed</p>} />
    </Routes>,
    { route: '/personal' },
  );
}

const grantedCodes = (permissionCodes) => http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes }));

describe('ForeignStaffScreen', () => {
  it('given a permission outside the role, when the screen is opened, then it renders', async () => {
    server.use(grantedCodes(['identity.read_staff']));
    renderScreen();

    expect(await screen.findByText('staff list')).toBeInTheDocument();
  });

  it('given no permission for the screen, when it is opened, then it redirects to not authorized', async () => {
    server.use(grantedCodes(['audit.read']));
    renderScreen();

    expect(await screen.findByText('not allowed')).toBeInTheDocument();
    expect(screen.queryByText('staff list')).not.toBeInTheDocument();
  });
});
