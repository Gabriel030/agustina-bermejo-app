import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { axe } from '@/test/axe';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CursoWizard } from './CursoWizard';
import { termFixture } from '@/test/fixtures/terms';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

async function fillWizard(user) {
  server.use(http.get(`${API}/terms`, () => HttpResponse.json([termFixture({ id: 4, year: 2027, description: 'Anual' })])));
  const view = renderWithProviders(<CursoWizard />);
  await user.type(screen.getByLabelText(/Nombre del curso/), 'Excel avanzado');
  await screen.findByRole('option', { name: '2027 — Anual' });
  await user.selectOptions(screen.getByLabelText(/Período académico/), '4');
  await user.type(screen.getByLabelText(/Cupo/), '20');
  await user.type(screen.getByLabelText(/Cuota mensual/), '15000');
  await user.selectOptions(screen.getByLabelText(/Categoría/), 'TECHNOLOGY');
  await user.click(screen.getByRole('button', { name: 'Buscar preceptor' }));
  await user.click(await screen.findByRole('option', { name: /Marcela Quiroga/ }));
  await user.click(screen.getByRole('button', { name: 'Listo' }));
  await user.click(screen.getByRole('button', { name: 'Continuar' }));
  await user.type(await screen.findByLabelText(/Duración \(meses\)/), '3');
  return view;
}

describe('CursoWizard form', () => {
  it('associates every label with its control in both steps and has no axe violations', async () => {
    const user = userEvent.setup();
    const { container } = await fillWizard(user);

    expect(screen.getByLabelText(/^Horario/)).toBeInTheDocument();
    expect(screen.getByLabelText(/^Inicio de inscripción/)).toBeInTheDocument();
    expect(screen.getByLabelText(/^Cierre de inscripción/)).toBeInTheDocument();
    expect(container.querySelector('.grid-cols-2:not(.sm\\:grid-cols-2)')).toBeNull();
    expect(await axe(container)).toHaveNoViolations();
  });

  it('marks the first step fields that are missing', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/terms`, () => HttpResponse.json([])));
    renderWithProviders(<CursoWizard />);

    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(screen.getByLabelText(/Nombre del curso/)).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByLabelText(/Período académico/)).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByLabelText(/Cupo/)).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByLabelText(/Cuota mensual/)).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByText('Corregí los 6 campos marcados para continuar.')).toBeInTheDocument();
  });
});
