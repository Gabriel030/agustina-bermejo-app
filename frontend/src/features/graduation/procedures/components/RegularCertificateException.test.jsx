import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { axe } from '@/test/axe';
import { procedureEligibility } from '@/test/fixtures/constancias';
import { errorBody } from '@/test/fixtures/errors';
import { contractObject } from '@/test/fixtures/fromContract';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { StudentProceduresSection } from './StudentProceduresSection';

const API = 'http://localhost:8080';
const EXCEPTIONS_PATH = '/me/certificate-exceptions';
const DEBT_REASON = {
  code: 'PENDING_PAYMENTS',
  message: 'Tenés cuotas vencidas.',
  nextStep: { kind: 'GO_TO_PAYMENTS', label: 'Ir a Pagos', path: '/mis-pagos' },
};
const REASON_TEXT = 'Necesito la constancia para renovar la cobertura de mi obra social.';

const exceptionWith = (overrides) => contractObject(EXCEPTIONS_PATH, { enrollmentId: 5, ...overrides });

function givenCertificateBlockedByDebt() {
  server.use(
    http.get(`${API}/me/procedures/REGULAR_STUDENT_CERTIFICATE/eligibility`, () =>
      HttpResponse.json(procedureEligibility({ type: 'REGULAR_STUDENT_CERTIFICATE', eligible: false, summary: null, reasons: [DEBT_REASON] })),
    ),
  );
}

function givenStoredException(exception) {
  server.use(
    http.get(`${API}${EXCEPTIONS_PATH}`, () =>
      exception ? HttpResponse.json(exception) : new HttpResponse(null, { status: 204 }),
    ),
  );
}

function renderSection() {
  return renderWithProviders(<StudentProceduresSection carreraId={5} onSeeStudyPlan={() => {}} />);
}

async function regularCertificateRow() {
  return (await screen.findByText('Constancia de alumno regular')).closest('li');
}

async function openRequestDialog(user) {
  const row = await regularCertificateRow();
  await user.click(await within(row).findByRole('button', { name: 'Pedir excepción' }));
  return screen.findByRole('dialog', { name: 'Pedir excepción' });
}

async function fillValidRequest(user, dialog) {
  await user.selectOptions(within(dialog).getByLabelText('¿Para qué organismo es?'), 'CONSUMER_DEFENSE');
  await user.type(within(dialog).getByLabelText('Referencia'), 'OSDE 210 · afiliada 12345678');
  await user.type(within(dialog).getByLabelText('Motivo'), REASON_TEXT);
}

