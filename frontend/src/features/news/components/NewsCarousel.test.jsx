import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { myNewsItem } from '@/test/mocks/newsItemHandlers';
import { NewsCarousel } from '@/features/news';

const API = 'http://localhost:8080';

function mountCarousel(response) {
  server.use(http.get(`${API}/me/news-items`, () => response));
  return renderWithProviders(
    <>
      <NewsCarousel />
      <p>Resto del panel</p>
    </>,
  );
}

describe('NewsCarousel', () => {
  it('reservesSpaceWhileTheRequestIsPending', async () => {
    let release;
    const gate = new Promise((resolve) => {
      release = resolve;
    });
    server.use(http.get(`${API}/me/news-items`, async () => {
      await gate;
      return HttpResponse.json([]);
    }));
    const { container } = renderWithProviders(<NewsCarousel />);
    expect(container.querySelector('.skeleton-shimmer')).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Novedades del instituto' })).not.toBeInTheDocument();
    release();
    await waitFor(() => expect(container.querySelector('.skeleton-shimmer')).not.toBeInTheDocument());
  });

  it('rendersNothingWhenThereAreNoPublishedItems', async () => {
    mountCarousel(HttpResponse.json([]));
    expect(await screen.findByText('Resto del panel')).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole('region', { name: 'Novedades del instituto' })).not.toBeInTheDocument());
  });

  it('rendersNothingAndKeepsThePanelWhenTheRequestFails', async () => {
    mountCarousel(HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }));
    expect(await screen.findByText('Resto del panel')).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Novedades del instituto' })).not.toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('showsASingleItemWithoutControls', async () => {
    mountCarousel(HttpResponse.json([myNewsItem()]));
    expect(await screen.findByRole('heading', { level: 2, name: 'Muestra anual de producciones' })).toBeInTheDocument();
    expect(screen.getByText('Viernes 18 a las 19:00 en el auditorio. Entrada libre.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /diapositiva/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /rotación automática/i })).not.toBeInTheDocument();
  });

  it('showsControlsForSeveralItemsAndAdvancesWithTheNextButton', async () => {
    const user = userEvent.setup();
    mountCarousel(HttpResponse.json([myNewsItem({ id: 1 }), myNewsItem({ id: 2, title: 'Inscripciones abiertas', body: 'Hasta el 20 de diciembre.' })]));
    expect(await screen.findByRole('button', { name: 'Diapositiva siguiente' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Pausar rotación automática/ })).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: /Ir a la diapositiva/ })).toHaveLength(2);

    await user.click(screen.getByRole('button', { name: 'Diapositiva siguiente' }));
    expect(screen.getByRole('heading', { level: 2, name: 'Inscripciones abiertas' })).toBeVisible();
  });

  it('navigatesWithTheKeyboardArrows', async () => {
    const user = userEvent.setup();
    mountCarousel(HttpResponse.json([myNewsItem({ id: 1 }), myNewsItem({ id: 2, title: 'Inscripciones abiertas', body: 'Texto.' })]));
    await user.click(await screen.findByRole('button', { name: 'Diapositiva siguiente' }));
    await user.click(screen.getByRole('button', { name: 'Diapositiva anterior' }));
    expect(screen.getByRole('heading', { level: 2, name: 'Muestra anual de producciones' })).toBeVisible();
    await user.keyboard('{ArrowRight}');
    expect(screen.getByRole('heading', { level: 2, name: 'Inscripciones abiertas' })).toBeVisible();
  });

  it('linksToAnInternalPathInTheSameTab', async () => {
    mountCarousel(HttpResponse.json([myNewsItem({ linkUrl: '/alumno/calendario' })]));
    const link = await screen.findByRole('link', { name: 'Ver más: Muestra anual de producciones' });
    expect(link).toHaveAttribute('href', '/alumno/calendario');
    expect(link).not.toHaveAttribute('target');
  });

  it('opensASecureExternalLinkInANewTabWithoutOpenerAccess', async () => {
    mountCarousel(HttpResponse.json([myNewsItem({ linkUrl: 'https://agustinabermejo.edu.ar/muestra' })]));
    const link = await screen.findByRole('link', { name: /Ver más: Muestra anual de producciones/ });
    expect(link).toHaveAttribute('href', 'https://agustinabermejo.edu.ar/muestra');
    expect(link).toHaveAttribute('target', '_blank');
    expect(link).toHaveAttribute('rel', 'noopener noreferrer');
  });

  it('showsNoLinkWhenTheItemHasNone', async () => {
    mountCarousel(HttpResponse.json([myNewsItem()]));
    await screen.findByRole('heading', { level: 2, name: 'Muestra anual de producciones' });
    expect(screen.queryByRole('link')).not.toBeInTheDocument();
  });
});
