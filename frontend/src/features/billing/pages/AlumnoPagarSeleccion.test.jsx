import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AlumnoPagar } from '@/features/billing/pages/AlumnoPagar';

const API = 'http://localhost:8080';

const bankConfig = { bankAlias: 'isab.pagos', bankCbu: '0070123430004567890123', accountHolder: 'Instituto' };

function renderSelection(breakdown, config = { ...bankConfig, mpEnabled: true }) {
  server.use(
    http.get(`${API}/me/invoices/61/price-breakdown`, () => HttpResponse.json(breakdown)),
    http.get(`${API}/payment-config`, () =>
      HttpResponse.json(config),
    ),
  );
  return renderWithProviders(
    <Routes>
      <Route path="/alumno/pagos/:invoiceId/:paymentStep" element={<AlumnoPagar />} />
      <Route path="/alumno/pagos/:invoiceId/online" element={<p>online page</p>} />
    </Routes>,
    { route: '/alumno/pagos/61/seleccion' },
  );
}

const baseBreakdown = {
  invoiceId: 61,
  feeType: 'MONTHLY_INSTALLMENT',
  period: '2026-09',
  baseAmount: { amount: '48000.00', currency: 'ARS' },
  adjustments: [{ type: 'SCHOLARSHIP', amount: { amount: '-24000.00', currency: 'ARS' }, humanLabel: 'Beca 50%' }],
  amountDue: { amount: '24000.00', currency: 'ARS' },
  paymentsApplied: [],
  remainingBalance: { amount: '24000.00', currency: 'ARS' },
  status: 'PENDING',
};

describe('AlumnoPagarSeleccion', () => {
  it('shows which installment and amount the student is about to pay, with its scholarship', async () => {
    renderSelection(baseBreakdown);

    expect(await screen.findByText('Cuota mensual · sep 2026')).toBeInTheDocument();
    expect(screen.getByText('Beca')).toBeInTheDocument();
    expect(screen.getByText('− $ 24.000')).toBeInTheDocument();
    expect(screen.getByText('Transferencia bancaria')).toBeInTheDocument();
  });

  it('does not offer payment methods for an installment that is already paid', async () => {
    renderSelection({ ...baseBreakdown, status: 'PAID', remainingBalance: { amount: '0.00', currency: 'ARS' } });

    expect(await screen.findByText('Esta cuota ya está saldada. No tenés que pagar nada más.')).toBeInTheDocument();
    expect(screen.queryByText('Transferencia bancaria')).not.toBeInTheDocument();
  });

  it('shows the card option disabled with a coming soon badge while the gateway is off', async () => {
    renderSelection(baseBreakdown, { ...bankConfig, mpEnabled: false });

    expect(await screen.findByText('Tarjeta, con Mercado Pago')).toBeInTheDocument();
    expect(screen.getByText('Próximamente')).toBeInTheDocument();
    expect(screen.getByText(/todavía no está disponible/i)).toBeInTheDocument();
    expect(screen.getByText('Transferencia bancaria')).toBeInTheDocument();
  });

  it('does not navigate when the disabled card option is clicked', async () => {
    renderSelection(baseBreakdown, { ...bankConfig, mpEnabled: false });

    const card = await screen.findByRole('radio', { name: /tarjeta, con mercado pago/i });
    await userEvent.click(card);

    expect(card).toBeDisabled();
    expect(card).not.toBeChecked();
  });

  it('navigates to the online payment when the gateway is enabled', async () => {
    renderSelection(baseBreakdown);

    await userEvent.click(await screen.findByRole('radio', { name: /tarjeta, con mercado pago/i }));
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('online page')).toBeInTheDocument();
  });

  it('explains that no payment means are available when bank data is missing', async () => {
    renderSelection(baseBreakdown, { mpEnabled: false });

    expect(await screen.findByText('No hay medios de pago disponibles')).toBeInTheDocument();
    expect(screen.queryByRole('radio')).not.toBeInTheDocument();
  });
});

describe('AlumnoPagarSeleccion — load failure', () => {
  function renderPage() {
    return renderWithProviders(
      <Routes>
        <Route path="/alumno/pagos/:invoiceId/:paymentStep" element={<AlumnoPagar />} />
      </Routes>,
      { route: '/alumno/pagos/61/seleccion' },
    );
  }

  it('shows the error state when the installment fails to load and reloads it on retry', async () => {
    server.use(
      http.get(`${API}/me/invoices/61/price-breakdown`, () => new HttpResponse(null, { status: 500 })),
      http.get(`${API}/payment-config`, () => HttpResponse.json({ ...bankConfig, mpEnabled: true })),
    );
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar la cuota');
    server.use(http.get(`${API}/me/invoices/61/price-breakdown`, () => HttpResponse.json(baseBreakdown)));
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Cuota mensual · sep 2026')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('shows the error state when the payment methods fail to load and reloads them on retry', async () => {
    server.use(
      http.get(`${API}/me/invoices/61/price-breakdown`, () => HttpResponse.json(baseBreakdown)),
      http.get(`${API}/payment-config`, () => new HttpResponse(null, { status: 500 })),
    );
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar los medios de pago');
    server.use(http.get(`${API}/payment-config`, () => HttpResponse.json({ ...bankConfig, mpEnabled: true })));
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Transferencia bancaria')).toBeInTheDocument();
  });

  it('asks to accept the condition of a single payment course before letting the student pay', async () => {
    const user = userEvent.setup();
    const text = 'Si te das de baja, no se te devuelve ni se acredita nada de lo que ya pagaste de este curso.';
    let accepted = null;
    server.use(
      http.get(`${API}/me/invoices/61/course-upfront-terms`, () =>
        HttpResponse.json({ required: true, version: 'v1', text, acceptedAt: null }),
      ),
      http.post(`${API}/me/invoices/61/course-upfront-terms`, async ({ request }) => {
        accepted = await request.json();
        return HttpResponse.json({ required: true, version: 'v1', text, acceptedAt: '2027-03-01T10:00:00' });
      }),
    );
    renderSelection(baseBreakdown);

    const proceed = await screen.findByRole('button', { name: 'Continuar' });
    expect(proceed).toBeDisabled();
    await user.click(screen.getByRole('radio', { name: /tarjeta, con mercado pago/i }));
    await user.click(screen.getByRole('checkbox', { name: text }));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('online page')).toBeInTheDocument();
    expect(accepted).toEqual({ termsAccepted: true, termsVersion: 'v1' });
  });
});
