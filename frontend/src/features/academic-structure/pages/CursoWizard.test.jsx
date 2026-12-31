import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Route, Routes } from 'react-router-dom';
import { CursoWizard } from './CursoWizard';
import { termFixture } from '@/test/fixtures/terms';
import { takeContractDeviations } from '@/test/contract/withContract';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

function mockTerms() {
  server.use(http.get(`${API}/terms`, () => HttpResponse.json([termFixture({ id: 4, year: 2027, description: 'Anual' })])));
}

async function completeCourseFirstStep(user) {
  await user.type(screen.getByPlaceholderText('Ej. Curso de Excel Avanzado'), 'Excel avanzado');
  await screen.findByRole('option', { name: '2027 — Anual' });
  await user.selectOptions(screen.getAllByRole('combobox')[0], '4');
  await user.type(screen.getByPlaceholderText('Ej. 30'), '20');
  await user.type(screen.getByPlaceholderText('Ej. 15000'), '15000');
  await user.selectOptions(screen.getByLabelText(/Categoría/), 'TECHNOLOGY');
  await user.click(screen.getByRole('button', { name: 'Buscar preceptor' }));
  await user.click(await screen.findByRole('option', { name: /Marcela Quiroga/ }));
  await user.click(screen.getByRole('button', { name: 'Listo' }));
  await user.click(screen.getByRole('button', { name: 'Continuar' }));
}

