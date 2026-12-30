import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { termFixture } from '@/test/fixtures/terms';
import { annualDiscountDefinition, annualSettingsVersion } from '@/test/fixtures/annualUpfrontConfiguration';
import { YearBillingConfigPage } from './YearBillingConfigPage';

const API = 'http://localhost:8080';
const SETTINGS = `${API}/billing-configuration/ANNUAL_UPFRONT/programs/12/terms/7`;

const TEMPLATE = {
  id: 3, programId: 12, termId: 7, recurringFeeInvoicesCount: 10, enrollmentFeeCount: 1, firstEnrollmentFeeMonth: 2,
  secondEnrollmentFeeMonth: null, enrollmentFeeLeadMonths: 1, lateEnrollmentFeeDueDays: 10, paysWhilePaused: false, blocksEnrollment: true, blocksExamRegistration: true,
  blocksCertificates: true, requireEnrollmentFeeForFinalExamOnlyStudents: false,
};

function mockAnnualUpfront({ definitions = [annualDiscountDefinition()], onRequest } = {}) {
  server.use(
    http.get(`${API}/discount-definitions`, () => HttpResponse.json(definitions)),
    http.get(`${SETTINGS}/versions`, () => HttpResponse.json([annualSettingsVersion()])),
    http.post(`${SETTINGS}/changes`, async ({ request }) => {
      onRequest?.('settings', await request.json());
      return HttpResponse.json(annualSettingsVersion({ status: 'PROPOSED' }), { status: 200 });
    }),
    http.post(`${API}/discount-definitions/21/closure`, async ({ request }) => {
      onRequest?.('closure', await request.json());
      return HttpResponse.json({}, { status: 201 });
    }),
  );
}

function renderPage() {
  return renderWithProviders(
    <YearBillingConfigPage template={TEMPLATE} title="Año lectivo 2027" term={termFixture({ id: 7, year: 2027 })} onClose={vi.fn()} />,
  );
}

