import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { examRightChangeHandler, examRightVersion, examRightVersionsHandler } from '@/test/mocks/examRightHandlers';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ExamRightTab } from './ExamRightTab';
import { describeExamRight, freeMonthsError } from './examRight';
import { permissionsOf } from '@/test/mocks/rolePermissions';

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['ADMINISTRATIVO'] } }) }));

describe('describeExamRight', () => {
  it('describes the rule in the three possible ways', () => {
    expect(describeExamRight({ issuanceEnabled: false, freeMonths: 6 })).toBe('No se emite al inscribirse');
    expect(describeExamRight({ issuanceEnabled: true, freeMonths: 0 })).toBe('Se cobra en cada inscripción');
    expect(describeExamRight({ issuanceEnabled: true, freeMonths: 1 })).toBe('Sin costo durante 1 mes');
  });

  it('rejects months outside the allowed range', () => {
    expect(freeMonthsError({ freeMonths: '121' })).not.toBeNull();
    expect(freeMonthsError({ freeMonths: '' })).not.toBeNull();
    expect(freeMonthsError({ freeMonths: '12' })).toBeNull();
  });
});

describe('ExamRightTab', () => {
  it('sends the reviewed rule', async () => {
    let sent;
    server.use(
      permissionsOf(() => ['ADMINISTRATIVO']),
      examRightVersionsHandler(() => HttpResponse.json([])),
      examRightChangeHandler(async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(examRightVersion(), { status: 200 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<ExamRightTab pricesMissing={0} onShowPrices={() => {}} />);

    await user.click(await screen.findByRole('button', { name: 'Configurar' }));
    await user.click(screen.getByRole('checkbox'));
    await user.clear(screen.getByLabelText('Meses sin costo desde que aprueba la cursada'));
    await user.type(screen.getByLabelText('Meses sin costo desde que aprueba la cursada'), '12');
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    expect(screen.getByRole('button', { name: 'Enviar al ADMIN' })).toBeDisabled();
    await user.type(screen.getByLabelText('Motivo del cambio (obligatorio)'), 'Acuerdo del consejo');
    await user.click(screen.getByRole('button', { name: 'Enviar al ADMIN' }));

    expect(await screen.findByRole('button', { name: 'Configurar' })).toBeInTheDocument();
    expect(sent.values).toEqual({ issuanceEnabled: true, freeMonths: 12 });
  });

  it('blocks a new change while a proposal is pending', async () => {
    server.use(permissionsOf(() => ['ADMINISTRATIVO']), examRightVersionsHandler(() => HttpResponse.json([examRightVersion({ status: 'PROPOSED' })])));
    renderWithProviders(<ExamRightTab pricesMissing={2} onShowPrices={() => {}} />);

    expect(await screen.findByRole('button', { name: 'Configurar' })).toBeDisabled();
    expect(screen.getByText('2 carreras sin precio de derecho de examen.')).toBeInTheDocument();
  });
});
