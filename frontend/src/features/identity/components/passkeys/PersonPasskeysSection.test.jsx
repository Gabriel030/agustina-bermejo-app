import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PersonPasskeysSection } from '@/features/identity/components/passkeys/PersonPasskeysSection';

const API = 'http://localhost:8080';

const phone = { id: 201, deviceName: 'Celular de Marta', deviceKind: 'PHONE', createdAt: '2026-12-12T10:00:00', lastUsedAt: '2026-12-20T08:14:00', suspect: false };
const laptop = { id: 202, deviceName: 'Notebook de Marta', deviceKind: 'COMPUTER', createdAt: '2026-12-03T10:00:00', lastUsedAt: null, suspect: true };

function errorBody(code) {
  return { code, requestId: 'req-test-0001', retryable: false, violations: [] };
}

function serve({ available = true, status = 200, items = [phone, laptop] } = {}) {
  let current = items;
  const revocations = [];
  server.use(
    http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available })),
    http.get(`${API}/staff/:id/passkeys`, () =>
      status === 200 ? HttpResponse.json({ items: current }) : HttpResponse.json(errorBody(status === 403 ? 'FORBIDDEN' : 'PASSKEY_NOT_AVAILABLE'), { status }),
    ),
    http.delete(`${API}/staff/:id/passkeys`, async ({ request, params }) => {
      revocations.push({ id: params.id, body: await request.json() });
      current = [];
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return revocations;
}

function renderSection() {
  return renderWithProviders(<PersonPasskeysSection ownerPath="/staff/7" personName="Marta Gómez" />);
}

describe('PersonPasskeysSection', () => {
  it('listsTheActivePasskeysOfThePersonWithoutOwnerActions', async () => {
    serve();
    renderSection();

    const list = await screen.findByRole('list', { name: 'Huellas activas de Marta Gómez' });
    expect(screen.getByText('2 dispositivos activos')).toBeInTheDocument();
    expect(within(list).getByText('Celular de Marta')).toBeInTheDocument();
    expect(within(list).getByText('Notebook de Marta')).toBeInTheDocument();
    expect(within(list).getByText(/Todavía no la usó/)).toBeInTheDocument();
    expect(within(list).getByText('Revisá este dispositivo')).toBeInTheDocument();
    expect(within(list).queryByRole('button', { name: /Renombrar|Quitar/ })).not.toBeInTheDocument();
  });

  it('revokesEveryPasskeyWithTheMandatoryReason', async () => {
    const revocations = serve();
    const user = userEvent.setup();
    renderSection();

    await user.click(await screen.findByRole('button', { name: 'Revocar huellas' }));
    const dialog = await screen.findByRole('dialog', { name: '¿Revocar las 2 huellas de Marta Gómez?' });
    const confirm = within(dialog).getByRole('button', { name: 'Revocar' });
    expect(confirm).toBeDisabled();
    await user.type(within(dialog).getByLabelText('Motivo (obligatorio, mínimo 5 caracteres)'), 'Perdió el celular');
    await user.click(confirm);

    await waitFor(() => expect(revocations).toEqual([{ id: '7', body: { reason: 'Perdió el celular' } }]));
    expect(await screen.findByText('Esta persona no activó el ingreso con huella.')).toBeInTheDocument();
  });

  it('showsTheEmptyStateWithoutTheRevokeButtonWhenThereAreNoPasskeys', async () => {
    serve({ items: [] });
    renderSection();

    expect(await screen.findByText('Esta persona no activó el ingreso con huella.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Revocar huellas' })).not.toBeInTheDocument();
  });

  it('hidesTheWholeSectionWhenTheRoleCannotRevoke', async () => {
    serve({ status: 403 });
    const { container } = renderSection();

    await waitFor(() => expect(container).toBeEmptyDOMElement());
    expect(screen.queryByText('Ingreso con huella')).not.toBeInTheDocument();
    expect(screen.queryByText(/No tenés permiso/)).not.toBeInTheDocument();
  });

  it('rendersNothingWhenPasskeysAreTurnedOff', async () => {
    serve({ available: false });
    const { container } = renderSection();

    await waitFor(() => expect(container).toBeEmptyDOMElement());
    expect(screen.queryByText('Ingreso con huella')).not.toBeInTheDocument();
  });
});
