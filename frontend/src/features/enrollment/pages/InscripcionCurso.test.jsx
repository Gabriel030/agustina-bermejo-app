import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { InscripcionCurso } from './InscripcionCurso';

const API = 'http://localhost:8080';

describe('InscripcionCurso', () => {
  it('says who opens the enrollment and where to ask when no edition is open', async () => {
    server.use(
      http.get(`${API}/courses/5`, () => HttpResponse.json({ id: 5, name: 'Inglés B1', registrationOpen: false, openEditions: [] })),
    );
    renderWithProviders(
      <Routes>
        <Route path="/catalogo/cursos/:id/inscribirme" element={<InscripcionCurso />} />
      </Routes>,
      { route: '/catalogo/cursos/5/inscribirme' },
    );

    expect(await screen.findByText('No hay comisiones con inscripción abierta')).toBeInTheDocument();
    expect(screen.getByText(/La inscripción la abre la Administración o la Dirección.*Consultá en Secretaría/)).toBeInTheDocument();
  });
});
