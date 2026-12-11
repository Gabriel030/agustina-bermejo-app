import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DocenteConfiguracionEvaluacion } from './DocenteConfiguracionEvaluacion';

const API = 'http://localhost:8080';

const LATE_CONFIG = {
  id: 1,
  status: 'DRAFT',
  canEdit: true,
  canSubmit: true,
  submissionWouldBeLate: true,
  submittedAfterDeadline: false,
  evaluationConfigDeadline: '2027-03-16',
  termStartDate: '2027-03-15T00:00:00',
  termEndDate: '2027-12-10T00:00:00',
  examCountExpected: 2,
  hasFinal: true,
  tpCount: 1,
  tp1DueDate: '2027-04-09',
  exam1Date: '2027-12-02',
  exam2Date: '2027-12-03',
  finalCall1Date: '2027-12-06',
  finalCall2Date: '2027-12-07',
};

function renderConfig(overrides) {
  server.use(
    http.get(`${API}/me/section-evaluation-configs/49`, () => HttpResponse.json({ ...LATE_CONFIG, ...overrides })),
    http.get(`${API}/*`, () => HttpResponse.json([])),
  );
  renderWithProviders(
    <Routes>
      <Route path="/docente/mis-comisiones/:sectionId/configuracion" element={<DocenteConfiguracionEvaluacion />} />
    </Routes>,
    { route: '/docente/mis-comisiones/49/configuracion' },
  );
}

describe('DocenteConfiguracionEvaluacion — late submission and dates', () => {
  it('warns about the expired deadline and still allows sending a complete draft', async () => {
    renderConfig({});

    expect(await screen.findByText(/El plazo venció el 16\/03\. Podés enviarla igual/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Enviar a aprobación' })).toBeEnabled();
  });

  it('does not warn while the submission is on time', async () => {
    renderConfig({ submissionWouldBeLate: false });

    expect(await screen.findByRole('button', { name: 'Enviar a aprobación' })).toBeEnabled();
    expect(screen.queryByText(/El plazo venció/)).not.toBeInTheDocument();
  });

  it('marks a Sunday and a final call that is not after the last exam on their fields', async () => {
    renderConfig({ finalCall1Date: '2027-12-03', finalCall2Date: '2027-12-05' });

    expect(await screen.findByText('El final tiene que ser posterior al último parcial (03/12).')).toBeInTheDocument();
    expect(screen.getByText('Es domingo. Elegí otro día.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Enviar a aprobación' })).toBeDisabled();
  });

  it('opens the calendar on the page of the earliest loaded date', async () => {
    renderConfig({ tpCount: 1, tp1DueDate: '2027-09-09' });

    expect(await screen.findByText(/página 2\/2/)).toBeInTheDocument();
  });
});
