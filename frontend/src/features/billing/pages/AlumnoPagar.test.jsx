import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AlumnoPagar } from '@/features/billing/pages/AlumnoPagar';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Ejemplo' } }),
}));

const API = 'http://localhost:8080';

const money = (amount) => ({ amount, currency: 'ARS' });

function renderPayment(route, config = {}) {
  server.use(
    http.get(`${API}/me/invoices/61/price-breakdown`, () => HttpResponse.json({
      invoiceId: 61,
      feeType: 'MONTHLY_INSTALLMENT',
      period: '2026-09',
      baseAmount: money('48000.00'),
      adjustments: [],
      amountDue: money('48000.00'),
      paymentsApplied: [],
      remainingBalance: money('48000.00'),
      status: 'PENDING',
    })),
    http.get(`${API}/payment-config`, () => HttpResponse.json({ bankAlias: 'demo.pagos', accountHolder: 'Instituto', mpEnabled: true, ...config })),
  );
  return renderWithProviders(
    <Routes>
      <Route path="/alumno/pagos/:invoiceId/:paymentStep" element={<AlumnoPagar />} />
    </Routes>,
    { route },
  );
}

const currentStep = () => screen.getByRole('button', { current: 'step' });

describe('D-271 single payment screen', () => {
  it('changes the steps with the chosen method and continues on the same screen', async () => {
    const user = userEvent.setup();
    renderPayment('/alumno/pagos/61/seleccion');

    expect(await screen.findByRole('button', { name: 'Seguimiento' })).toBeInTheDocument();
    await user.click(screen.getByRole('radio', { name: /tarjeta, con mercado pago/i }));
    expect(screen.getByRole('button', { name: /Confirmación/ })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Seguimiento' })).not.toBeInTheDocument();

    await user.click(screen.getByRole('radio', { name: /transferencia bancaria/i }));
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByRole('button', { name: /ya transferí/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Pagar cuota' })).toBeInTheDocument();
    expect(currentStep()).toHaveTextContent('Transferir');
  });

  it('goes back to the method step from the transfer data', async () => {
    const user = userEvent.setup();
    renderPayment('/alumno/pagos/61/transferencia');

    await user.click(await screen.findByRole('button', { name: 'Cambiar medio de pago' }));

    expect(await screen.findByRole('radio', { name: /transferencia bancaria/i })).toBeInTheDocument();
    expect(currentStep()).toHaveTextContent('Medio');
  });

  it('offers only the card when there is no bank account', async () => {
    renderPayment('/alumno/pagos/61/seleccion', { bankAlias: null });

    expect(await screen.findByRole('radio', { name: /tarjeta, con mercado pago/i })).toBeChecked();
    expect(screen.queryByRole('radio', { name: /transferencia/i })).not.toBeInTheDocument();
    expect(screen.queryByText('No hay medios de pago disponibles')).not.toBeInTheDocument();
  });
});
