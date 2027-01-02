import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { permissionsOf } from '@/test/mocks/rolePermissions';
import { renderWithProviders } from '@/test/renderWithProviders';
import { myModulesFixture } from '@/test/fixtures/myModules';
import { errorBody } from '@/test/fixtures/errors';
import { FinancieroTab } from '@/features/identity/pages/tabs/FinancieroTab';
import { MIRROR_EXTERNAL_PAYER_HELP, MirrorExternalPayerCard, PaidExternallyPill } from './MirrorExternalPayerCard';

const API = 'http://localhost:8080';

const ACTIVE = (id, programEnrollmentId, programName) => ({
  id, programEnrollmentId, programName, reason: 'Paga por transferencia', markedAt: '2026-12-12T10:00:00', markedByName: 'Rosa Díaz',
  active: true, endedAt: null, endedByName: null, endReason: null,
});
const ENDED = {
  id: 9, programEnrollmentId: null, programName: null, reason: 'Convenio con la obra social', markedAt: '2026-03-10T10:00:00', markedByName: 'Marcos Gil',
  active: false, endedAt: '2026-11-02T10:00:00', endedByName: 'Rosa Díaz', endReason: 'Terminó el convenio',
};

function mockOverview(marks, { markingAvailable = true, programs = [{ id: 4, programId: 2, programName: 'Tecnicatura', status: 'ENROLLED' }] } = {}) {
  server.use(
    http.get(`${API}/students/9/mirror-external-payer`, () => HttpResponse.json({ markingAvailable, marks })),
    http.get(`${API}/students/9/program-enrollments`, () => HttpResponse.json(programs)),
  );
}

