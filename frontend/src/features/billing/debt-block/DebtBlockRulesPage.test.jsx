import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { DebtBlockRulesPage } from './DebtBlockRulesPage';

const API = 'http://localhost:8080';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

function rule(context, overrides = {}) {
  return { context, blocks: true, maxOverdueDocuments: 0, countedInvoiceTypes: [], version: 0, billingMode: 'FULL', effective: true, ...overrides };
}

function useRules(rules = [rule('SUBJECT_ENROLLMENT'), rule('FINAL_EXAM')]) {
  server.use(http.get(`${API}/debt-block-rules`, () => HttpResponse.json(rules)));
}

describe('DebtBlockRulesPage', () => {
  it('shows the current rule of each context', async () => {
    useRules();
    renderWithProviders(<DebtBlockRulesPage />);

    expect(await screen.findByText('Anotarse a materias')).toBeInTheDocument();
    expect(screen.getByText('Rendir finales')).toBeInTheDocument();
    expect(screen.getAllByText('Activado')).toHaveLength(2);
    expect(screen.getAllByText('Entre 0 y 120')).toHaveLength(2);
    expect(screen.getAllByLabelText('Documentos vencidos permitidos')[0]).toHaveValue(0);
  });

  it('explains what happens when the block is off instead of showing the fields', async () => {
    useRules([rule('SUBJECT_ENROLLMENT', { blocks: false }), rule('FINAL_EXAM')]);
    renderWithProviders(<DebtBlockRulesPage />);

    expect(await screen.findByText(/cualquier alumno puede anotarse a materias aunque tenga documentos vencidos/)).toBeInTheDocument();
    expect(screen.getByText('Desactivado')).toBeInTheDocument();
    expect(screen.getAllByLabelText('Documentos vencidos permitidos')).toHaveLength(1);
  });

  it('offers the two document scopes as options and lists the types only for some', async () => {
    useRules();
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockRulesPage />);

    const some = (await screen.findAllByRole('radio', { name: /Solo algunos tipos/ }))[0];
    expect(screen.queryByRole('checkbox', { name: 'Cuotas mensuales' })).not.toBeInTheDocument();
    await user.click(some);

    expect(screen.getByRole('checkbox', { name: 'Cuotas mensuales' })).toBeChecked();
  });

  it('warns that the rules do not block when billing is not in full mode', async () => {
    useRules([rule('SUBJECT_ENROLLMENT', { effective: false, billingMode: 'MIRROR' }), rule('FINAL_EXAM', { effective: false, billingMode: 'MIRROR' })]);
    renderWithProviders(<DebtBlockRulesPage />);

    expect(await screen.findByText(/hoy no bloquean ninguna inscripción/)).toBeInTheDocument();
  });

  it('keeps the review button disabled until something changes', async () => {
    useRules();
    renderWithProviders(<DebtBlockRulesPage />);

    expect(await screen.findByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('rejects a cap outside 0 to 120 before reviewing', async () => {
    useRules();
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockRulesPage />);
    const caps = await screen.findAllByLabelText('Documentos vencidos permitidos');

    await user.clear(caps[1]);
    await user.type(caps[1], '121');

    expect(screen.getByRole('alert')).toHaveTextContent('entre 0 y 120');
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('asks for a reason in the confirmation step and sends only the changed context', async () => {
    useRules();
    const puts = [];
    server.use(
      http.put(`${API}/debt-block-rules/:context`, async ({ params, request }) => {
        puts.push({ context: params.context, body: await request.json() });
        return HttpResponse.json(rule(params.context, { maxOverdueDocuments: 2 }));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockRulesPage />);
    const caps = await screen.findAllByLabelText('Documentos vencidos permitidos');

    await user.clear(caps[1]);
    await user.type(caps[1], '2');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(await screen.findByText('Confirmá los cambios')).toBeInTheDocument();
    expect(screen.getByText('Permite hasta 2 vencidos')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar regla' })).toBeDisabled();

    await user.type(screen.getByLabelText(/Motivo del cambio/), 'Acuerdo del consejo');
    await user.click(screen.getByRole('button', { name: 'Guardar regla' }));

    await waitFor(() => expect(puts).toHaveLength(1));
    expect(puts[0].context).toBe('FINAL_EXAM');
    expect(puts[0].body).toEqual({ blocks: true, maxOverdueDocuments: 2, countedInvoiceTypes: [], reason: 'Acuerdo del consejo' });
  });

  it('turns the block off with the switch and sends blocks false', async () => {
    useRules();
    const puts = [];
    server.use(
      http.put(`${API}/debt-block-rules/:context`, async ({ params, request }) => {
        puts.push(await request.json());
        return HttpResponse.json(rule(params.context, { blocks: false }));
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DebtBlockRulesPage />);
    const switches = await screen.findAllByRole('switch');

    await user.click(switches[0]);
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await user.type(await screen.findByLabelText(/Motivo del cambio/), 'Sin bloqueo por ahora');
    await user.click(screen.getByRole('button', { name: 'Guardar regla' }));

    await waitFor(() => expect(puts).toHaveLength(1));
    expect(puts[0].blocks).toBe(false);
  });

  it('offers to retry when the rules fail to load', async () => {
    server.use(http.get(`${API}/debt-block-rules`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderWithProviders(<DebtBlockRulesPage />);

    expect(await screen.findByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
  });
});
