import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { EmailVerificationNotice } from './EmailVerificationNotice';

const RESEND = 'http://localhost:8080/me/email-verification/resend';

describe('EmailVerificationNotice', () => {
  it('confirmsThatANewLinkWasSent', async () => {
    server.use(http.post(RESEND, () => new HttpResponse(null, { status: 204 })));
    renderWithProviders(<EmailVerificationNotice />);

    await userEvent.click(screen.getByRole('button', { name: 'Reenviar enlace' }));

    expect(await screen.findByRole('status')).toHaveTextContent('Te enviamos un enlace nuevo.');
  });

  it('offersARetryWhenTheLinkCannotBeSent', async () => {
    server.use(http.post(RESEND, () => new HttpResponse(null, { status: 500 })));
    renderWithProviders(<EmailVerificationNotice />);

    await userEvent.click(screen.getByRole('button', { name: 'Reenviar enlace' }));

    expect(await screen.findByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