describe('MirrorExternalPayerCard', () => {
  it('keeps the switch off with the reason required before marking and sends the whole student with one career', async () => {
    mockOverview([]);
    let body;
    server.use(http.put(`${API}/students/9/mirror-external-payer`, async ({ request }) => {
      body = await request.json();
      return HttpResponse.json(ACTIVE(1, null, null));
    }));
    const user = userEvent.setup();
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    await user.click(await screen.findByRole('switch', { name: 'Marcar como «Paga por fuera»' }));
    expect(screen.queryByLabelText('Alcance')).not.toBeInTheDocument();
    const submit = screen.getByRole('button', { name: 'Marcar' });
    expect(submit).toBeDisabled();
    await user.type(screen.getByLabelText('Motivo'), 'corto');
    expect(submit).toBeDisabled();
    await user.type(screen.getByLabelText('Motivo'), ' y ahora sí alcanza');
    await user.click(submit);

    await waitFor(() => expect(body).toEqual({ programEnrollmentId: null, reason: 'corto y ahora sí alcanza' }));
  });

  it('offers the career choice only when the student has more than one', async () => {
    mockOverview([], { programs: [{ id: 4, programName: 'Tecnicatura' }, { id: 5, programName: 'Profesorado' }] });
    const user = userEvent.setup();
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    await user.click(await screen.findByRole('switch', { name: 'Marcar como «Paga por fuera»' }));

    expect(screen.getByLabelText('Alcance')).toBeInTheDocument();
  });

  it('keeps the switch disabled, with the reason, when the active mark can only be ended by the director', async () => {
    mockOverview([ACTIVE(1, 4, 'Tecnicatura')]);
    server.use(permissionsOf(() => ['administrativo']));
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    const quitar = await screen.findByRole('switch', { name: 'Quitar la marca «Paga por fuera»' });

    expect(quitar).toBeDisabled();
    expect(screen.getAllByText('Solo el ADMIN puede quitar la marca.').length).toBeGreaterThan(0);
  });

  it('asks which mark to remove when there are several active and sends the reason with the chosen mark', async () => {
    mockOverview([ACTIVE(1, 4, 'Tecnicatura'), ACTIVE(2, 5, 'Profesorado')]);
    let url;
    let body;
    server.use(http.delete(`${API}/students/9/mirror-external-payer/:markId`, async ({ request, params }) => {
      url = params.markId;
      body = await request.json();
      return HttpResponse.json({ ...ACTIVE(1, 4, 'Tecnicatura'), active: false });
    }));
    const user = userEvent.setup();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    await waitFor(() => expect(screen.getByRole('switch', { name: 'Quitar la marca «Paga por fuera»' })).toBeEnabled());
    await user.click(screen.getByRole('switch', { name: 'Quitar la marca «Paga por fuera»' }));
    expect(screen.getByLabelText('Marca a quitar')).toBeInTheDocument();
    await user.type(screen.getByLabelText('Motivo'), 'Pasó a pagar con el instituto');
    await user.click(screen.getByRole('button', { name: 'Quitar marca' }));

    await waitFor(() => expect(url).toBe('1'));
    expect(body).toEqual({ reason: 'Pasó a pagar con el instituto' });
  });

  it('shows a read-only history with a notice and no switch when billing is full', async () => {
    mockOverview([ENDED], { markingAvailable: false });
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    expect(await screen.findByText('No aplica con facturación activa.')).toBeInTheDocument();
    expect(screen.queryByRole('switch')).not.toBeInTheDocument();
    expect(screen.getAllByText('Convenio con la obra social').length).toBeGreaterThan(0);
  });

  it('shows the error of a failed save inside the dialog and keeps the reason', async () => {
    mockOverview([]);
    server.use(http.put(`${API}/students/9/mirror-external-payer`, () =>
      HttpResponse.json(errorBody('MIRROR_PAYER_ALREADY_MARKED'), { status: 409 })));
    const user = userEvent.setup();
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    await user.click(await screen.findByRole('switch', { name: 'Marcar como «Paga por fuera»' }));
    await user.type(screen.getByLabelText('Motivo'), 'Paga por transferencia');
    await user.click(screen.getByRole('button', { name: 'Marcar' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('El alumno ya está marcado con ese alcance.');
    expect(screen.getByLabelText('Motivo')).toHaveValue('Paga por transferencia');
  });
});

describe('MirrorExternalPayerCard help', () => {
  it('opens the effects explanation from the card help button with the keyboard', async () => {
    mockOverview([]);
    const user = userEvent.setup();
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    const help = await screen.findByRole('button', { name: 'Más información' });
    await user.tab();
    while (document.activeElement !== help && document.activeElement !== document.body) await user.tab();
    expect(help).toHaveFocus();
    await user.keyboard('{Enter}');

    expect(await screen.findByText(MIRROR_EXTERNAL_PAYER_HELP)).toBeVisible();
    expect(MIRROR_EXTERNAL_PAYER_HELP).toContain('no genera ni bloquea deuda');
    await user.keyboard('{Escape}');
    await waitFor(() => expect(screen.queryByText(MIRROR_EXTERNAL_PAYER_HELP)).not.toBeInTheDocument());
  });

  it('opens the same explanation from the dialog help button with the keyboard', async () => {
    mockOverview([]);
    const user = userEvent.setup();
    renderWithProviders(<MirrorExternalPayerCard studentId={9} />);

    await user.click(await screen.findByRole('switch', { name: 'Marcar como «Paga por fuera»' }));
    const dialog = await screen.findByRole('dialog');
    const help = within(dialog).getByRole('button', { name: 'Más información' });
    help.focus();
    await user.keyboard('{Enter}');

    expect(await screen.findByText(MIRROR_EXTERNAL_PAYER_HELP)).toBeVisible();
  });
});

describe('FinancieroTab with the mirror marking', () => {
  it('shows only the card and calls no billing endpoint when billing is off', async () => {
    mockOverview([]);
    const billingCalls = [];
    server.use(
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('OFF'))),
      http.get(`${API}/students/9/refunds`, () => { billingCalls.push('refunds'); return HttpResponse.json([]); }),
      http.get(`${API}/students/9/debt-block-exceptions`, () => { billingCalls.push('debt-block'); return HttpResponse.json([]); }),
    );
    renderWithProviders(<FinancieroTab studentId={9} puedeHabilitar roleBase="administrativo" />);

    expect(await screen.findByRole('switch', { name: 'Marcar como «Paga por fuera»' })).toBeInTheDocument();
    expect(billingCalls).toEqual([]);
  });

  it('gives the preceptor only the pill, with no reason, history or switch', async () => {
    server.use(
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('MIRROR'))),
      http.get(`${API}/students/9/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: true })),
    );
    renderWithProviders(<FinancieroTab studentId={9} roleBase="preceptor" />);

    const section = await screen.findByLabelText('Situación de pago');
    expect(await within(section).findByText('Paga por fuera')).toBeInTheDocument();
    expect(screen.queryByRole('switch')).not.toBeInTheDocument();
    expect(screen.queryByText('Historial de marcas')).not.toBeInTheDocument();
  });
});

describe('PaidExternallyPill', () => {
  it('renders nothing when the student is not marked', async () => {
    const { container } = renderWithProviders(<PaidExternallyPill studentId={9} />);
    await waitFor(() => expect(container).toBeEmptyDOMElement());
  });
});
