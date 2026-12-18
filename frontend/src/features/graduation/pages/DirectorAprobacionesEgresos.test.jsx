import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorAprobacionesEgresos } from '@/features/graduation/pages/DirectorAprobacionesEgresos';

const API = 'http://localhost:8080';

function graduation(overrides = {}) {
  return {
    id: 1,
    programEnrollmentId: 2,
    studentId: 7,
    studentName: 'Martina Acosta',
    programName: 'Profesorado de Educación Inicial',
    status: 'ADMIN_VERIFIED',
    requestedAt: '2026-09-20T10:00:00',
    decidedAt: null,
    rejectionReason: null,
    ...overrides,
  };
}

function serve({ verified = [], requested = [] } = {}) {
  server.use(
    http.get(`${API}/graduation-requests`, ({ request }) => {
      const status = new URL(request.url).searchParams.get('status');
      if (status === 'ADMIN_VERIFIED') return HttpResponse.json(verified);
      if (status === 'REQUESTED') return HttpResponse.json(requested);
      return HttpResponse.json([]);
    }),
  );
}

function renderTray() {
  return renderWithProviders(
    <Routes>
      <Route path="/director/aprobaciones/egresos" element={<DirectorAprobacionesEgresos />} />
    </Routes>,
    { route: '/director/aprobaciones/egresos' },
  );
}

describe('DirectorAprobacionesEgresos', () => {
  it('listsRequestedGraduationsMarkedAsWaitingForDebtVerification', async () => {
    serve({
      verified: [graduation({ id: 1, studentName: 'Martina Acosta' })],
      requested: [graduation({ id: 2, studentName: 'Benjamín Coronel', status: 'REQUESTED' })],
    });

    renderTray();

    expect(await screen.findByText(/Benjamín Coronel/)).toBeInTheDocument();
    expect(screen.getByText(/Martina Acosta/)).toBeInTheDocument();
    expect(screen.getAllByText('Esperando verificación de deuda')).toHaveLength(1);
    expect(screen.getAllByText('Pendiente')).toHaveLength(1);
  });

  it('linksARequestedGraduationToItsDetail', async () => {
    serve({ requested: [graduation({ id: 2, studentName: 'Benjamín Coronel', status: 'REQUESTED' })] });

    renderTray();

    const link = await screen.findByRole('link', { name: /Benjamín Coronel/ });
    expect(link).toHaveAttribute('href', '/director/aprobaciones/egresos/2');
  });
});
