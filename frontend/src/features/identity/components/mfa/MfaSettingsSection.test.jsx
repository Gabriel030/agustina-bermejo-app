import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { MfaSettingsSection } from '@/features/identity/components/mfa/MfaSettingsSection';

vi.mock('qrcode', () => ({ default: { toDataURL: vi.fn().mockResolvedValue('data:image/png;base64,AAAA') }, toDataURL: vi.fn().mockResolvedValue('data:image/png;base64,AAAA') }));

const API = 'http://localhost:8080';
const status = (overrides) => ({ available: true, required: false, enabled: false, remainingRecoveryCodes: 0, totalRecoveryCodes: 0, ...overrides });

describe('MfaSettingsSection', () => {
  it('shows the state and lets a person start enabling it', async () => {
    server.use(http.get(`${API}/me/mfa`, () => HttpResponse.json(status())));
    renderWithProviders(<MfaSettingsSection />);
    expect(await screen.findByText('desactivada')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Activar verificación en dos pasos' }));
    expect(screen.getByLabelText('Contraseña actual')).toBeInTheDocument();
  });

  it('shows remaining recovery codes when enabled', async () => {
    server.use(http.get(`${API}/me/mfa`, () => HttpResponse.json(status({ enabled: true, remainingRecoveryCodes: 8, totalRecoveryCodes: 10 }))));
    renderWithProviders(<MfaSettingsSection />);
    expect(await screen.findByText(/Te quedan 8 de 10 códigos/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Desactivar' })).toBeInTheDocument();
  });

  it('hides disabling when the role requires it', async () => {
    server.use(http.get(`${API}/me/mfa`, () => HttpResponse.json(status({ enabled: true, required: true, remainingRecoveryCodes: 10, totalRecoveryCodes: 10 }))));
    renderWithProviders(<MfaSettingsSection />);
    expect(await screen.findByText(/obligatoria para tu rol/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Desactivar' })).not.toBeInTheDocument();
  });

  it('explains when it is not available in the installation', async () => {
    server.use(http.get(`${API}/me/mfa`, () => HttpResponse.json(status({ available: false }))));
    renderWithProviders(<MfaSettingsSection />);
    await waitFor(() => expect(screen.getByText(/no está disponible en esta instalación/)).toBeInTheDocument());
  });
});