describe('regular student certificate blocked by debt', () => {
  it('offers to request an exception instead of Generar when the debt blocks the certificate', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(null);
    renderSection();

    const row = await regularCertificateRow();

    expect(await within(row).findByRole('button', { name: 'Pedir excepción' })).toBeInTheDocument();
    expect(within(row).queryByRole('button', { name: 'Generar' })).not.toBeInTheDocument();
    expect(await within(row).findByText('Tenés cuotas vencidas.')).toBeInTheDocument();
  });

  it('shows the pending request with its date and no action', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(exceptionWith({ status: 'PENDING', requestedAt: '2026-12-23T12:00:00' }));
    renderSection();

    const row = await regularCertificateRow();

    expect(await within(row).findByText(/Tu pedido de excepción está pendiente/)).toBeInTheDocument();
    expect(within(row).getByText(/Pedido el 23\/12\/2026/)).toBeInTheDocument();
    expect(within(row).queryByRole('button', { name: 'Pedir excepción' })).not.toBeInTheDocument();
    expect(within(row).queryByRole('button', { name: 'Pedir de nuevo' })).not.toBeInTheDocument();
  });

  it('offers Generar once and hides the debt line when the exception is approved', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(exceptionWith({ status: 'APPROVED', validUntil: '2026-12-30T12:00:00' }));
    renderSection();

    const row = await regularCertificateRow();

    expect(
      await within(row).findByText('Excepción aprobada hasta el 30/12/2026. Podés generar la constancia una vez.'),
    ).toBeInTheDocument();
    expect(within(row).getByRole('button', { name: 'Generar' })).toBeEnabled();
    expect(within(row).queryByText('Tenés cuotas vencidas.')).not.toBeInTheDocument();
    expect(within(row).queryByRole('button', { name: 'Pedir excepción' })).not.toBeInTheDocument();
  });

  it('shows the rejection reason and offers to ask again', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(
      exceptionWith({ status: 'REJECTED', decisionReason: 'Falta presentar el comprobante de la obra social.' }),
    );
    renderSection();

    const row = await regularCertificateRow();

    expect(
      await within(row).findByText('Dirección rechazó tu pedido. Motivo: «Falta presentar el comprobante de la obra social.»'),
    ).toBeInTheDocument();
    expect(within(row).getByRole('button', { name: 'Pedir de nuevo' })).toBeInTheDocument();
  });

  it('shows the expired date and offers to ask again', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(exceptionWith({ status: 'EXPIRED', validUntil: '2026-11-30T12:00:00' }));
    renderSection();

    const row = await regularCertificateRow();

    expect(await within(row).findByText('Tu excepción venció el 30/11/2026.')).toBeInTheDocument();
    expect(within(row).getByRole('button', { name: 'Pedir de nuevo' })).toBeInTheDocument();
  });

  it('shows that the exception was already used and offers to ask again', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(exceptionWith({ status: 'CONSUMED' }));
    renderSection();

    const row = await regularCertificateRow();

    expect(await within(row).findByText('Ya usaste tu excepción para generar la constancia.')).toBeInTheDocument();
    expect(within(row).getByRole('button', { name: 'Pedir de nuevo' })).toBeInTheDocument();
  });

  it('hides the debt line and every action while the exception is being read', async () => {
    givenCertificateBlockedByDebt();
    let readStarted = false;
    let releaseRead;
    const readGate = new Promise((resolve) => {
      releaseRead = resolve;
    });
    server.use(
      http.get(`${API}${EXCEPTIONS_PATH}`, async () => {
        readStarted = true;
        await readGate;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    renderSection();

    await waitFor(() => expect(readStarted).toBe(true));
    const row = await regularCertificateRow();
    expect(within(row).queryByText('Tenés cuotas vencidas.')).not.toBeInTheDocument();
    expect(within(row).queryByRole('button', { name: 'Pedir excepción' })).not.toBeInTheDocument();
    expect(within(row).queryByRole('button', { name: 'Generar' })).not.toBeInTheDocument();

    releaseRead();
    expect(await within(row).findByRole('button', { name: 'Pedir excepción' })).toBeInTheDocument();
  });

  it('shows an error with retry when the exception cannot be read and recovers', async () => {
    givenCertificateBlockedByDebt();
    let failing = true;
    server.use(
      http.get(`${API}${EXCEPTIONS_PATH}`, () =>
        failing ? HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }) : new HttpResponse(null, { status: 204 }),
      ),
    );
    const user = userEvent.setup();
    renderSection();

    const row = await regularCertificateRow();
    const retry = await within(row).findByRole('button', { name: 'Reintentar' }, { timeout: 8000 });
    expect(within(row).getByText('No pudimos revisar si podés pedir una excepción.')).toBeInTheDocument();
    expect(within(row).queryByRole('button', { name: 'Pedir excepción' })).not.toBeInTheDocument();

    failing = false;
    await user.click(retry);

    expect(await within(row).findByRole('button', { name: 'Pedir excepción' })).toBeInTheDocument();
  });

  it('sends the request with the contract fields and moves focus to the pending status', async () => {
    givenCertificateBlockedByDebt();
    let stored = null;
    let sentBody = null;
    server.use(
      http.get(`${API}${EXCEPTIONS_PATH}`, () => (stored ? HttpResponse.json(stored) : new HttpResponse(null, { status: 204 }))),
      http.post(`${API}${EXCEPTIONS_PATH}`, async ({ request }) => {
        sentBody = await request.json();
        stored = exceptionWith({ status: 'PENDING', requestedAt: '2026-12-23T12:00:00' });
        return HttpResponse.json(stored, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderSection();

    const dialog = await openRequestDialog(user);
    expect(within(dialog).getByRole('button', { name: 'Enviar pedido' })).toBeDisabled();
    await fillValidRequest(user, dialog);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));

    await waitFor(() => expect(sentBody).toEqual({
      enrollmentId: 5,
      organismKind: 'CONSUMER_DEFENSE',
      organismReference: 'OSDE 210 · afiliada 12345678',
      reason: REASON_TEXT,
    }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    const pendingStatus = (await screen.findByText(/Tu pedido de excepción está pendiente/)).closest('[role="status"]');
    await waitFor(() => expect(pendingStatus).toHaveFocus());
  });

  it('keeps the submit disabled until the form is valid and shows the field errors', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(null);
    const user = userEvent.setup();
    renderSection();

    const dialog = await openRequestDialog(user);
    const submit = within(dialog).getByRole('button', { name: 'Enviar pedido' });
    await user.type(within(dialog).getByLabelText('Motivo'), 'Muy corta');
    await user.tab();

    expect(await within(dialog).findByText('El motivo debe tener al menos 20 caracteres.')).toBeInTheDocument();
    expect(submit).toBeDisabled();

    await user.click(within(dialog).getByLabelText('¿Para qué organismo es?'));
    await user.tab();
    expect(await within(dialog).findByText('Elegí el tipo de organismo.')).toBeInTheDocument();

    await fillValidRequest(user, dialog);
    await waitFor(() => expect(submit).toBeEnabled());
  });

  it('shows a send error in an alert and keeps the dialog open', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(null);
    server.use(http.post(`${API}${EXCEPTIONS_PATH}`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    const user = userEvent.setup();
    renderSection();

    const dialog = await openRequestDialog(user);
    await fillValidRequest(user, dialog);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Tuvimos un problema de nuestro lado');
    expect(within(dialog).getByRole('button', { name: 'Enviar pedido' })).toBeEnabled();
  });

  it('shows the domain message when the student already has an open exception', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(null);
    server.use(
      http.post(`${API}${EXCEPTIONS_PATH}`, () =>
        HttpResponse.json(errorBody('CERTIFICATE_EXCEPTION_ALREADY_OPEN'), { status: 409 }),
      ),
    );
    const user = userEvent.setup();
    renderSection();

    const dialog = await openRequestDialog(user);
    await fillValidRequest(user, dialog);
    await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent(
      'Ya hay una excepción pendiente o aprobada para esta inscripción.',
    );
  });

  it('closes the dialog with Cancelar without sending and keeps the request action', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(null);
    const user = userEvent.setup();
    renderSection();

    const dialog = await openRequestDialog(user);
    await user.click(within(dialog).getByRole('button', { name: 'Cancelar' }));

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    const row = await regularCertificateRow();
    expect(within(row).getByRole('button', { name: 'Pedir excepción' })).toBeInTheDocument();
    expect(within(row).queryByRole('status')).not.toBeInTheDocument();
  });

  it('has no accessibility violations in the request dialog', async () => {
    givenCertificateBlockedByDebt();
    givenStoredException(null);
    const user = userEvent.setup();
    renderSection();

    await openRequestDialog(user);

    expect(await axe(document.body)).toHaveNoViolations();
  });
});
