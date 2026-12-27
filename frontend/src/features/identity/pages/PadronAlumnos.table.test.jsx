import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PadronAlumnos } from './PadronAlumnos';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { roles: ['ADMINISTRATIVO'] } }),
}));

const API = 'http://localhost:8080';

function student(id) {
  return {
    id,
    personId: id + 100,
    nombre: `Alumno${id}`,
    apellido: 'Prueba',
    dni: String(30000000 + id),
    username: `u${id}`,
    email: `a${id}@demo.test`,
    onboardingStatus: 'CONFIRMADO',
    status: 'ACTIVE',
    emailVerified: true,
    attendanceRisk: 'NONE',
    missingRequiredDocuments: [],
    cohortCodes: ['2024-1C'],
  };
}

beforeEach(() => {
  server.use(
    http.get(`${API}/students/cohort-codes`, () => HttpResponse.json(['2024-1C'])),
    http.get(`${API}/prospects`, ({ request }) => {
      const size = Number(new URL(request.url).searchParams.get('size'));
      return HttpResponse.json({ items: [], page: 0, size, totalElements: 7 });
    }),
    http.get(`${API}/students`, ({ request }) => {
      const params = new URL(request.url).searchParams;
      const size = Number(params.get('size'));
      const total = params.get('status') === 'DELETED' ? 3 : 14;
      const items = Array.from({ length: Math.min(size, total) }, (_, index) => student(index + 1));
      return HttpResponse.json({ items, page: Number(params.get('page')), size, totalElements: total });
    }),
  );
});

describe('PadronAlumnos table', () => {
  it('shows the header with its subtitle and the counters of every state', async () => {
    renderWithProviders(<PadronAlumnos />);

    expect(await screen.findByRole('heading', { level: 1, name: 'Alumnos' })).toBeInTheDocument();
    expect(screen.getByText('Padrón de alumnos del instituto.')).toBeInTheDocument();
    expect(await within(screen.getByRole('button', { name: /Activos/ })).findByText('14')).toBeInTheDocument();
    expect(within(screen.getByRole('button', { name: /Prospectos/ })).getByText('7')).toBeInTheDocument();
    expect(within(screen.getByRole('button', { name: /Bajas/ })).getByText('3')).toBeInTheDocument();
  });

  it('lists ten students per page with the range footer and the standard columns', async () => {
    renderWithProviders(<PadronAlumnos />);

    expect(await screen.findByText(/Mostrando 1–10 de 14/)).toBeInTheDocument();
    ['Alumno', 'Legajo', 'Carrera', 'Cohorte', 'Alertas'].forEach((name) => {
      expect(screen.getByRole('columnheader', { name: new RegExp(name) })).toBeInTheDocument();
    });
    expect(screen.getAllByRole('row')).toHaveLength(11);
    expect(screen.getAllByText('Sin alertas')).toHaveLength(10);
  });
});
