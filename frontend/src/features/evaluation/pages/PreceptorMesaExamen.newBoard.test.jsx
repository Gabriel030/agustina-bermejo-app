import { describe, expect, it } from 'vitest';
import { permissionsOf } from '@/test/mocks/rolePermissions';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PreceptorMesaExamen } from './PreceptorMesaExamen';

const API = 'http://localhost:8080';

globalThis.ResizeObserver ??= class {
  observe() {}
  unobserve() {}
  disconnect() {}
};

function renderList(role, route = '/preceptor/mesas-de-examen') {
  server.use(permissionsOf(() => [role]));
  server.use(http.get(`${API}/exam-boards`, () => HttpResponse.json([])));
  return renderWithProviders(<PreceptorMesaExamen role={role} />, { route });
}

describe('PreceptorMesaExamen new board entry', () => {
  it.each(['preceptor', 'administrativo', 'director'])('showsTheNewBoardLinkToTheCreationScreenFor%s', async (role) => {
    renderList(role);

    expect(await screen.findByRole('link', { name: 'Nuevo llamado' })).toHaveAttribute('href', '/preceptor/mesas-de-examen/nuevo');
  });

  it('keepsTheLinkInsideTheCurrentRoleArea', async () => {
    renderList('director', '/director/mesas-de-examen');

    expect(await screen.findByRole('link', { name: 'Nuevo llamado' })).toHaveAttribute('href', '/director/mesas-de-examen/nuevo');
  });

  it('hidesTheNewBoardLinkFromTeachers', async () => {
    renderList('docente');

    expect(await screen.findByText('Todavía no hay mesas de examen')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Nuevo llamado' })).not.toBeInTheDocument();
  });
});
