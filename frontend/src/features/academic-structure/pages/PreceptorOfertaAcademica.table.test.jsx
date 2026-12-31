import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorOfertaAcademica } from './PreceptorOfertaAcademica';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

function programs(count) {
  return Array.from({ length: count }, (_, index) => ({ id: index + 1, name: `Tecnicatura ${String(index + 1).padStart(2, '0')}`, totalYears: 3 }));
}

function useOffers({ programList = [], courseList = [] }) {
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json(programList)),
    http.get(`${API}/courses`, () => HttpResponse.json(courseList)),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
  );
}

describe('PreceptorOfertaAcademica table', () => {
  it('shows the subtitle and the counters of each offer type', async () => {
    useOffers({ programList: programs(5), courseList: [{ id: 9, name: 'Curso X', durationMonths: 6 }] });
    renderWithProviders(<PreceptorOfertaAcademica />, { route: '/preceptor/oferta-academica' });
    expect(await screen.findByText('Carreras y cursos que ofrece el instituto, y sus ciclos.')).toBeInTheDocument();
    const group = await screen.findByRole('group', { name: 'Tipo de oferta' });
    expect(within(group).getByRole('button', { name: /Carreras/ })).toHaveTextContent('5');
    expect(within(group).getByRole('button', { name: /Cursos/ })).toHaveTextContent('1');
  });

  it('paginates ten rows per page with the range footer', async () => {
    useOffers({ programList: programs(14) });
    renderWithProviders(<PreceptorOfertaAcademica />, { route: '/preceptor/oferta-academica' });
    expect(await screen.findByText('Tecnicatura 10')).toBeInTheDocument();
    expect(screen.queryByText('Tecnicatura 11')).not.toBeInTheDocument();
    expect(screen.getByText(/Mostrando 1–10 de 14/)).toBeInTheDocument();
  });

  it('filters the rows with the short search box', async () => {
    useOffers({ programList: programs(14) });
    renderWithProviders(<PreceptorOfertaAcademica />, { route: '/preceptor/oferta-academica' });
    await screen.findByText('Tecnicatura 01');
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar carrera' }), 'Tecnicatura 12');
    expect(screen.getByText('Tecnicatura 12')).toBeInTheDocument();
    expect(screen.queryByText('Tecnicatura 01')).not.toBeInTheDocument();
  });

  it('switches to courses with the segmented control', async () => {
    useOffers({ programList: programs(2), courseList: [{ id: 9, name: 'Curso X', durationMonths: 6 }] });
    renderWithProviders(<PreceptorOfertaAcademica />, { route: '/preceptor/oferta-academica' });
    await screen.findByText('Tecnicatura 01');
    await userEvent.click(screen.getByRole('button', { name: /Cursos/ }));
    expect(await screen.findByText('Curso X')).toBeInTheDocument();
    expect(screen.queryByText('Tecnicatura 01')).not.toBeInTheDocument();
  });

  it('offers a column filter on the name column', async () => {
    useOffers({ programList: programs(3) });
    renderWithProviders(<PreceptorOfertaAcademica />, { route: '/preceptor/oferta-academica' });
    await screen.findByText('Tecnicatura 01');
    expect(screen.getByRole('button', { name: 'Filtrar por Carrera' })).toBeInTheDocument();
  });
});
