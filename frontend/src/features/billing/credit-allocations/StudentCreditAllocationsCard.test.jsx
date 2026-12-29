import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Toaster } from '@/components/ui/toaster';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { StudentCreditAllocationsCard } from './StudentCreditAllocationsCard';
import { permissionsOf } from '@/test/mocks/rolePermissions';

const API = 'http://localhost:8080';

const auth = vi.hoisted(() => ({ roles: ['DIRECTOR'] }));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: auth.roles }, roles: auth.roles }),
}));

const money = (amount) => ({ amount, currency: 'ARS' });

function allocation(overrides) {
  return {
    allocationId: 1842,
    invoiceId: 61,
    invoiceNumber: 'F-00000412',
    invoiceConcept: 'Cuota noviembre 2026',
    amount: money('48000.00'),
    effectiveDate: '2026-11-14',
    allocatedOn: '2026-11-14',
    undone: false,
    undoneOn: null,
    ...overrides,
  };
}

const undoneAllocation = allocation({
  allocationId: 1711,
  invoiceNumber: 'F-00000298',
  invoiceConcept: 'Cuota septiembre 2026',
  amount: money('22500.00'),
  allocatedOn: '2026-09-30',
  undone: true,
  undoneOn: '2026-10-03',
});

function renderCard({ roles = ['DIRECTOR'], allocations = [allocation(), undoneAllocation] } = {}) {
  auth.roles = roles;
  server.use(http.get(`${API}/students/7/current-account/allocations`, () => HttpResponse.json({ allocations })));
  server.use(permissionsOf(() => auth.roles));
  return renderWithProviders(
    <>
      <Toaster />
      <StudentCreditAllocationsCard studentId={7} />
    </>,
  );
}

async function openUndoDialog(user) {
  await user.click(await screen.findByRole('button', { name: 'Acciones de la imputación #1842' }));
  await user.click(await screen.findByRole('menuitem', { name: /Deshacer imputación/ }));
  return screen.findByRole('dialog');
}

describe('StudentCreditAllocationsCard', () => {
  it('given allocations, when it loads, then each shows its invoice, amount and state', async () => {
    renderCard();

    expect(await screen.findByText('F-00000412')).toBeInTheDocument();
    expect(screen.getByText('Cuota noviembre 2026')).toBeInTheDocument();
    expect(screen.getByText('$ 48.000')).toBeInTheDocument();
    expect(screen.getByText('Vigente')).toBeInTheDocument();
    expect(screen.getByText('Deshecha el 03/10/2026')).toBeInTheDocument();
  });

  it('given no allocations, when it loads, then it shows the empty state', async () => {
    renderCard({ allocations: [] });

    expect(await screen.findByText('Todavía no hay imputaciones de saldo a favor')).toBeInTheDocument();
  });

  it('given the request fails, when it loads, then it offers to retry', async () => {
    auth.roles = ['DIRECTOR'];
    server.use(http.get(`${API}/students/7/current-account/allocations`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    server.use(permissionsOf(() => auth.roles));
    renderWithProviders(<StudentCreditAllocationsCard studentId={7} />);

    expect(await screen.findByText('No pudimos cargar las imputaciones.')).toBeInTheDocument();
  });

  it('given a non-director, when it loads, then no allocation has an undo action', async () => {
    renderCard({ roles: ['ADMINISTRATIVO'] });

    expect(await screen.findByText('F-00000412')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Acciones de la imputación/ })).not.toBeInTheDocument();
  });

  it('given a director, when it loads, then only current allocations have the undo menu', async () => {
    renderCard();

    expect(await screen.findByRole('button', { name: 'Acciones de la imputación #1842' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Acciones de la imputación #1711' })).not.toBeInTheDocument();
  });

  it('given the dialog is open, when it shows, then it explains what will happen', async () => {
    const user = userEvent.setup();
    renderCard();

    const dialog = await openUndoDialog(user);

    expect(within(dialog).getByText('La factura F-00000412 vuelve a quedar pendiente por $ 48.000.')).toBeInTheDocument();
    expect(within(dialog).getByText('Los $ 48.000 vuelven al saldo a favor sin imputar.')).toBeInTheDocument();
  });

  it('given an empty reason, when confirming, then it asks for the reason and sends nothing', async () => {
    const user = userEvent.setup();
    const undo = vi.fn(() => HttpResponse.json({}));
    server.use(http.post(`${API}/students/7/current-account/allocations/1842/undo`, undo));
    renderCard();

    const dialog = await openUndoDialog(user);
    await user.click(within(dialog).getByRole('button', { name: 'Deshacer imputación' }));

    expect(await within(dialog).findByText('Indicá el motivo para deshacer la imputación.')).toBeInTheDocument();
    expect(undo).not.toHaveBeenCalled();
  });

  it('given a reason, when confirming, then it sends the reason, closes and confirms with a toast', async () => {
    const user = userEvent.setup();
    let body;
    server.use(
      http.post(`${API}/students/7/current-account/allocations/1842/undo`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ allocationId: 1842, reversalId: 1900, invoiceId: 61, amount: money('48000.00'), effectiveDate: '2026-12-24' });
      }),
    );
    renderCard();

    const dialog = await openUndoDialog(user);
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Se imputó a la cuota equivocada');
    await user.click(within(dialog).getByRole('button', { name: 'Deshacer imputación' }));

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(body).toEqual({ reason: 'Se imputó a la cuota equivocada' });
    expect(await screen.findByText('Imputación deshecha.')).toBeInTheDocument();
  });

  it('given the allocation was already undone, when confirming, then it explains it and offers to refresh the list', async () => {
    const user = userEvent.setup();
    server.use(
      http.post(`${API}/students/7/current-account/allocations/1842/undo`, () =>
        HttpResponse.json(errorBody('PAYMENT_ALLOCATION_REJECTED'), { status: 409 }),
      ),
    );
    renderCard();

    const dialog = await openUndoDialog(user);
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Cuota equivocada');
    await user.click(within(dialog).getByRole('button', { name: 'Deshacer imputación' }));

    expect(await within(dialog).findByText('Esta imputación ya estaba deshecha. Actualizá la lista para ver el estado actual.')).toBeInTheDocument();
    expect(within(dialog).getByRole('button', { name: 'Actualizar lista' })).toBeInTheDocument();
  });

  it('given the request fails, when confirming, then the dialog stays open with a retry message', async () => {
    const user = userEvent.setup();
    server.use(
      http.post(`${API}/students/7/current-account/allocations/1842/undo`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })),
    );
    renderCard();

    const dialog = await openUndoDialog(user);
    await user.type(within(dialog).getByLabelText(/Motivo/), 'Cuota equivocada');
    await user.click(within(dialog).getByRole('button', { name: 'Deshacer imputación' }));

    expect(await within(dialog).findByText('No pudimos deshacer la imputación. Probá de nuevo en unos segundos.')).toBeInTheDocument();
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });
});
