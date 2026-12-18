import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorAniosLectivos } from './DirectorAniosLectivos';
import { termFixture } from '@/test/fixtures/terms';

const API = 'http://localhost:8080';

describe('DirectorAniosLectivos', () => {
  it('preselects the first program and shows the subtitle and its lective years', async () => {
    server.use(
      http.get(`${API}/programs`, () => HttpResponse.json([{ id: 12, name: 'Tecnicatura en Redes' }])),
      http.get(`${API}/programs/12/year-billing-templates`, () => HttpResponse.json([{
        id: 3, programId: 12, termId: 7, recurringFeeInvoicesCount: 10, enrollmentFeeCount: 1, firstEnrollmentFeeMonth: 2,
      }])),
      http.get(`${API}/terms`, () => HttpResponse.json([termFixture({ id: 7, year: 2027 })])),
      http.get(`${API}/billing/configuration-alerts`, () => HttpResponse.json([])),
    );
    renderWithProviders(<DirectorAniosLectivos />);

    expect(await screen.findByRole('button', { name: 'Tecnicatura en Redes', pressed: true })).toBeInTheDocument();

    expect(await screen.findByRole('button', { name: /Configurar cobro de Año lectivo 2027/ })).toBeInTheDocument();
    expect(screen.getByText('Cómo se cobra la matrícula de cada carrera y qué bloquea si no se paga.')).toBeInTheDocument();
    expect(screen.queryByText(/Solo el director puede modificar/)).not.toBeInTheDocument();
  });
});
