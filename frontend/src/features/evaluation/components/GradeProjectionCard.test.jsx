import { describe, expect, it } from 'vitest';
import { screen, waitForElementToBeRemoved } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { GradeProjectionCard } from '@/features/evaluation/components/GradeProjectionCard';

const URL = 'http://localhost:8080/me/section-enrollments/7/grade-projection';

const requirement = (kind, sequence, minimumScore) => ({ kind, sequence, minimumScore });
const goal = (kind, requirements, blockedBy) => ({ kind, reachable: !blockedBy, requirements, blockedBy: blockedBy ?? [] });

function renderCard(body) {
  server.use(http.get(URL, () => HttpResponse.json({ state: 'PROJECTED', hasFinal: true, courseworkCount: 1, goals: [], ...body })));
  return renderWithProviders(<GradeProjectionCard sectionEnrollmentId="7" />);
}

const FIRST_EXAM = [{ kind: 'EXAM', sequence: 1 }];

describe('GradeProjectionCard', () => {
  it('showsTheMinimumToPromoteAndToStayRegular', async () => {
    renderCard({
      goals: [
        goal('PROMOTION', [requirement('EXAM', 2, 7), requirement('TP', 1, 4)]),
        goal('REGULARITY', [requirement('EXAM', 2, 4.5)]),
      ],
    });

    expect(await screen.findByRole('heading', { name: 'Para promocionar' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Para quedar regular (vas a final)' })).toBeInTheDocument();
    expect(screen.getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Al menos 7 en el Parcial 2',
      'Al menos 4 en el Trabajo práctico',
      'Al menos 4,5 en el Parcial 2',
    ]);
  });

  it('showsTheApprovalGoalWhenThereIsNoFinalAndNumbersSeveralCourseworks', async () => {
    renderCard({ hasFinal: false, courseworkCount: 2, goals: [goal('APPROVAL', [requirement('TP', 2, 6)])] });

    expect(await screen.findByRole('heading', { name: 'Para aprobar (sin final)' })).toBeInTheDocument();
    expect(screen.getByRole('listitem')).toHaveTextContent('Al menos 6 en el Trabajo práctico 2');
  });

  it('warnsThatPromotionIsLostAndKeepsTheRegularGoal', async () => {
    renderCard({ goals: [goal('PROMOTION', [], FIRST_EXAM), goal('REGULARITY', [requirement('EXAM', 2, 4)])] });

    expect(await screen.findByText('Con la nota del Parcial 1 ya no llegás a promocionar.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Para quedar regular (vas a final)' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Para promocionar' })).not.toBeInTheDocument();
  });

  it('saysTheCourseworkCanNoLongerBePassed', async () => {
    renderCard({ goals: [goal('PROMOTION', [], FIRST_EXAM), goal('REGULARITY', [], FIRST_EXAM)] });

    expect(
      await screen.findByText('Con la nota del Parcial 1 ya no llegás a aprobar la cursada sin recuperarlo.'),
    ).toBeInTheDocument();
    expect(screen.queryByRole('listitem')).not.toBeInTheDocument();
    expect(screen.queryByText(/ya no llegás a promocionar/)).not.toBeInTheDocument();
  });

  it('explainsWhenItCannotBeCalculated', async () => {
    renderCard({ state: 'NO_DATA' });

    expect(await screen.findByText('Todavía no se puede calcular')).toBeInTheDocument();
    expect(screen.queryByText(/Orientación según las reglas/)).not.toBeInTheDocument();
  });

  it('disappearsWhenThereIsNothingPendingToProject', async () => {
    renderCard({ state: 'NOT_APPLICABLE' });

    await waitForElementToBeRemoved(() => screen.queryByRole('region', { name: 'Cómo voy' }));
  });

  it('offersARetryAfterAFailure', async () => {
    server.use(http.get(URL, () => new HttpResponse(null, { status: 500 })));
    const user = userEvent.setup();
    renderWithProviders(<GradeProjectionCard sectionEnrollmentId="7" />);

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos calcular cómo vas.');
    server.use(http.get(URL, () => HttpResponse.json({ state: 'NO_DATA', hasFinal: false, courseworkCount: 0, goals: [] })));
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Todavía no se puede calcular')).toBeInTheDocument();
  });
});
