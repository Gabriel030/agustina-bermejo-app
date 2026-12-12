import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { EvaluationDatesSection } from '@/features/evaluation/components/EvaluationDatesSection';

const API = 'http://localhost:8080';

function renderSection(handler) {
  server.use(http.get(`${API}/me/section-enrollments/7/evaluation-dates`, handler));
  return renderWithProviders(<EvaluationDatesSection sectionEnrollmentId="7" />);
}

describe('EvaluationDatesSection', () => {
  it('showsTheUnpublishedMessageWithoutAnyDate', async () => {
    renderSection(() => HttpResponse.json({ published: false, dates: [] }));
    expect(await screen.findByText('Las fechas todavía no están publicadas.')).toBeInTheDocument();
  });

  it('listsEachEvaluationWithItsStateAsText', async () => {
    renderSection(() =>
      HttpResponse.json({
        published: true,
        dates: [
          { kind: 'EXAM', sequence: 1, label: 'Parcial 1', date: '2000-03-26' },
          { kind: 'EXAM', sequence: 2, label: 'Parcial 2', date: null },
          { kind: 'FINAL', sequence: 1, label: 'Final · primer llamado', date: '2999-07-02' },
        ],
      }),
    );
    expect(await screen.findByText('Parcial 1')).toBeInTheDocument();
    expect(screen.getByText('Realizada')).toBeInTheDocument();
    expect(screen.getByText('Fecha a confirmar')).toBeInTheDocument();
    expect(screen.getByText(/^Próxima · en \d+ días$/)).toBeInTheDocument();
    expect(screen.getByText(/Los finales se confirman/)).toBeInTheDocument();
  });

  it('offersToRetryWhenTheRequestFails', async () => {
    renderSection(() => new HttpResponse(null, { status: 500 }));
    expect(await screen.findByRole('button', { name: /reintentar/i })).toBeInTheDocument();
  });
});
