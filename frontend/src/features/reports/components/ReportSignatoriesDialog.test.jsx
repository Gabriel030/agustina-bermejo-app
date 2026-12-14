import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { createQueryClient } from '@/api/queryClient';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { reportSignatories } from '@/test/fixtures/reports';
import { toast } from '@/components/ui/toast-store';
import { ReportSignatoriesDialog } from '@/features/reports/components/ReportSignatoriesDialog';

const API = 'http://localhost:8080';
const ROUTE = '/administrativo/reportes/matriz-de-estados';

function renderDialog({ canConfigure = true, onClose = vi.fn() } = {}) {
  renderWithProviders(<ReportSignatoriesDialog canConfigure={canConfigure} onClose={onClose} />, { route: ROUTE });
  return { onClose };
}

function renderDialogWithGlobalMutationPolicy() {
  render(
    <QueryClientProvider client={createQueryClient()}>
      <MemoryRouter initialEntries={[ROUTE]}>
        <ReportSignatoriesDialog canConfigure onClose={vi.fn()} />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('ReportSignatoriesDialog', () => {
  beforeEach(() => {
    vi.spyOn(toast, 'success').mockImplementation(() => {});
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('shows a loading state while the signatories arrive', () => {
    renderDialog();

    expect(screen.getByRole('status', { name: 'Cargando firmantes' })).toBeInTheDocument();
  });

  it('lets the director pick the first and second signatory from the authorized people', async () => {
    renderDialog();

    const first = await screen.findByRole('combobox', { name: 'Primer firmante' });
    expect(first).toHaveValue('1');
    expect(screen.getByRole('combobox', { name: 'Segundo firmante' })).toHaveValue('2');
    expect(within(first).getByRole('option', { name: 'Julia Sosa · Subdirectora' })).toBeInTheDocument();
    expect(screen.getByText('Firma cargada')).toBeInTheDocument();
  });

  it('saves the chosen pair and closes with a success notice', async () => {
    const user = userEvent.setup();
    let body;
    server.use(
      http.put(`${API}/reports/STATUS_MATRIX/signatories`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(reportSignatories({ configured: true }));
      }),
    );
    const { onClose } = renderDialog();
    await screen.findByRole('combobox', { name: 'Primer firmante' });

    await user.selectOptions(screen.getByRole('combobox', { name: 'Segundo firmante' }), '3');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(onClose).toHaveBeenCalled());
    expect(body).toEqual({ firstSignatoryId: 1, secondSignatoryId: 3 });
    expect(toast.success).toHaveBeenCalledWith('Firmantes guardados para este reporte.');
  });

  it('shows the comparison between today and the new pair before saving', async () => {
    const user = userEvent.setup();
    renderDialog();
    await screen.findByRole('combobox', { name: 'Primer firmante' });

    await user.selectOptions(screen.getByRole('combobox', { name: 'Segundo firmante' }), '3');

    const secondRow = screen.getByRole('group', { name: 'Segundo firmante' });
    expect(within(secondRow).getByText('Cambia')).toBeInTheDocument();
    expect(within(secondRow).getByText('Julia Sosa · Subdirectora')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeEnabled();
  });

  it('restores the representative and director defaults with a single action', async () => {
    const user = userEvent.setup();
    let body;
    server.use(
      http.put(`${API}/reports/STATUS_MATRIX/signatories`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(reportSignatories({ configured: false }));
      }),
    );
    const { onClose } = renderDialog();
    await screen.findByRole('combobox', { name: 'Primer firmante' });

    await user.click(screen.getByRole('button', { name: 'Volver a Representante legal y Director' }));

    await waitFor(() => expect(onClose).toHaveBeenCalled());
    expect(body).toEqual({ firstSignatoryId: null, secondSignatoryId: null });
  });

  it('keeps the dialog open and explains a rejected save', async () => {
    const user = userEvent.setup();
    server.use(
      http.put(`${API}/reports/STATUS_MATRIX/signatories`, () =>
        HttpResponse.json(errorBody('REPORT_SIGNATORY_NOT_AVAILABLE'), { status: 422 }),
      ),
    );
    const { onClose } = renderDialog();
    await screen.findByRole('combobox', { name: 'Primer firmante' });

    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'El firmante elegido no existe, está inactivo o no está autorizado para firmar reportes.',
    );
    expect(onClose).not.toHaveBeenCalled();
  });

  it('explains a failed save with the reconnect message and no duplicate global toast', async () => {
    const user = userEvent.setup();
    const errorToast = vi.spyOn(toast, 'error');
    server.use(http.put(`${API}/reports/STATUS_MATRIX/signatories`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderDialogWithGlobalMutationPolicy();
    await screen.findByRole('combobox', { name: 'Primer firmante' });

    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo guardar. Revisá la conexión y probá de nuevo.');
    expect(errorToast).not.toHaveBeenCalled();
  });

  it('offers a retry when the signatories cannot be loaded', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/reports/STATUS_MATRIX/signatories`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }), { once: true }));
    renderDialog();

    expect(await screen.findByText('No pudimos cargar los firmantes')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByRole('combobox', { name: 'Primer firmante' })).toBeInTheDocument();
  });

  it('points to the signatories screen when nobody is authorized for reports', async () => {
    server.use(http.get(`${API}/reports/STATUS_MATRIX/signatories`, () => HttpResponse.json(reportSignatories({ candidates: [] }))));
    renderDialog();

    expect(await screen.findByText('Todavía no hay firmantes autorizados para reportes')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ir a Firmantes' })).toHaveAttribute('href', '/administrativo/firmantes');
  });

  it('shows the current signatories read-only for roles that cannot configure them', async () => {
    renderDialog({ canConfigure: false });

    expect(await screen.findByText('Solo lectura. Los firmantes los elige el Director.')).toBeInTheDocument();
    expect(screen.getByText('María Quiroga')).toBeInTheDocument();
    expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar' })).not.toBeInTheDocument();
  });
});
