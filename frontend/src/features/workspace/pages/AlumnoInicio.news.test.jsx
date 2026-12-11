import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { installFixedClock } from '@/test/fixedClock';
import { errorBody } from '@/test/fixtures/errors';
import { studentHomeHandlers } from '@/test/fixtures/studentHome';
import { myNewsItem } from '@/test/mocks/newsItemHandlers';
import { AlumnoInicio } from '@/features/workspace/pages/AlumnoInicio';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Lucía', apellido: 'Fernández' } }),
}));

const API = 'http://localhost:8080';

installFixedClock({ now: '2026-11-21T12:00:00-03:00' });

function mountHome(newsResponse) {
  server.use(
    http.get(`${API}/me/announcements`, () => HttpResponse.json([])),
    http.get(`${API}/me/news-items`, () => newsResponse),
    ...studentHomeHandlers(),
  );
  return renderWithProviders(
    <Routes>
      <Route path="/alumno/inicio" element={<AlumnoInicio />} />
    </Routes>,
    { route: '/alumno/inicio' },
  );
}

describe('AlumnoInicio — carrusel de novedades', () => {
  it('showsThePublishedNewsAboveTheRestOfThePanel', async () => {
    mountHome(HttpResponse.json([myNewsItem()]));
    const carousel = await screen.findByRole('region', { name: 'Novedades del instituto' });
    const identity = await screen.findByRole('heading', { level: 1, name: 'Lucía Fernández' });
    expect(carousel.compareDocumentPosition(identity) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(screen.getByRole('heading', { level: 2, name: 'Muestra anual de producciones' })).toBeInTheDocument();
  });

  it('takesNoSpaceWhenThereAreNoPublishedNews', async () => {
    mountHome(HttpResponse.json([]));
    expect(await screen.findByRole('heading', { level: 1, name: 'Lucía Fernández' })).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Novedades del instituto' })).not.toBeInTheDocument();
  });

  it('keepsThePanelWorkingWhenTheNewsFail', async () => {
    mountHome(HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }));
    expect(await screen.findByRole('heading', { level: 1, name: 'Lucía Fernández' })).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Novedades del instituto' })).not.toBeInTheDocument();
  });
});
