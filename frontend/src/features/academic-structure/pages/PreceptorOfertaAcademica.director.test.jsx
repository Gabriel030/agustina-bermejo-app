import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorOfertaAcademica } from './PreceptorOfertaAcademica';

const API = 'http://localhost:8080';

function useEmptyOffer() {
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json([])),
    http.get(`${API}/courses`, () => HttpResponse.json([])),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
  );
}

function renderOffer(route) {
  return renderWithProviders(
    <Routes>
      <Route path="/director/oferta-academica" element={<PreceptorOfertaAcademica />} />
      <Route path="/preceptor/oferta-academica" element={<PreceptorOfertaAcademica />} />
      <Route path="/director/gestion-academica/carreras/nueva" element={<div>Asistente de carrera</div>} />
    </Routes>,
    { route },
  );
}

describe('PreceptorOfertaAcademica primary action', () => {
  it('lets the director open the new program wizard', async () => {
    useEmptyOffer();
    renderOffer('/director/oferta-academica');
    await userEvent.click(await screen.findByRole('button', { name: 'Nueva carrera' }));
    expect(await screen.findByText('Asistente de carrera')).toBeInTheDocument();
  });

  it('keeps the cycle action for the preceptor', async () => {
    useEmptyOffer();
    renderOffer('/preceptor/oferta-academica');
    expect(await screen.findByRole('button', { name: 'Iniciar alta de ciclo' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Nueva carrera' })).not.toBeInTheDocument();
  });
});
