import { describe, expect, it } from 'vitest';
import { fireEvent, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { contractObject } from '@/test/fixtures/fromContract';
import { DebtBlockExceptionPanel } from './DebtBlockExceptionPanel';

const API = 'http://localhost:8080';
const REQUEST_PATH = '/me/debt-block-exception-requests';
const BLOCKED_TEXT = 'No podés anotarte: tenés cuotas vencidas por encima de lo permitido.';

function useRequestState(overrides) {
  server.use(http.get(`${API}${REQUEST_PATH}`, () => HttpResponse.json(contractObject(REQUEST_PATH, overrides))));
}

function renderEnrollmentPanel(props = {}) {
  return renderWithProviders(
    <DebtBlockExceptionPanel context="SUBJECT_ENROLLMENT" termId={4} blockedByDebt usage="confirmar tu inscripción" {...props} />,
  );
}

async function openRequestDialog(user) {
  await user.click(await screen.findByRole('button', { name: 'Pedir habilitación' }));
  return screen.findByRole('dialog');
}

describe('DebtBlockExceptionPanel', () => {
  it('given the enrollment was blocked by debt and nothing requested, when the student sends the reason, then the request shows as pending', async () => {
    let requestState = { status: 'NONE', requestedAt: null, expiresAt: null, decisionReason: null };
    let sentBody = null;
    server.use(
      http.get(`${API}${REQUEST_PATH}`, () => HttpResponse.json(contractObject(REQUEST_PATH, requestState))),
      http.post(`${API}${REQUEST_PATH}`, async ({ request }) => {
        sentBody = await request.json();
        requestState = { ...requestState, status: 'PENDING', requestedAt: '2026-12-23T10:00:00Z' };
        return HttpResponse.json({ authorizationRequestId: 77 }, { status: 202 });
      }),
    );
    renderEnrollmentPanel();
    expect(await screen.findByText(BLOCKED_TEXT)).toBeInTheDocument();

    const user = userEvent.setup();
    const dialog = await openRequestDialog(user);
    await user.type(within(dialog).getByRole('textbox', { name: 'Motivo' }), 'Cobro el sueldo el 5 de enero.');
    await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));

    expect(await screen.findByText('Tu pedido de habilitación está pendiente.')).toBeInTheDocument();
    expect(sentBody).toEqual({ context: 'SUBJECT_ENROLLMENT', termId: 4, reason: 'Cobro el sueldo el 5 de enero.' });
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('given the reason has fewer than five characters, when the student types it, then the send button stays disabled', async () => {
    useRequestState({ status: 'NONE' });
    renderEnrollmentPanel();
    const user = userEvent.setup();
    const dialog = await openRequestDialog(user);

    await user.type(within(dialog).getByRole('textbox', { name: 'Motivo' }), 'Sí');

    expect(within(dialog).getByRole('button', { name: 'Enviar pedido' })).toBeDisabled();
  });

  it('given the period already has a pending request on the server, when the student sends another, then the dialog explains it', async () => {
    useRequestState({ status: 'NONE' });
    server.use(
      http.post(`${API}${REQUEST_PATH}`, () => HttpResponse.json(errorBody('DEBT_BLOCK_EXCEPTION_REQUEST_ALREADY_PENDING'), { status: 409 })),
    );
    renderEnrollmentPanel();
    const user = userEvent.setup();
    const dialog = await openRequestDialog(user);
    await user.type(within(dialog).getByRole('textbox', { name: 'Motivo' }), 'Cobro el sueldo el 5 de enero.');
    await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent(
      'Ya pediste la habilitación para este período y la Dirección todavía no la resolvió.',
    );
  });

  it('given the habilitación was approved, when the step renders, then it shows the expiry date and no request button', async () => {
    useRequestState({ status: 'APPROVED', expiresAt: '2027-02-28T23:59:59Z', requestedAt: '2026-12-23T10:00:00Z', decisionReason: null });
    renderEnrollmentPanel({ blockedByDebt: false });

    expect(await screen.findByText('Habilitada hasta el 28/02/2027.')).toBeInTheDocument();
    expect(screen.getByText(/Ya podés confirmar tu inscripción/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pedir habilitación' })).not.toBeInTheDocument();
  });

  it('given the habilitación was rejected, when the step renders, then it shows the director reason and offers asking again', async () => {
    useRequestState({ status: 'REJECTED', decisionReason: 'Regularizá la cuota de noviembre.', requestedAt: '2026-12-23T10:00:00Z', expiresAt: null });
    renderEnrollmentPanel({ blockedByDebt: false });

    expect(await screen.findByText('Dirección rechazó tu pedido.')).toBeInTheDocument();
    expect(screen.getByText('Motivo: «Regularizá la cuota de noviembre.»')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Pedir de nuevo' })).toBeInTheDocument();
  });

  it('given the habilitación expired, when the step renders, then it says so and offers asking again', async () => {
    useRequestState({ status: 'EXPIRED', expiresAt: '2026-11-30T23:59:59Z', requestedAt: '2026-11-01T10:00:00Z', decisionReason: null });
    renderEnrollmentPanel({ blockedByDebt: false });

    expect(await screen.findByText('Tu habilitación venció.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Pedir habilitación' })).toBeInTheDocument();
  });

  it('given the request was just sent, when the dialog closes, then the pending line takes focus', async () => {
    let requestState = { status: 'NONE', requestedAt: null, expiresAt: null, decisionReason: null };
    server.use(
      http.get(`${API}${REQUEST_PATH}`, () => HttpResponse.json(contractObject(REQUEST_PATH, requestState))),
      http.post(`${API}${REQUEST_PATH}`, () => {
        requestState = { ...requestState, status: 'PENDING', requestedAt: '2026-12-23T10:00:00Z' };
        return HttpResponse.json({ authorizationRequestId: 77 }, { status: 202 });
      }),
    );
    renderEnrollmentPanel();
    const user = userEvent.setup();
    const dialog = await openRequestDialog(user);
    await user.type(within(dialog).getByRole('textbox', { name: 'Motivo' }), 'Cobro el sueldo el 5 de enero.');
    await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));

    const pendingLine = (await screen.findByText('Tu pedido de habilitación está pendiente.')).closest('[role="status"]');
    expect(pendingLine).toHaveFocus();
  });

  it('given the reason is shorter than five characters, when the student types it, then the field names the minimum and is marked invalid', async () => {
    useRequestState({ status: 'NONE' });
    renderEnrollmentPanel();
    const user = userEvent.setup();
    const dialog = await openRequestDialog(user);
    const reasonField = within(dialog).getByRole('textbox', { name: 'Motivo' });

    await user.type(reasonField, 'Sí');

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('El motivo tiene que tener al menos 5 caracteres.');
    expect(reasonField).toBeInvalid();
    expect(reasonField).toHaveAccessibleDescription(/El motivo tiene que tener al menos 5 caracteres\./);
  });

  it('given the reason is longer than five hundred characters, when it is set, then the field names the maximum and is marked invalid', async () => {
    useRequestState({ status: 'NONE' });
    renderEnrollmentPanel();
    const user = userEvent.setup();
    const dialog = await openRequestDialog(user);
    const reasonField = within(dialog).getByRole('textbox', { name: 'Motivo' });

    fireEvent.change(reasonField, { target: { value: 'a'.repeat(501) } });

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('El motivo no puede superar los 500 caracteres.');
    expect(reasonField).toBeInvalid();
  });
});
