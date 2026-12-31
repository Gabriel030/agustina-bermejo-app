import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { createdChargeResponse } from '@/test/fixtures/createdCharge';
import { AdHocChargePage } from './AdHocChargePage';

const API = 'http://localhost:8080';

function stub({ mode = 'FULL', invoices = [] } = {}) {
  const requests = [];
  server.use(
    http.get(`${API}/me/modules`, () => HttpResponse.json({
      billing: { mode },
      fiscalInvoicing: { enabled: false },
      analytics: { enabled: false },
      paymentMethods: [],
      billingNotifications: { enabled: false },
      externalBilling: { enabled: false },
      crm: { enabled: false },
      chat: { enabled: false },
    })),
    http.get(`${API}/students/:id`, () => new HttpResponse(null, { status: 404 })),
    http.get(`${API}/students/:id/billing-overview`, () =>
      HttpResponse.json([{ enrollmentType: 'PROGRAM', enrollmentId: 9, productId: 3, productName: 'Enfermería', invoices }])),
    http.post(`${API}/program-enrollments/9/invoices/ad-hoc`, async ({ request }) => {
      requests.push({ body: await request.json(), key: request.headers.get('Idempotency-Key') });
      return HttpResponse.json(createdChargeResponse(), { status: 201 });
    }),
  );
  return requests;
}

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="facturacion/alumnos/:studentId/nuevo-cargo" element={<AdHocChargePage />} />
      <Route path="*" element={<p>Cuenta</p>} />
    </Routes>,
    { route: '/facturacion/alumnos/4/nuevo-cargo' },
  );
}

describe('AdHocChargePage', () => {
  it('asksForDescriptionAmountAndDueDateBeforeCreating', async () => {
    const requests = stub();
    renderPage();

    await userEvent.click(await screen.findByRole('button', { name: 'Crear cargo' }));

    expect(screen.getByText('Escribí una descripción: el alumno la ve en su cuenta.')).toBeInTheDocument();
    expect(screen.getByText('Indicá cuándo vence.')).toBeInTheDocument();
    expect(requests).toHaveLength(0);
  });

  it('createsTheChargeWithAnIdempotencyKeyAndGoesBackToTheAccount', async () => {
    const user = userEvent.setup();
    const requests = stub();
    renderPage();

    await user.type(await screen.findByLabelText('Descripción'), 'Duplicado de libreta');
    await user.type(screen.getByLabelText('Importe'), '8500');
    await user.type(screen.getByLabelText('Vence'), '20/01/2027');
    await user.tab();
    await user.click(screen.getByRole('button', { name: /Crear cargo de/ }));

    expect(await screen.findByText('Cuenta')).toBeInTheDocument();
    expect(requests[0].body).toEqual({
      feeType: 'ADMINISTRATIVE_FEE',
      amount: { amount: expect.anything(), currency: 'ARS' },
      dueDate: '2027-01-20',
      description: 'Duplicado de libreta',
    });
    expect(Number(requests[0].body.amount.amount)).toBe(8500);
    expect(requests[0].key).toBeTruthy();
  });

  it('disablesTheExamFeeWhileThereIsOverdueDebt', async () => {
    stub({ invoices: [{ id: 1, paymentStatus: 'OVERDUE', outstandingAmount: { amount: '10.00', currency: 'ARS' } }] });
    renderPage();

    await waitFor(() => expect(screen.getByRole('option', { name: 'Derecho a examen' })).toBeDisabled());
  });

  it('isNotAvailableWithoutFullBilling', async () => {
    stub({ mode: 'MIRROR' });
    renderPage();

    expect(await screen.findByText('Los cargos sueltos se crean solo con la facturación completa.')).toBeInTheDocument();
  });
});
