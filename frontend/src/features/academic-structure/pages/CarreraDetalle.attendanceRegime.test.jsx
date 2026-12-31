import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CarreraDetalle } from './CarreraDetalle';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';
const PROGRAM = { id: 9, name: 'Enfermería', status: 'ACTIVE', totalYears: 3, visibleInCatalog: false };

function mount() {
  server.use(
    http.get(`${API}/programs/9`, () => HttpResponse.json(PROGRAM)),
    http.get(`${API}/programs/9/subjects`, () => HttpResponse.json([])),
  );
  return renderWithProviders(
    <Routes>
      <Route path="/administrativo/gestion-academica/carreras/:id" element={<CarreraDetalle />} />
    </Routes>,
    { route: '/administrativo/gestion-academica/carreras/9' },
  );
}

describe('CarreraDetalle — attendance regime', () => {
  it('showsTheAttendanceRegimeInReadOnlyMode', async () => {
    mount();

    expect(await screen.findByText('El régimen lo define la Dirección.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /guardar/i })).not.toBeInTheDocument();
  });
});
