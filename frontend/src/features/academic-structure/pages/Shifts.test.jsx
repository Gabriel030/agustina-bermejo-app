import { describe, expect, it } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Shifts } from './Shifts';

const API = 'http://localhost:8080';

const RANGES = [
  { shift: 'MORNING', startTime: '08:00:00', endTime: '12:00:00', active: true },
  { shift: 'AFTERNOON', startTime: '14:00:00', endTime: '18:00:00', active: true },
  { shift: 'EVENING', startTime: '18:30:00', endTime: '22:00:00', active: true },
];

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/director/turnos" element={<Shifts />} />
    </Routes>,
    { route: '/director/turnos' },
  );
}

describe('Shifts', () => {
  it('showsEachShiftWithItsRangeAndModuleCount', async () => {
    server.use(http.get(`${API}/shift-ranges`, () => HttpResponse.json(RANGES)));
    renderPage();

    expect(await screen.findByRole('switch', { name: /Mañana/ })).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: /Tarde/ })).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: /Noche/ })).toBeInTheDocument();
    expect(screen.getAllByText(/módulos de 40 min/)).toHaveLength(3);
    expect(screen.getByRole('img', { name: /Vista previa/ })).toBeInTheDocument();
  });

  it('blocksReviewWhenAllShiftsAreTurnedOff', async () => {
    server.use(http.get(`${API}/shift-ranges`, () => HttpResponse.json(RANGES)));
    const user = userEvent.setup();
    renderPage();
    await screen.findByRole('switch', { name: /Mañana/ });

    for (const label of ['Mañana', 'Tarde', 'Noche']) {
      await user.click(screen.getByRole('switch', { name: new RegExp(label) }));
    }

    expect(screen.getByText('Tiene que haber al menos un turno activado.')).toBeInTheDocument();
  });

  it('listsAffectedSectionsWhenTheServerBlocksTheChange', async () => {
    let received = null;
    server.use(
      http.get(`${API}/shift-ranges`, () => HttpResponse.json(RANGES)),
      http.put(`${API}/shift-ranges`, async ({ request }) => {
        received = await request.json();
        return HttpResponse.json(
          errorBody('SHIFT_CHANGE_LEAVES_SECTIONS_WITHOUT_SHIFT', {
            details: { sectionNames: ['Álgebra I – Comisión A', 'Historia – Comisión B'] },
          }),
          { status: 409 },
        );
      }),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByRole('switch', { name: /Mañana/ });

    await user.click(screen.getByRole('switch', { name: /Noche/ }));
    await user.click(screen.getByRole('button', { name: /Revisar/ }));
    await user.click(await screen.findByRole('button', { name: 'Confirmar y guardar' }));

    expect(await screen.findByText('Álgebra I – Comisión A')).toBeInTheDocument();
    expect(screen.getByText('Historia – Comisión B')).toBeInTheDocument();
    expect(screen.getByText(/Comisiones afectadas \(2\)/)).toBeInTheDocument();
    expect(received.ranges.find((range) => range.shift === 'EVENING').active).toBe(false);
    expect(screen.getByRole('button', { name: 'Confirmar y guardar' })).toBeInTheDocument();
  });

  it('savesAndReturnsToTheEditorOnSuccess', async () => {
    server.use(
      http.get(`${API}/shift-ranges`, () => HttpResponse.json(RANGES)),
      http.put(`${API}/shift-ranges`, () => HttpResponse.json(RANGES.map((range) => (range.shift === 'EVENING' ? { ...range, active: false } : range)))),
    );
    const user = userEvent.setup();
    renderPage();
    await screen.findByRole('switch', { name: /Mañana/ });

    await user.click(screen.getByRole('switch', { name: /Noche/ }));
    await user.click(screen.getByRole('button', { name: /Revisar/ }));
    await user.click(await screen.findByRole('button', { name: 'Confirmar y guardar' }));

    await waitFor(() => expect(screen.queryByRole('button', { name: 'Confirmar y guardar' })).not.toBeInTheDocument());
  });
});
