import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Seguridad } from './Seguridad';

const API = 'http://localhost:8080';
const CODES = ['AAAAA-BBBBB', 'CCCCC-DDDDD', 'EEEEE-FFFFF', 'GGGGG-HHHHH', 'JJJJJ-KKKKK', 'LLLLL-MMMMM', 'NNNNN-PPPPP', 'QQQQQ-RRRRR', 'SSSSS-TTTTT', 'UUUUU-VVVVV'];

function useStatus(status) {
  server.use(http.get(`${API}/platform/mfa`, () => HttpResponse.json(status)));
}

describe('Seguridad', () => {
  it('showsTheSecondFactorStatusAndTheRemainingRecoveryCodes', async () => {
    useStatus({ enabled: true, remainingRecoveryCodes: 6, totalRecoveryCodes: 10 });
    renderWithProviders(<Seguridad />);

    expect(await screen.findByText('activa')).toBeInTheDocument();
    expect(screen.getByText('Te quedan 6 de 10 códigos de recuperación.')).toBeInTheDocument();
  });

  it('explainsWhenTheInstallationDoesNotRequireTheSecondFactor', async () => {
    useStatus({ enabled: false, remainingRecoveryCodes: 0, totalRecoveryCodes: 0 });
    renderWithProviders(<Seguridad />);

    expect(await screen.findByText('no activada')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Generar códigos nuevos' })).not.toBeInTheDocument();
  });

  it('showsTheNewCodesOnceAfterRegeneratingWithAValidCode', async () => {
    useStatus({ enabled: true, remainingRecoveryCodes: 6, totalRecoveryCodes: 10 });
    server.use(http.post(`${API}/platform/mfa/recovery-codes/regenerate`, () => HttpResponse.json({ recoveryCodes: CODES })));
    const user = userEvent.setup();
    renderWithProviders(<Seguridad />);

    await user.type(await screen.findByLabelText('Código actual de la aplicación'), '123456');
    await user.click(screen.getByRole('button', { name: 'Generar códigos nuevos' }));

    expect(await screen.findByTestId('recovery-codes')).toHaveTextContent('AAAAA-BBBBB');
    expect(screen.getByText(/los anteriores ya no sirven/i)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Listo, ya los guardé' }));
    expect(screen.queryByTestId('recovery-codes')).not.toBeInTheDocument();
  });

  it('showsTheGenericErrorOnAWrongCode', async () => {
    useStatus({ enabled: true, remainingRecoveryCodes: 6, totalRecoveryCodes: 10 });
    server.use(http.post(`${API}/platform/mfa/recovery-codes/regenerate`, () => HttpResponse.json(errorBody('MFA_CODE_REJECTED'), { status: 400 })));
    const user = userEvent.setup();
    renderWithProviders(<Seguridad />);

    await user.type(await screen.findByLabelText('Código actual de la aplicación'), '000000');
    await user.click(screen.getByRole('button', { name: 'Generar códigos nuevos' }));

    expect(await screen.findByText('No pudimos verificar el código. Revisá el código y la hora de tu teléfono.')).toBeInTheDocument();
  });
});
