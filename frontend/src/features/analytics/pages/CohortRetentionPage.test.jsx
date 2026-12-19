import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { axe } from '@/test/axe';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { cohortRetentionItem } from '@/test/fixtures/cohortRetention';
import { CohortRetentionPage } from './CohortRetentionPage';

const API = 'http://localhost:8080';
const URL_RETENTION = `${API}/analytics/cohort-retention`;

function mockRetention({ cohorts = [cohortRetentionItem()], status = 200 } = {}) {
  const requests = [];
  server.use(
    http.get(URL_RETENTION, ({ request }) => {
      requests.push(Object.fromEntries(new URL(request.url).searchParams));
      if (status !== 200) return HttpResponse.json(errorBody(status === 403 ? 'FORBIDDEN' : 'INTERNAL_ERROR'), { status });
      return HttpResponse.json({ cohorts });
    }),
  );
  return requests;
}

function renderPage(role = 'director', route = `/${role}/analitica/retencion-por-cohorte`) {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/analitica/retencion-por-cohorte" element={<CohortRetentionPage />} />
    </Routes>,
    { route },
  );
}

describe('CohortRetentionPage', () => {
  it.each(['director', 'administrativo'])('showsTheTotalsForThe%sRole', async (role) => {
    mockRetention({ cohorts: [cohortRetentionItem({ enrolled: 40, droppedOut: 4, graduated: 10 })] });
    renderPage(role);

    expect(await screen.findByText('90 %')).toBeInTheDocument();
    expect(screen.getByText('Desertaron')).toBeInTheDocument();
    expect(screen.getByText('Egresaron', { selector: 'div' })).toBeInTheDocument();
  });

  it('flagsTheCohortsWithImportedDataOrTooFewStudents', async () => {
    mockRetention({ cohorts: [
      cohortRetentionItem({ cohortCode: '2024-1C', includesImportedData: true }),
      cohortRetentionItem({ cohortId: 32, cohortCode: '2026-1C', enrolled: 4, insufficientData: true }),
    ] });
    renderPage();

    expect(await screen.findByText('Incluyen alumnos importados del legajo anterior: 2024-1C.')).toBeInTheDocument();
    expect(screen.getByText('Con pocos alumnos, sus tasas no son confiables: 2026-1C.')).toBeInTheDocument();
  });

  it('showsNoDataNotesWhenNoCohortIsFlagged', async () => {
    mockRetention();
    renderPage();

    expect(await screen.findByText('Desertaron')).toBeInTheDocument();
    expect(screen.queryByText(/importados del legajo anterior/)).not.toBeInTheDocument();
  });

  it('offersTheTableViewOfEachChart', async () => {
    mockRetention({ cohorts: [cohortRetentionItem({ graduated: 5, averageMonthsToGraduation: 34.5 })] });
    renderPage();

    expect(await screen.findAllByRole('button', { name: 'Ver como tabla' })).toHaveLength(3);
  });

  it('showsTheAverageTimeToGraduation', async () => {
    mockRetention({ cohorts: [cohortRetentionItem({ graduated: 5, averageMonthsToGraduation: 34.5 })] });
    renderPage();

    expect(await screen.findByText('34,5 meses')).toBeInTheDocument();
  });

  it('explainsThatThereAreNoGraduatesYet', async () => {
    mockRetention();
    renderPage();

    expect(await screen.findByText('Todavía no hay egresados')).toBeInTheDocument();
  });

  it('filtersByProgramThroughTheUrl', async () => {
    const requests = mockRetention();
    renderPage('director', '/director/analitica/retencion-por-cohorte?programId=7');

    await waitFor(() => expect(requests).toContainEqual({ programId: '7' }));
  });

  it('explainsAnEmptyListWithoutCohorts', async () => {
    mockRetention({ cohorts: [] });
    renderPage();

    expect(await screen.findAllByText('Todavía no hay cohortes con alumnos')).not.toHaveLength(0);
  });

  it('showsTheForbiddenStateWithoutPermission', async () => {
    mockRetention({ status: 403 });
    renderPage();

    expect(await screen.findByText('No tenés permiso para ver esta pantalla')).toBeInTheDocument();
  });

  it('retriesAfterALoadError', async () => {
    mockRetention({ status: 500 });
    renderPage();

    const retry = await screen.findByRole('button', { name: 'Reintentar' });
    mockRetention();
    await userEvent.click(retry);

    expect(await screen.findByText('87,5 %')).toBeInTheDocument();
  });

  it('hasNoAccessibilityViolations', async () => {
    mockRetention();
    const { container } = renderPage();

    await screen.findByText('87,5 %');
    expect(await axe(container)).toHaveNoViolations();
  });
});
