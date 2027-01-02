import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { writeTabRole } from '@/lib/activeRole';
import { CourseEditionsTable } from './CourseEditionsTable';

beforeEach(() => writeTabRole('PRECEPTOR'));

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['PRECEPTOR'] } }) }));

const API = 'http://localhost:8080';

function withPermissions(permissionCodes) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
  );
}

describe('course without sections', () => {
  it('offers to open the first section of that course', async () => {
    withPermissions(['academicstructure.manage_offering_cycle']);
    renderWithProviders(<CourseEditionsTable courseId="10" />);

    expect(await screen.findByRole('link', { name: 'Abrir la primera comisión' })).toHaveAttribute(
      'href',
      '/oferta-academica/nuevo-ciclo?courseId=10',
    );
  });

  it('says who opens sections when the user cannot', async () => {
    withPermissions([]);
    renderWithProviders(<CourseEditionsTable courseId="10" />);

    expect(await screen.findByText('Las abre Preceptoría o Dirección.')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Abrir la primera comisión' })).not.toBeInTheDocument();
  });
});
