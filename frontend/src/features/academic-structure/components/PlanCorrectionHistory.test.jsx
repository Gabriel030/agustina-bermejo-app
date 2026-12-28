import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PlanCorrectionHistory } from './PlanCorrectionHistory';

const API = 'http://localhost:8080';

describe('PlanCorrectionHistory', () => {
  it('givenCorrections_whenLoaded_thenListsDateActorTypeStudentsAndReason', async () => {
    server.use(
      http.get(`${API}/curriculum-plans/3/corrections`, () =>
        HttpResponse.json([
          {
            id: 1, planId: 3, type: 'REMOVE_PREREQUISITE', actorPersonId: 1, actorName: 'Dirección', reason: 'Estaba duplicada', hardens: false,
            canNowEnrollCount: 5, nowFailingCount: 0, graduationBrokenCount: 0, createdAt: '2026-11-12T10:00:00Z',
          },
        ]),
      ),
    );
    renderWithProviders(<PlanCorrectionHistory planId={3} />);

    expect(await screen.findByText('Quitó una correlativa')).toBeInTheDocument();
    expect(screen.getByText('12/11/2026')).toBeInTheDocument();
    expect(screen.getByText('Dirección')).toBeInTheDocument();
    expect(screen.getByText('5 pasan a poder anotarse')).toBeInTheDocument();
    expect(screen.getByText('Estaba duplicada')).toBeInTheDocument();
  });

  it('givenNoCorrections_whenLoaded_thenShowsEmptyState', async () => {
    server.use(http.get(`${API}/curriculum-plans/3/corrections`, () => HttpResponse.json([])));
    renderWithProviders(<PlanCorrectionHistory planId={3} />);

    expect(await screen.findByText('Este plan no tiene correcciones')).toBeInTheDocument();
  });
});