describe('YearBillingConfigPage annual upfront block', () => {
  it('given an active annual upfront definition, when the page loads, then shows its switch, deadline, percent and the example', async () => {
    mockAnnualUpfront();
    renderPage();

    expect(await screen.findByRole('switch', { name: 'Pago anual' })).toBeChecked();
    expect(screen.getByLabelText('Descuento')).toHaveValue(12);
    expect(screen.getByLabelText('Fecha límite de pedido')).toHaveValue('28/02/2027');
    expect(await screen.findByRole('heading', { level: 2, name: 'Cómo queda un ejemplo' })).toBeInTheDocument();
    expect(screen.getByText(/1\.628\.000/)).toBeInTheDocument();
    expect(screen.getByLabelText('Descuento')).toHaveAttribute('step', '1');
  });

  it('given no active annual upfront definition, when the page loads, then says there is no annual payment for the year', async () => {
    mockAnnualUpfront({ definitions: [] });
    renderPage();

    expect(await screen.findByText('Todavía no hay un pago anual para 2027')).toBeInTheDocument();
    expect(screen.getByText('Creá el beneficio para que los alumnos puedan pagar todo el año con descuento.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Crear pago anual' })).not.toBeInTheDocument();
    expect(screen.queryByRole('switch', { name: 'Pago anual' })).not.toBeInTheDocument();
  });

  it('given the annual upfront cannot be loaded, when retrying, then asks the server again', async () => {
    let definitionRequests = 0;
    mockAnnualUpfront();
    server.use(
      http.get(`${API}/discount-definitions`, () => {
        definitionRequests += 1;
        return definitionRequests === 1 ? HttpResponse.json({}, { status: 500 }) : HttpResponse.json([annualDiscountDefinition()]);
      }),
    );
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByText('No pudimos cargar el pago anual')).toBeInTheDocument();
    expect(screen.getByText('Revisá tu conexión y volvé a intentar.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('switch', { name: 'Pago anual' })).toBeChecked();
  });

  it('given a percent outside 1 to 100, when reviewing, then the review stays blocked and the field says why', async () => {
    mockAnnualUpfront();
    const user = userEvent.setup();
    renderPage();

    const percent = await screen.findByLabelText('Descuento');
    await user.clear(percent);
    await user.type(percent, '150');

    expect(await screen.findByText('El porcentaje va de 1 a 100.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('given a new percent, when reviewing, then the confirm step shows the new rate and asks for a reason', async () => {
    mockAnnualUpfront();
    const user = userEvent.setup();
    renderPage();

    const percent = await screen.findByLabelText('Descuento');
    await user.clear(percent);
    await user.type(percent, '14');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const discountRow = screen.getByRole('group', { name: 'Descuento' });
    expect(discountRow).toHaveTextContent('12 %');
    expect(discountRow).toHaveTextContent('14 %');
    expect(screen.getByLabelText('Motivo del cierre de la definición actual')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar cambios' })).toBeDisabled();
  });

  it('given only the deadline changes, when confirming, then proposes the new deadline without asking for a reason', async () => {
    const requests = [];
    mockAnnualUpfront({ onRequest: (kind, body) => requests.push({ kind, body }) });
    const user = userEvent.setup();
    renderPage();

    const deadline = await screen.findByLabelText('Fecha límite de pedido');
    await user.clear(deadline);
    await user.type(deadline, '15/03/2027');
    await user.tab();
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(screen.queryByLabelText('Motivo del cierre de la definición actual')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).toMatchObject({ kind: 'settings', body: { changeReason: '', values: { requestDeadline: '2027-03-15', paymentDeadlineHours: 72 } } });
  });

  it('given the annual upfront switched off, when confirming, then closes the definition only after a reason', async () => {
    const requests = [];
    mockAnnualUpfront({ onRequest: (kind, body) => requests.push({ kind, body }) });
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('switch', { name: 'Pago anual' }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const save = screen.getByRole('button', { name: 'Guardar cambios' });
    expect(save).toBeDisabled();
    await user.type(screen.getByLabelText('Motivo del cierre de la definición actual'), 'Se discontinúa el beneficio');
    await waitFor(() => expect(save).toBeEnabled());
    await user.click(save);

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).toEqual({ kind: 'closure', body: { reason: 'Se discontinúa el beneficio' } });
  });

  it('given a reason shorter than 10 characters after the field was touched, when confirming, then says the reason is too short', async () => {
    mockAnnualUpfront();
    const user = userEvent.setup();
    renderPage();

    const percent = await screen.findByLabelText('Descuento');
    await user.clear(percent);
    await user.type(percent, '14');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const reason = screen.getByLabelText('Motivo del cierre de la definición actual');
    await user.type(reason, 'Corto');

    expect(await screen.findByText('Contá el motivo en al menos 10 caracteres.')).toBeInTheDocument();
    expect(reason).toHaveAttribute('aria-invalid', 'true');

    await user.type(reason, ' de sobra');

    await waitFor(() => expect(screen.queryByText('Contá el motivo en al menos 10 caracteres.')).not.toBeInTheDocument());
    expect(reason).toHaveAttribute('aria-invalid', 'false');
  });

  it('given a changed percent, when confirming, then the single timeline shows the close, the new rule and the deadline', async () => {
    mockAnnualUpfront();
    const user = userEvent.setup();
    renderPage();

    const percent = await screen.findByLabelText('Descuento');
    await user.clear(percent);
    await user.type(percent, '14');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(screen.getAllByRole('heading', { name: 'Qué va a pasar' })).toHaveLength(1);
    expect(screen.getByText('Se cierra la definición actual del pago anual (12 %).')).toBeInTheDocument();
    expect(screen.getByText('Rige la nueva definición con 14 %.')).toBeInTheDocument();
    expect(screen.queryByText(/Se publica una versión nueva de los términos/)).not.toBeInTheDocument();
    expect(screen.getByText('Último día para pedir el pago anual.')).toBeInTheDocument();
    expect(screen.getByText('28/02/2027')).toBeInTheDocument();
  });

  it('given the new terms field, when the percent has not changed, then it is empty and disabled', async () => {
    mockAnnualUpfront();
    renderPage();

    const terms = await screen.findByLabelText('Términos nuevos (opcional)');
    expect(terms).toHaveValue('');
    expect(terms).toBeDisabled();
    expect(screen.getByText('Solo se publica cuando cambia el descuento.')).toBeInTheDocument();
  });

  it('given a changed percent and terms text shorter than 50 characters, when reviewing, then the review stays blocked and the field says why', async () => {
    mockAnnualUpfront();
    const user = userEvent.setup();
    renderPage();

    const percent = await screen.findByLabelText('Descuento');
    await user.clear(percent);
    await user.type(percent, '14');
    const terms = screen.getByLabelText('Términos nuevos (opcional)');
    await user.type(terms, 'a'.repeat(49));

    expect(await screen.findByText('Los términos nuevos van de 50 a 20000 caracteres.')).toBeInTheDocument();
    expect(screen.getByText('49 caracteres (de 50 a 20000)')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('given a changed percent and valid terms text, when confirming, then the timeline says a new terms version is published', async () => {
    mockAnnualUpfront();
    const user = userEvent.setup();
    renderPage();

    const percent = await screen.findByLabelText('Descuento');
    await user.clear(percent);
    await user.type(percent, '14');
    await user.type(screen.getByLabelText('Términos nuevos (opcional)'), 'a'.repeat(50));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(screen.getByText('Se publica una versión nueva de los términos. Quien aceptó la anterior y todavía no pidió el pago anual tendrá que aceptar la nueva.')).toBeInTheDocument();
  });

  it('given the annual upfront terms, when opening the info tip, then shows the terms and who receives it in separate blocks', async () => {
    mockAnnualUpfront();
    const user = userEvent.setup();
    renderPage();

    await user.click(await screen.findByRole('button', { name: 'Términos vigentes y quién lo recibe' }));

    expect(await screen.findByText('Términos vigentes: versión 3')).toBeInTheDocument();
    expect(screen.getByText('Para publicar una versión nueva, completá «Términos nuevos» al cambiar el descuento.')).toBeInTheDocument();
    expect(screen.getByText('Quién lo recibe')).toBeInTheDocument();
    expect(screen.getByText('No se ofrece a quien tiene beca vigente ni deuda vencida.')).toBeInTheDocument();
  });
});
