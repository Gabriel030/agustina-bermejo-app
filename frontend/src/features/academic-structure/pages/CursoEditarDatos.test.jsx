import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { takeContractDeviations } from '@/test/contract/withContract';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CursoEditarDatos } from './CursoEditarDatos';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

const COURSE = {
  id: 5,
  name: 'Primeros auxilios',
  capacity: 20,
  durationMonths: 3,
  price: { amount: '1000.00', currency: 'ARS' },
  teachingMode: 'ONLINE',
  schedule: 'Lunes 18hs',
  status: 'ACTIVE',
};

function renderPage() {
  renderWithProviders(
    <Routes>
      <Route path="/administrativo/gestion-academica/cursos/:id/editar" element={<CursoEditarDatos />} />
    </Routes>,
    { route: '/administrativo/gestion-academica/cursos/5/editar' },
  );
}

describe('CursoEditarDatos', () => {
  it('does not mount the form nor allow saving when the course fails to load, and retries', async () => {
    let puts = 0;
    let fail = true;
    server.use(
      http.get(`${API}/courses/5`, () => (fail ? new HttpResponse(null, { status: 500 }) : HttpResponse.json(COURSE))),
      http.put(`${API}/courses/5`, () => {
        puts += 1;
        return HttpResponse.json(COURSE);
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await screen.findByText('No pudimos cargar el curso');
    expect(screen.queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
    expect(puts).toBe(0);

    fail = false;
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    await screen.findByDisplayValue('Primeros auxilios');
    expect(screen.getByDisplayValue('Lunes 18hs')).toBeInTheDocument();
  });

  it('shows not found without retry when the course does not exist', async () => {
    server.use(http.get(`${API}/courses/5`, () => new HttpResponse(null, { status: 404 })));
    renderPage();
    await screen.findByText('No encontramos lo que buscabas');
    expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument();
  });

  it('preloads the course hours and saves them unchanged', async () => {
    let body = null;
    server.use(
      http.get(`${API}/courses/5`, () => HttpResponse.json({ ...COURSE, durationHours: 40 })),
      http.put(`${API}/courses/5`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(COURSE);
      }),
    );
    const user = userEvent.setup();
    renderPage();

    expect(await screen.findByLabelText(/^Carga horaria \(horas\)/)).toHaveValue(40);
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await vi.waitFor(() => expect(body).not.toBeNull());
    expect(body.durationHours).toBe(40);
    takeContractDeviations();
  });

  it('blocks saving and shows the error next to the field when the hours are invalid', async () => {
    let puts = 0;
    server.use(
      http.get(`${API}/courses/5`, () => HttpResponse.json(COURSE)),
      http.put(`${API}/courses/5`, () => {
        puts += 1;
        return HttpResponse.json(COURSE);
      }),
    );
    const user = userEvent.setup();
    renderPage();

    const field = await screen.findByLabelText(/^Carga horaria \(horas\)/);
    await user.type(field, '0');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText(/La carga horaria debe ser un número entero mayor que cero/)).toBeInTheDocument();
    expect(field).toHaveAttribute('aria-invalid', 'true');
    expect(puts).toBe(0);
  });

  it('preloads the sheet texts and saves the edited ones', async () => {
    let body = null;
    server.use(
      http.get(`${API}/courses/5`, () => HttpResponse.json({
        ...COURSE,
        awardedTitle: 'Operador',
        audienceAndOutcomes: 'Público actual',
        admissionRequirements: 'Requisitos actuales',
      })),
      http.put(`${API}/courses/5`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(COURSE);
      }),
    );
    const user = userEvent.setup();
    renderPage();

    const title = await screen.findByLabelText(/^Título que otorga/);
    expect(title).toHaveValue('Operador');
    expect(screen.getByLabelText(/^A quién va dirigido y qué se aprende/)).toHaveValue('Público actual');
    await user.clear(title);
    await user.type(title, 'Analista');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await vi.waitFor(() => expect(body).not.toBeNull());
    expect(body.awardedTitle).toBe('Analista');
    expect(body.audienceAndOutcomes).toBe('Público actual');
    expect(body.admissionRequirements).toBe('Requisitos actuales');
    takeContractDeviations();
  });

  it('sends an empty text to clear a sheet field', async () => {
    let body = null;
    server.use(
      http.get(`${API}/courses/5`, () => HttpResponse.json({ ...COURSE, admissionRequirements: 'Secundario completo' })),
      http.put(`${API}/courses/5`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(COURSE);
      }),
    );
    const user = userEvent.setup();
    renderPage();

    await user.clear(await screen.findByLabelText(/^Requisitos de admisión/));
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await vi.waitFor(() => expect(body).not.toBeNull());
    expect(body.admissionRequirements).toBe('');
    takeContractDeviations();
  });
});
