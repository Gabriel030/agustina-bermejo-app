import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { ReportCatalogPage } from '@/features/reports/pages/ReportCatalogPage';

const API = 'http://localhost:8080';

function renderPage() {
  return renderWithProviders(<ReportCatalogPage />);
}

describe('ReportCatalogPage', () => {
  it('shows a loading state before the catalog arrives', () => {
    renderPage();
    expect(screen.getByRole('status', { name: 'Cargando reportes' })).toBeInTheDocument();
  });

  it('lists the report categories with their entries and status', async () => {
    renderPage();

    expect(await screen.findByRole('heading', { name: 'Alumnos' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Estadísticas' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Inasistencias' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Situación académica' })).toBeInTheDocument();
    expect(screen.getAllByText('Disponible')).toHaveLength(3);
    expect(screen.getByText('4')).toBeInTheDocument();
    expect(screen.getByText('Nómina de alumnos')).toBeInTheDocument();
    expect(screen.getAllByText('Próximamente')).toHaveLength(6);
  });

  it('explains the missing permission when the catalog is forbidden', async () => {
    server.use(http.get(`${API}/reports/catalog`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No tenés permiso para ver los reportes');
    expect(screen.getByText('Pedile acceso a Dirección.')).toBeInTheDocument();
  });

  it('offers a retry when the catalog fails and loads it on retry', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/reports/catalog`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }), { once: true }));
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar los reportes. Probá de nuevo.');
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByRole('heading', { name: 'Alumnos' })).toBeInTheDocument();
  });
});