describe('CursoWizard', () => {
  it('does not move to the second step without a positive monthly fee', async () => {
    const user = userEvent.setup();
    mockTerms();
    renderWithProviders(<CursoWizard />);
    await user.type(screen.getByPlaceholderText('Ej. Curso de Excel Avanzado'), 'Excel avanzado');
    await screen.findByRole('option', { name: '2027 — Anual' });
    await user.selectOptions(screen.getAllByRole('combobox')[0], '4');
    await user.type(screen.getByPlaceholderText('Ej. 30'), '20');

    await user.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(screen.getByText(/La cuota es obligatoria y debe ser mayor que cero/)).toBeInTheDocument();

    await user.type(screen.getByPlaceholderText('Ej. 15000'), '0');
    await user.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(screen.getByText(/La cuota debe ser mayor que cero/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Crear curso' })).not.toBeInTheDocument();
  });

  it('marks the current step and lets the user go back to a visited step', async () => {
    const user = userEvent.setup();
    mockTerms();
    renderWithProviders(<CursoWizard />);

    expect(screen.getByRole('button', { name: 'Datos básicos' })).toHaveAttribute('aria-current', 'step');

    await completeCourseFirstStep(user);

    expect(await screen.findByRole('button', { name: 'Detalle' })).toHaveAttribute('aria-current', 'step');
    const firstStep = screen.getByRole('button', { name: 'Datos básicos' });
    expect(firstStep).toBeEnabled();

    await user.click(firstStep);

    expect(screen.getByPlaceholderText('Ej. Curso de Excel Avanzado')).toHaveValue('Excel avanzado');
  });

  it('requires the duration in months before creating the course', async () => {
    let posted = false;
    server.use(
      http.post(`${API}/courses`, () => {
        posted = true;
        return HttpResponse.json({ id: 1 }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    mockTerms();
    renderWithProviders(<CursoWizard />);
    await completeCourseFirstStep(user);

    await user.click(await screen.findByRole('button', { name: 'Crear curso' }));

    expect(await screen.findByText('La duración en meses es obligatoria y tiene que ser al menos 1.')).toBeInTheDocument();
    expect(posted).toBe(false);
  });

  it('rejects a registration window that closes before it opens', async () => {
    let posted = false;
    server.use(
      http.post(`${API}/courses`, () => {
        posted = true;
        return HttpResponse.json({ id: 1 }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    mockTerms();
    const { container } = renderWithProviders(<CursoWizard />);
    await completeCourseFirstStep(user);

    await user.type(await screen.findByPlaceholderText('Ej. 3'), '3');
    const [start, end] = container.querySelectorAll('input[type="datetime-local"]');
    fireEvent.change(start, { target: { value: '2027-02-10T00:00' } });
    fireEvent.change(end, { target: { value: '2027-01-10T00:00' } });
    await user.click(screen.getByRole('button', { name: 'Crear curso' }));

    expect(await screen.findByText('El cierre de inscripción no puede ser anterior a la apertura.')).toBeInTheDocument();
    expect(posted).toBe(false);
  });

  it('requires a responsible preceptor before moving to the second step', async () => {
    const user = userEvent.setup();
    mockTerms();
    renderWithProviders(<CursoWizard />);
    await user.type(screen.getByPlaceholderText('Ej. Curso de Excel Avanzado'), 'Excel avanzado');
    await screen.findByRole('option', { name: '2027 — Anual' });
    await user.selectOptions(screen.getAllByRole('combobox')[0], '4');
    await user.type(screen.getByPlaceholderText('Ej. 30'), '20');
    await user.type(screen.getByPlaceholderText('Ej. 15000'), '15000');

    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(screen.getByText('Elegí al menos un preceptor.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Crear curso' })).not.toBeInTheDocument();
  });

  it('returns the director to the course detail inside the academic offer after creating it', async () => {
    server.use(http.post(`${API}/courses`, () => HttpResponse.json({ id: 9 }, { status: 201 })));
    const user = userEvent.setup();
    mockTerms();
    renderWithProviders(
      <Routes>
        <Route path="/gestion-academica/cursos/nueva" element={<CursoWizard />} />
        <Route path="/oferta-academica/cursos/:id" element={<div>Detalle del curso en oferta</div>} />
      </Routes>,
      { route: '/gestion-academica/cursos/nueva' },
    );
    await completeCourseFirstStep(user);
    await user.type(await screen.findByPlaceholderText('Ej. 3'), '3');
    await user.click(screen.getByRole('button', { name: 'Crear curso' }));

    expect(await screen.findByText('Detalle del curso en oferta')).toBeInTheDocument();
  });

  it('sends the chosen category when creating the course', async () => {
    const user = userEvent.setup();
    mockTerms();
    const requests = [];
    server.use(
      http.post(`${API}/courses`, async ({ request }) => {
        requests.push(await request.json());
        return HttpResponse.json({ id: 9 }, { status: 201 });
      }),
    );
    renderWithProviders(<CursoWizard />);
    await completeCourseFirstStep(user);
    await user.type(await screen.findByLabelText(/Duración \(meses\)/), '3');
    await user.click(screen.getByRole('button', { name: 'Crear curso' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0].area).toBe('TECHNOLOGY');
  });

  it('does not move to the second step without a category', async () => {
    const user = userEvent.setup();
    mockTerms();
    renderWithProviders(<CursoWizard />);
    await user.type(screen.getByPlaceholderText('Ej. Curso de Excel Avanzado'), 'Excel avanzado');
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('La categoría es obligatoria.')).toBeInTheDocument();
  });

  it('offers the director a way back to the academic offer', async () => {
    mockTerms();
    renderWithProviders(<CursoWizard />, { route: '/gestion-academica/cursos/nueva' });

    expect(screen.getByRole('link', { name: /Oferta académica/ })).toHaveAttribute('href', '/oferta-academica?tab=cursos');
  });

  it('sends the chosen responsible preceptors when creating the course', async () => {
    const user = userEvent.setup();
    mockTerms();
    const requests = [];
    server.use(
      http.post(`${API}/courses`, async ({ request }) => {
        requests.push(await request.json());
        return HttpResponse.json({ id: 9 }, { status: 201 });
      }),
    );
    renderWithProviders(<CursoWizard />);
    await completeCourseFirstStep(user);
    await user.type(await screen.findByLabelText(/Duración \(meses\)/), '3');
    await user.click(screen.getByRole('button', { name: 'Crear curso' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0].responsiblePreceptorIds).toEqual([31]);
    takeContractDeviations();
  });

  it('sends the sheet texts trimmed when they are filled in', async () => {
    const user = userEvent.setup();
    mockTerms();
    const requests = [];
    server.use(
      http.post(`${API}/courses`, async ({ request }) => {
        requests.push(await request.json());
        return HttpResponse.json({ id: 9 }, { status: 201 });
      }),
    );
    renderWithProviders(<CursoWizard />);
    await completeCourseFirstStep(user);
    await user.type(await screen.findByLabelText(/Duración \(meses\)/), '3');
    await user.type(screen.getByLabelText(/^Título que otorga/), '  Operador Contable ');
    await user.type(screen.getByLabelText(/^A quién va dirigido y qué se aprende/), 'Para quienes recién empiezan');
    await user.type(screen.getByLabelText(/^Requisitos de admisión/), 'Secundario completo');
    await user.click(screen.getByRole('button', { name: 'Crear curso' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0].awardedTitle).toBe('Operador Contable');
    expect(requests[0].audienceAndOutcomes).toBe('Para quienes recién empiezan');
    expect(requests[0].admissionRequirements).toBe('Secundario completo');
    takeContractDeviations();
  });

  it('does not send the sheet texts when they are left empty', async () => {
    const user = userEvent.setup();
    mockTerms();
    const requests = [];
    server.use(
      http.post(`${API}/courses`, async ({ request }) => {
        requests.push(await request.json());
        return HttpResponse.json({ id: 9 }, { status: 201 });
      }),
    );
    renderWithProviders(<CursoWizard />);
    await completeCourseFirstStep(user);
    await user.type(await screen.findByLabelText(/Duración \(meses\)/), '3');
    await user.click(screen.getByRole('button', { name: 'Crear curso' }));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0]).not.toHaveProperty('awardedTitle');
    expect(requests[0]).not.toHaveProperty('audienceAndOutcomes');
    expect(requests[0]).not.toHaveProperty('admissionRequirements');
  });
});
