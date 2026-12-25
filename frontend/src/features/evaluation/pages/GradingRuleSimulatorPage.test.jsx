import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { GradingRuleSimulatorPage } from './GradingRuleSimulatorPage';

const API = 'http://localhost:8080';
const SIMULATION_PATH = `${API}/grading-rule-sets/simulations`;

function missingLabelsOf(body) {
  const exams = body.examGrades.map((grade, index) => (grade === null ? `Parcial ${index + 1}` : null));
  const courseworks = body.courseworkGrades.map((grade, index) => (grade === null ? `Trabajo práctico ${index + 1}` : null));
  return [...exams, ...courseworks].filter(Boolean);
}

function simulationFor(body) {
  const missing = missingLabelsOf(body);
  if (missing.length > 0) return { missing, outcome: 'IN_PROGRESS', pending: true };
  const condition = body.overdueDebt || !body.documentsComplete ? 'PROMOTION_CONDITIONAL' : 'PROMOTES';
  return {
    missing: [],
    outcome: 'PROMOTES',
    pending: false,
    condition,
    finalGrade: 7.5,
    appliedRuleName: 'Promociona con todos los parciales',
  };
}

function mockSimulation() {
  server.use(
    http.post(SIMULATION_PATH, async ({ request }) => HttpResponse.json(simulationFor(await request.json()))),
  );
}

function resultCard() {
  return screen.getByRole('heading', { name: 'Resultado' }).parentElement;
}

function findResultText(text) {
  return within(resultCard()).findByText(text);
}

async function clearGrade(user, label) {
  await user.clear(screen.getByLabelText(label));
}

describe('GradingRuleSimulatorPage', () => {
  it('givenSampleGrades_whenSimulated_thenShowsPromotesWithFinalGradeAndAppliedRule', async () => {
    mockSimulation();
    renderWithProviders(<GradingRuleSimulatorPage />);

    expect(await findResultText('Promociona')).toBeInTheDocument();
    expect(within(resultCard()).getByText('7,50')).toBeInTheDocument();
    expect(within(resultCard()).getByText('Promociona con todos los parciales')).toBeInTheDocument();
    expect(screen.getByRole('listitem', { current: true })).toHaveTextContent('Promociona con todos los parciales');
  });

  it('givenMissingExamGrade_whenResultIsPending_thenFocusesMissingFieldFromLink', async () => {
    mockSimulation();
    const user = userEvent.setup();
    renderWithProviders(<GradingRuleSimulatorPage />);
    await findResultText('Promociona');

    await clearGrade(user, 'Parcial 2');

    await user.click(await within(resultCard()).findByRole('button', { name: 'Parcial 2' }));
    expect(screen.getByLabelText('Parcial 2')).toHaveFocus();
  });

  it('givenSimulationFails_whenRetrying_thenShowsResultAgain', async () => {
    let calls = 0;
    server.use(
      http.post(SIMULATION_PATH, async ({ request }) => {
        calls += 1;
        if (calls === 1) return HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: true }, { status: 500 });
        return HttpResponse.json(simulationFor(await request.json()));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<GradingRuleSimulatorPage />);

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos calcular el resultado');
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await findResultText('Promociona')).toBeInTheDocument();
  });

  it('givenOverdueDebt_whenSwitchedOn_thenShowsConditionalPromotion', async () => {
    mockSimulation();
    const user = userEvent.setup();
    renderWithProviders(<GradingRuleSimulatorPage />);
    await findResultText('Promociona');

    await user.click(screen.getByRole('switch', { name: /Tiene deuda vencida/ }));

    expect(await findResultText('Promoción condicionada')).toBeInTheDocument();
    expect(within(resultCard()).getByText(/queda condicionada/)).toBeInTheDocument();
  });

  it('givenAllGradesCleared_whenPageIsShown_thenAsksToLoadSampleGrades', async () => {
    mockSimulation();
    const user = userEvent.setup();
    renderWithProviders(<GradingRuleSimulatorPage />);
    await findResultText('Promociona');

    await clearGrade(user, 'Parcial 1');
    await clearGrade(user, 'Parcial 2');
    await clearGrade(user, 'Trabajo práctico 1');

    expect(await within(resultCard()).findByText('Cargá las notas de ejemplo')).toBeInTheDocument();
  });

  it('givenSimulationInFlight_whenPageIsShown_thenResultIsBusyUntilItResolves', async () => {
    let release;
    const gate = new Promise((resolve) => {
      release = resolve;
    });
    server.use(
      http.post(SIMULATION_PATH, async ({ request }) => {
        await gate;
        return HttpResponse.json(simulationFor(await request.json()));
      }),
    );
    renderWithProviders(<GradingRuleSimulatorPage />);

    expect(await within(resultCard()).findByText('Calculando…')).toBeInTheDocument();
    expect(resultCard()).toHaveAttribute('aria-busy', 'true');

    release();

    expect(await findResultText('Promociona')).toBeInTheDocument();
    expect(resultCard()).toHaveAttribute('aria-busy', 'false');
  });

  it('givenWithoutFinal_whenToggled_thenRulesListShowsApprovalRules', async () => {
    mockSimulation();
    const user = userEvent.setup();
    renderWithProviders(<GradingRuleSimulatorPage />);
    await findResultText('Promociona');

    await user.click(screen.getByRole('radio', { name: 'Sin final' }));

    expect(await screen.findByText('Aprueba por promedio total')).toBeInTheDocument();
    expect(screen.queryByText('Regular, va a final')).not.toBeInTheDocument();
  });

  it('givenUserWithoutEvaluationAccess_whenSimulationIsForbidden_thenShowsNoAccessMessage', async () => {
    server.use(http.post(SIMULATION_PATH, () => HttpResponse.json({ code: 'FORBIDDEN', retryable: false }, { status: 403 })));
    renderWithProviders(<GradingRuleSimulatorPage />);

    expect(await within(resultCard()).findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });
});
