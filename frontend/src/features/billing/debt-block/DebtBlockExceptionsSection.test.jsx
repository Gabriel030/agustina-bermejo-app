import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { permissionsOf } from '@/test/mocks/rolePermissions';
import { errorBody } from '@/test/fixtures/errors';
import { toast } from '@/components/ui/toast-store';
import { DebtBlockExceptionsSection } from './DebtBlockExceptionsSection';

const API = 'http://localhost:8080';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

function exception(overrides = {}) {
  return {
    id: 1,
    studentId: 7,
    context: 'FINAL_EXAM',
    termId: 3,
    expiresAt: '2027-07-31T23:59:00',
    expiredAt: null,
    grantedByDirector: false,
    reason: 'Plan de pago acordado',
    grantedAt: '2026-12-09T10:00:00',
    grantedById: 3,
    grantedByName: 'Ana Pérez',
    revokedAt: null,
    revokedById: null,
    revokedByName: null,
    revokeReason: null,
    active: true,
    ...overrides,
  };
}

const TERM_BASE = { type: 'ANNUAL', status: 'ACTIVE', enrollmentOpen: false, enrollmentStart: '2019-12-01T00:00:00', enrollmentEnd: '2020-03-01T00:00:00', startDate: '2020-03-01T00:00:00' };
const OPEN_TERM = { ...TERM_BASE, id: 3, year: 2999, description: 'Ciclo lectivo', endDate: '2999-12-20T00:00:00' };
const ENDED_TERM = { ...TERM_BASE, id: 4, year: 2020, description: 'Ciclo viejo', endDate: '2020-12-20T00:00:00' };

function useTerms() {
  server.use(http.get(`${API}/terms`, () => HttpResponse.json([OPEN_TERM, ENDED_TERM])));
}

function useExceptions(items) {
  server.use(http.get(`${API}/students/7/debt-block-exceptions`, () => HttpResponse.json(items)));
}

describe('DebtBlockExceptionsSection', () => {
  it('shows an empty state when the student has no exceptions', async () => {
    useExceptions([]);
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    expect(await screen.findByText('Sin habilitaciones')).toBeInTheDocument();
  });

  it('lists active and revoked exceptions and offers revoking only the active one', async () => {
    useExceptions([exception(), exception({ id: 2, context: 'SUBJECT_ENROLLMENT', active: false, revokedAt: '2026-11-20T09:00:00', revokedByName: 'Luis Gómez', revokeReason: 'Ya no corresponde' })]);
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    expect(await screen.findByText('Vigente')).toBeInTheDocument();
    expect(screen.getByText('Revocada')).toBeInTheDocument();
    expect(screen.getAllByText(/Ana Pérez/)).toHaveLength(2);
    expect(screen.getByText(/Luis Gómez/)).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: /Revocar habilitación/ })).toHaveLength(1);
  });

  it('disables the revocation of an exception granted by the director, with the reason, for the administrative', async () => {
    useExceptions([exception({ grantedByDirector: true })]);
    server.use(permissionsOf(() => ['administrativo']));
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    const revoke = await screen.findByRole('button', { name: /Revocar habilitación/ });

    expect(revoke).toBeDisabled();
    expect(screen.getAllByText(/La otorgó el ADMIN o el Subdirector/).length).toBeGreaterThan(0);
  });

  it('lets the subdirector revoke an exception granted by the director', async () => {
    useExceptions([exception({ grantedByDirector: true })]);
    server.use(permissionsOf(() => ['subdirector']));
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    expect(await screen.findByRole('button', { name: /Revocar habilitación/ })).toBeEnabled();
  });

  it('grants an exception with the chosen context and the reason', async () => {
    useExceptions([]);
    useTerms();
    const posts = [];
    server.use(
      http.post(`${API}/students/7/debt-block-exceptions`, async ({ request }) => {
        posts.push(await request.json());
        return HttpResponse.json(exception(), { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    await user.click(await screen.findByRole('button', { name: 'Habilitar excepción' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByLabelText('Rendir finales'));
    await user.selectOptions(await within(dialog).findByLabelText(/Período/), '3');
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Plan de pago acordado');
    await user.click(within(dialog).getByRole('button', { name: 'Habilitar' }));

    await waitFor(() => expect(posts).toHaveLength(1));
    expect(posts[0]).toEqual({ context: 'FINAL_EXAM', termId: 3, reason: 'Plan de pago acordado' });
  });

  it('only offers terms that have not ended', async () => {
    useExceptions([]);
    useTerms();
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    await user.click(await screen.findByRole('button', { name: 'Habilitar excepción' }));
    const dialog = await screen.findByRole('dialog');

    expect(await within(dialog).findByRole('option', { name: /Ciclo lectivo/ })).toBeInTheDocument();
    expect(within(dialog).queryByRole('option', { name: /Ciclo viejo/ })).not.toBeInTheDocument();
  });

  it('tells the user the request was sent to the ADMIN when the grant is pending', async () => {
    useExceptions([]);
    useTerms();
    server.use(http.post(`${API}/students/7/debt-block-exceptions`, () => HttpResponse.json({ authorizationRequestId: 55 }, { status: 202 })));
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    await user.click(await screen.findByRole('button', { name: 'Habilitar excepción' }));
    const dialog = await screen.findByRole('dialog');
    await user.selectOptions(await within(dialog).findByLabelText(/Período/), '3');
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Plan de pago acordado');
    await user.click(within(dialog).getByRole('button', { name: 'Habilitar' }));

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Pedido enviado al ADMIN'));
  });

  it('shows the expiry date and marks an expired exception', async () => {
    useExceptions([exception(), exception({ id: 2, active: false, expiredAt: '2027-08-01T00:25:00' })]);
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    expect(await screen.findByText('Vencida')).toBeInTheDocument();
    expect(screen.getAllByText(/31\/07\/2027|31\/7\/2027|2027/).length).toBeGreaterThan(0);
  });

  it('requires a reason to grant', async () => {
    useExceptions([]);
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    await user.click(await screen.findByRole('button', { name: 'Habilitar excepción' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: 'Habilitar' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('obligatorio');
  });

  it('revokes with a reason after confirming', async () => {
    useExceptions([exception()]);
    const posts = [];
    server.use(
      http.post(`${API}/debt-block-exceptions/1/revoke`, async ({ request }) => {
        posts.push(await request.json());
        return HttpResponse.json(exception({ active: false, revokedAt: '2026-12-11T10:00:00', revokeReason: 'Ya no corresponde' }));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    await user.click(await screen.findByRole('button', { name: /Revocar habilitación para rendir finales/ }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByPlaceholderText('Motivo de la revocación'), 'Ya no corresponde');
    await user.click(within(dialog).getByRole('button', { name: 'Revocar' }));

    await waitFor(() => expect(posts).toEqual([{ reason: 'Ya no corresponde' }]));
  });

  it('shows the conflict message when the exception was already revoked', async () => {
    useExceptions([exception()]);
    server.use(http.post(`${API}/debt-block-exceptions/1/revoke`, () => HttpResponse.json(errorBody('DEBT_BLOCK_EXCEPTION_ALREADY_REVOKED'), { status: 409 })));
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockExceptionsSection studentId={7} />);

    await user.click(await screen.findByRole('button', { name: /Revocar habilitación/ }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByPlaceholderText('Motivo de la revocación'), 'Otra vez');
    await user.click(within(dialog).getByRole('button', { name: 'Revocar' }));

    expect(await within(dialog).findByText('La habilitación ya estaba revocada.')).toBeInTheDocument();
  });
});
