import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { myModulesFixture } from '@/test/fixtures/myModules';
import { MiPerfil } from '@/features/identity/pages/MiPerfil';

vi.mock('@react-oauth/google', () => ({ GoogleLogin: () => null }));
vi.mock('@/hooks/useActiveRole', () => ({ useActiveRole: () => ({ roleBase: 'alumno' }) }));

const API = 'http://localhost:8080';

function mockAccess({ billingMode, permissionCodes }) {
  server.use(
    http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture(billingMode))),
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(`${API}/me/sessions`, () => HttpResponse.json([])),
    http.get(`${API}/me/notification-preferences`, () => HttpResponse.json({ preferences: {} })),
    http.get(`${API}/me/avatar`, () => new HttpResponse(null, { status: 404 })),
  );
}

describe('MiPerfil — solapa Facturación', () => {
  it('given billing on and the own-recipient permission, when the profile opens, then the tab shows the billing recipient', async () => {
    mockAccess({ billingMode: 'FULL', permissionCodes: ['billing.read_own_billing_recipient'] });
    const user = userEvent.setup();
    renderWithProviders(<MiPerfil />, { withAuth: true });

    await user.click(await screen.findByRole('tab', { name: 'Facturación' }));

    expect(await screen.findByText('¿A nombre de quién se factura?')).toBeInTheDocument();
  });

  it('given the profile opens, then the subtitle mentions billing data', async () => {
    mockAccess({ billingMode: 'FULL', permissionCodes: ['billing.read_own_billing_recipient'] });
    renderWithProviders(<MiPerfil />, { withAuth: true });

    expect(await screen.findByText('Tus datos personales, de seguridad y de facturación.')).toBeInTheDocument();
  });

  it('given billing off, when the profile opens, then there is no billing tab', async () => {
    mockAccess({ billingMode: 'OFF', permissionCodes: ['billing.read_own_billing_recipient'] });
    renderWithProviders(<MiPerfil />, { withAuth: true });

    await screen.findByRole('tab', { name: 'Mis aceptaciones' });
    await screen.findByRole('tab', { name: 'Mis datos' });
    expect(screen.queryByRole('tab', { name: 'Facturación' })).not.toBeInTheDocument();
  });

  it('given no own-recipient permission, when the profile opens, then there is no billing tab', async () => {
    mockAccess({ billingMode: 'FULL', permissionCodes: [] });
    renderWithProviders(<MiPerfil />, { withAuth: true });

    await screen.findByRole('tab', { name: 'Mis aceptaciones' });
    expect(screen.queryByRole('tab', { name: 'Facturación' })).not.toBeInTheDocument();
  });
});
