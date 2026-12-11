import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorDetalleCarrera } from './PreceptorDetalleCarrera';

const API = 'http://localhost:8080';

describe('PreceptorDetalleCarrera section code', () => {
  it('showsTheCodeOfTheProgramSection', async () => {
    server.use(
      http.get(`${API}/programs/6`, () => HttpResponse.json({ id: 6, name: 'Gestión Ambiental', totalYears: 3 })),
      http.get(`${API}/academic-offering-cycles`, () =>
        HttpResponse.json([
          { id: 15, status: 'APPROVED', termId: 7, termName: 'Ciclo lectivo 2027', programId: 6, programName: 'Gestión Ambiental', createdByName: 'Preceptor Demo' },
        ]),
      ),
      http.get(`${API}/academic-offering-cycles/15/sections`, () =>
        HttpResponse.json([
          {
            id: 31,
            name: 'Comisión A',
            code: 'GA01-2027A-01',
            subjectName: 'Ecología',
            status: 'ACTIVE',
            instructors: [],
            pendingApproval: false,
            capacity: 30,
            shift: 'EVENING',
            preceptors: [],
            slots: [],
          },
        ]),
      ),
    );

    renderWithProviders(
      <Routes>
        <Route path="/preceptor/oferta-academica/carreras/:programaId" element={<PreceptorDetalleCarrera />} />
      </Routes>,
      { route: '/preceptor/oferta-academica/carreras/6' },
    );

    expect(await screen.findByText('GA01-2027A-01')).toBeInTheDocument();
  });
});
