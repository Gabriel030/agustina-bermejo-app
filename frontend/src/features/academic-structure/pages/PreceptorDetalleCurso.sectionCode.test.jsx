import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorDetalleCurso } from './PreceptorDetalleCurso';

const API = 'http://localhost:8080';

describe('PreceptorDetalleCurso section code', () => {
  it('showsTheCodeOfTheCourseSection', async () => {
    server.use(
      http.get(`${API}/courses/10`, () => HttpResponse.json({ id: 10, name: 'Community Manager', durationMonths: 4 })),
      http.get(`${API}/academic-offering-cycles`, () =>
        HttpResponse.json([
          { id: 22, status: 'APPROVED', termId: 7, termName: 'Ciclo lectivo 2027', courseId: 10, createdByName: 'Preceptor Demo' },
        ]),
      ),
      http.get(`${API}/academic-offering-cycles/22/sections`, () =>
        HttpResponse.json([
          {
            id: 15,
            name: 'Comisión A',
            code: 'CM10-2027A-01',
            subjectName: 'Community Manager',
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
        <Route path="/preceptor/oferta-academica/cursos/:cursoId" element={<PreceptorDetalleCurso />} />
      </Routes>,
      { route: '/preceptor/oferta-academica/cursos/10' },
    );

    expect(await screen.findByText('CM10-2027A-01')).toBeInTheDocument();
  });
});
