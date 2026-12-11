import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { DebtBlockExceptionsSection } from './DebtBlockExceptionsSection';

const API = 'http://localhost:8080';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

function exception(overrides = {}) {
  return {
    id: 1,
    studentId: 7,
    context: 'FINAL_EXAM',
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

  it('grants an exception with the chosen context and the reason', async () => {
    useExceptions([]);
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
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Plan de pago acordado');
    await user.click(within(dialog).getByRole('button', { name: 'Habilitar' }));

    await waitFor(() => expect(posts).toHaveLength(1));
    expect(posts[0]).toEqual({ context: 'FINAL_EXAM', reason: 'Plan de pago acordado' });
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
