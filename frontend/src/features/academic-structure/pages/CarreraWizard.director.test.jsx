import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CarreraWizard } from './CarreraWizard';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('DIRECTOR'));

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const createProgram = vi.hoisted(() => ({ mutateAsync: vi.fn(), isPending: false }));

vi.mock('@/features/academic-structure/hooks/usePrograms', () => ({
  useCreateProgram: () => createProgram,
}));
vi.mock('@/components/ui/toast-store', () => ({ toast: { success: vi.fn(), error: vi.fn() } }));

describe('CarreraWizard as director', () => {
  it('goes back to the offer and lands on the offer detail after creating', async () => {
    createProgram.mutateAsync.mockResolvedValue({ id: 77 });
    const user = userEvent.setup();
    renderWithProviders(
      <Routes>
        <Route path="/gestion-academica/carreras/nueva" element={<CarreraWizard />} />
        <Route path="/oferta-academica/carreras/:id" element={<div>Detalle de la carrera</div>} />
      </Routes>,
      { route: '/gestion-academica/carreras/nueva' },
    );
    expect(screen.getByRole('link', { name: /Oferta académica/ })).toHaveAttribute('href', '/oferta-academica');
    await user.type(screen.getByPlaceholderText('Ej. Licenciatura en Enfermería'), 'Enfermería');
    await user.type(screen.getByPlaceholderText('Ej. 3'), '3');
    await user.selectOptions(screen.getByLabelText(/Categoría/), 'TECHNOLOGY');
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await user.type(await screen.findByPlaceholderText('Ej. 180'), '180');
    await user.type(screen.getByPlaceholderText('Ej. 48000'), '48000');
    await user.type(screen.getByPlaceholderText('Ej. 95000'), '95000');
    await user.click(screen.getByRole('button', { name: 'Crear carrera' }));
    expect(await screen.findByText('Detalle de la carrera')).toBeInTheDocument();
  });

  it('shows the breadcrumb, the subtitle and a Cancelar action that returns to the offer', async () => {
    const user = userEvent.setup();
    renderWithProviders(
      <Routes>
        <Route path="/gestion-academica/carreras/nueva" element={<CarreraWizard />} />
        <Route path="/oferta-academica" element={<div>Listado de oferta</div>} />
      </Routes>,
      { route: '/gestion-academica/carreras/nueva' },
    );

    expect(screen.getByRole('navigation', { name: 'Ruta de navegación' })).toHaveTextContent('Oferta académica');
    expect(screen.getByText('Completá los datos de la carrera en dos pasos. Queda como borrador hasta que la actives.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Siguiente' })).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(await screen.findByText('Listado de oferta')).toBeInTheDocument();
  });
});
