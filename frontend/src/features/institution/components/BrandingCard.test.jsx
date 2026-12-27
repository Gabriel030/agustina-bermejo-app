import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { BrandingCard } from './BrandingCard';

const BRANDING_URL = 'http://localhost:8080/institution/branding';
const ALL_LOADED = { light: true, dark: true, icon: true, version: 1 };

describe('BrandingCard', () => {
  it('offersRemovalOnlyOnTheOptionalDarkLogo', async () => {
    server.use(http.get(BRANDING_URL, () => HttpResponse.json(ALL_LOADED)));
    renderWithProviders(<BrandingCard />);

    expect(await screen.findByRole('button', { name: 'Quitar logo para fondo oscuro' })).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: /^Quitar/ })).toHaveLength(1);
  });

  it('asksForConfirmationBeforeRemovingTheDarkLogo', async () => {
    let removed = false;
    server.use(
      http.get(BRANDING_URL, () => HttpResponse.json(ALL_LOADED)),
      http.delete(`${BRANDING_URL}/DARK`, () => {
        removed = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<BrandingCard />);

    await user.click(await screen.findByRole('button', { name: 'Quitar logo para fondo oscuro' }));
    expect(removed).toBe(false);
    await user.click(screen.getByRole('button', { name: 'Quitar' }));

    await waitFor(() => expect(removed).toBe(true));
  });

  it('offersRetryWhenTheLogosFailToLoad', async () => {
    server.use(http.get(BRANDING_URL, () => HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: false, requestId: 'req-1' }, { status: 500 })));
    renderWithProviders(<BrandingCard />);

    expect(await screen.findByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
