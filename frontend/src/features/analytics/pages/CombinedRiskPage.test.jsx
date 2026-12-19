import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { combinedRiskItem, combinedRiskResponse } from '@/test/fixtures/combinedRisk';
import { CombinedRiskPage } from './CombinedRiskPage';

const API = 'http://localhost:8080';
const URL_RISK = `${API}/analytics/combined-risk`;

function mockRisk({ body = combinedRiskResponse(), status = 200 } = {}) {
  const requests = [];
  server.use(
    http.get(URL_RISK, ({ request }) => {
      requests.push(Object.fromEntries(new URL(request.url).searchParams));
      if (status !== 200) return HttpResponse.json(errorBody(status === 403 ? 'FORBIDDEN' : 'INTERNAL_ERROR'), { status });
      return HttpResponse.json(body);
    }),
  );
  return requests;
}

function renderPage(role = 'director', route = `/${role}/analitica/riesgo-combinado`) {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/analitica/riesgo-combinado" element={<CombinedRiskPage />} />
    </Routes>,
    { route },
  );
}

describe('CombinedRiskPage', () => {
  it.each(['director', 'subdirector'])('listsTheStudentsWithTheirSignalsFor%s', async (role) => {
    mockRisk({ body: combinedRiskResponse({ items: [combinedRiskItem({ signals: ['ATTENDANCE', 'NO_ACTIVITY'] })] }) });
    renderPage(role);

    expect(await screen.findByText('Pérez, Ana')).toBeInTheDocument();
    expect(screen.getByText('Inasistencias')).toBeInTheDocument();
    expect(screen.getByText('Sin actividad en 30 días')).toBeInTheDocument();
  });

  it('warnsThatOverdueDebtIsNotCountedWhenBillingIsOff', async () => {
    mockRisk();
    renderPage();

    expect(await screen.findByText(/las cuotas vencidas no se tienen en cuenta/i)).toBeInTheDocument();
  });

  it('hidesTheBillingNoticeWhenOverdueDebtIsEvaluated', async () => {
    mockRisk({ body: combinedRiskResponse({ overdueSignalEvaluated: true, items: [combinedRiskItem({ signals: ['ATTENDANCE', 'OVERDUE_DEBT'] })] }) });
    renderPage();

    expect(await screen.findByText('Cuotas vencidas')).toBeInTheDocument();
    expect(screen.queryByText(/no se tienen en cuenta/i)).not.toBeInTheDocument();
  });

  it('showsTheDataNotes', async () => {
    mockRisk({ body: combinedRiskResponse({ includesImportedData: true, insufficientData: true }) });
    renderPage();

    expect(await screen.findByText(/importados del legajo anterior/i)).toBeInTheDocument();
    expect(screen.getByText(/pocos alumnos/i)).toBeInTheDocument();
  });

  it('showsTheEmptyStateWhenNobodyHasTwoSignals', async () => {
    mockRisk({ body: combinedRiskResponse({ items: [] }) });
    renderPage();

    expect(await screen.findByText('Ningún alumno con dos o más señales')).toBeInTheDocument();
  });

  it('sendsTheProgramAndPageFromTheUrl', async () => {
    const requests = mockRisk();
    renderPage('director', '/director/analitica/riesgo-combinado?programId=7&page=2');

    await waitFor(() => expect(requests.length).toBeGreaterThan(0));
    expect(requests[0]).toMatchObject({ programId: '7', page: '1', size: '20' });
  });

  it('showsAnErrorWithRetryWhenTheLoadFails', async () => {
    mockRisk({ status: 500 });
    renderPage();

    expect(await screen.findByText('No pudimos cargar el listado')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('showsAForbiddenMessageOn403', async () => {
    mockRisk({ status: 403 });
    renderPage();

    expect(await screen.findByText('No tenés permiso para ver esta pantalla')).toBeInTheDocument();
  });

  it('hasNoAccessibilityViolations', async () => {
    mockRisk();
    const { container } = renderPage();
    await screen.findByText('Pérez, Ana');

    expect(await axe(container)).toHaveNoViolations();
  });
});
