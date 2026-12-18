import { describe, expect, it } from 'vitest';
import { Route, Routes } from 'react-router-dom';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { BillingRunsPage } from './BillingRunsPage';
import { BillingRunDetailPage } from './BillingRunDetailPage';
import { failingNight, heldAccountItem, night } from './billingRunFixtures';
import { STEP_LABELS } from './nightlyRunLabels';

const API = 'http://localhost:8080';

const BACKEND_STEP_CODES = [
  'ACCOUNT_CONSISTENCY',
  'GATEWAY_SYNC',
  'ANNUAL_UPFRONT_EXPIRY',
  'ADVANCE_ENROLLMENT_FEE_EXPIRY',
  'OVERDUE_DETECTION',
  'LATE_FEE_ACCRUAL',
  'LATE_FEE_WITHDRAWAL_CORRECTION',
  'COLLECTIONS_SNAPSHOT',
  'ENROLLMENT_BILLING_COMPLIANCE',
  'TERM_END_WITHDRAWAL',
  'ACCOUNT_CREDIT_ALLOCATION',
  'COLLECTION_REMINDER_PLANNING',
];

function useRuns(runs) {
  server.use(
    http.get(`${API}/billing-runs`, () => HttpResponse.json(runs)),
    http.get(`${API}/billing-runs/:nightlyRunId/steps/:step/items`, () => HttpResponse.json([])),
  );
}

function renderRunAt(route) {
  return renderWithProviders(
    <Routes>
      <Route path="corridas-de-facturacion" element={<BillingRunsPage />} />
      <Route path="corridas-de-facturacion/:nightlyRunId" element={<BillingRunDetailPage />} />
    </Routes>,
    { route },
  );
}

describe('BillingRunDetailPage', () => {
  it('shows a failing step in red with its reason', async () => {
    useRuns([night(), failingNight]);
    server.use(http.get(`${API}/billing-runs/11/steps/ACCOUNT_CONSISTENCY/items`, () => HttpResponse.json([heldAccountItem])));
    renderRunAt('/corridas-de-facturacion/11');

    const row = (await screen.findByText('Consistencia de cuentas')).closest('tr');
    expect(within(row).getAllByRole('cell')[5].firstChild).toHaveClass('text-danger');
    expect(await within(row).findByText(/La cuenta del alumno no cierra/)).toHaveClass('text-danger');
  });

  it('shows the run facts in labelled fields', async () => {
    useRuns([failingNight]);
    renderRunAt('/corridas-de-facturacion/11');

    expect(await screen.findByText('Fecha')).toBeInTheDocument();
    expect(screen.getByText('27/10/2026 · 03:00 h')).toBeInTheDocument();
    expect(screen.getByText('Tipo')).toBeInTheDocument();
    expect(screen.getByText('Duración')).toBeInTheDocument();
  });

  it('pages the skipped and failed items of a step by 10', async () => {
    useRuns([failingNight]);
    const items = Array.from({ length: 30 }, (_, index) => ({ ...heldAccountItem, id: 1000 + index, subjectId: index + 1 }));
    server.use(http.get(`${API}/billing-runs/11/steps/ACCOUNT_CONSISTENCY/items`, () => HttpResponse.json(items)));
    const user = userEvent.setup();
    renderRunAt('/corridas-de-facturacion/11');

    await user.click((await screen.findAllByRole('button', { name: 'Ver omitidos y con error' }))[0]);

    expect(await screen.findByText('Mostrando 1–10 de 30')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));
    expect(await screen.findByText('Mostrando 11–20 de 30')).toBeInTheDocument();
  });

  it('labels the annual upfront expiry step and its failed requests', async () => {
    useRuns([failingNight]);
    server.use(
      http.get(`${API}/billing-runs/11/steps/ANNUAL_UPFRONT_EXPIRY/items`, () =>
        HttpResponse.json([{ ...heldAccountItem, id: 92, subjectType: 'ANNUAL_UPFRONT_REQUEST', subjectId: 9, decisionCode: '', errorCode: 'ANNUAL_UPFRONT_EXPIRY_FAILED' }]),
      ),
    );
    const user = userEvent.setup();
    renderRunAt('/corridas-de-facturacion/11');

    expect(await screen.findByText('Vencimiento de pagos anuales')).toBeInTheDocument();
    await user.click((await screen.findAllByRole('button', { name: 'Ver omitidos y con error' }))[2]);

    expect(await screen.findByText('Pedido de pago anual #9')).toBeInTheDocument();
  });

  it('explains a not applicable step with its reason', async () => {
    useRuns([failingNight]);
    renderRunAt('/corridas-de-facturacion/11');

    expect(await screen.findByText('No aplica: pasarela desactivada')).toBeInTheDocument();
  });

  it('lists skipped and failed items with the held account flag and without technical codes', async () => {
    useRuns([failingNight]);
    server.use(
      http.get(`${API}/billing-runs/11/steps/ACCOUNT_CONSISTENCY/items`, () =>
        HttpResponse.json([heldAccountItem, { ...heldAccountItem, id: 91, status: 'SKIPPED', subjectType: 'INVOICE', subjectId: 5, decisionCode: 'OTHER_CODE', message: 'Otra cosa' }]),
      ),
    );
    const user = userEvent.setup();
    renderRunAt('/corridas-de-facturacion/11');

    await user.click((await screen.findAllByRole('button', { name: 'Ver omitidos y con error' }))[0]);

    expect(await screen.findByText('Cuenta retenida')).toBeInTheDocument();
    expect(screen.getByText('Cuenta corriente #77')).toBeInTheDocument();
    expect(screen.getByText('Omitido')).toBeInTheDocument();
    expect(screen.queryByText('INCONSISTENT_ACCOUNT')).not.toBeInTheDocument();
    expect(screen.queryByText('OTHER_CODE')).not.toBeInTheDocument();
  });

  it('translates every step code of the backend into Spanish', async () => {
    const steps = BACKEND_STEP_CODES.map((code, index) => ({ ...failingNight.steps[0], id: 700 + index, step: code, status: 'COMPLETED', failed: 0 }));
    useRuns([{ ...night({ id: 12 }), steps }]);
    const user = userEvent.setup();
    renderRunAt('/corridas-de-facturacion/12');

    await screen.findByText('Mostrando 1–10 de 12');
    for (const code of BACKEND_STEP_CODES) {
      expect(screen.queryByText(code)).not.toBeInTheDocument();
    }
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(await screen.findByText(STEP_LABELS.COLLECTION_REMINDER_PLANNING)).toBeInTheDocument();
    expect(screen.queryByText('COLLECTION_REMINDER_PLANNING')).not.toBeInTheDocument();
  });

  it('shows a not found state when the run does not exist', async () => {
    useRuns([night()]);
    renderRunAt('/corridas-de-facturacion/999');

    expect(await screen.findByText('No encontramos esa corrida')).toBeInTheDocument();
  });
});
