import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { writeTabRole } from '@/lib/activeRole';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CourseSheetPage } from './CourseSheetPage';

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['ADMINISTRATIVO'] } }) }));

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

beforeEach(() => writeTabRole('ADMINISTRATIVO'));

const API = 'http://localhost:8080';

function openSheet({ permissionCodes = ['academicstructure.manage_courses'], onSave } = {}) {
  server.use(
    http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })),
    http.get(`${API}/courses/5`, () => HttpResponse.json({ id: 5, name: 'Primeros auxilios', status: 'ACTIVE', visibleInCatalog: false })),
    http.get(`${API}/courses/5/subjects`, () => HttpResponse.json([])),
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
    ...(onSave ? [http.put(`${API}/courses/5/web-content`, onSave)] : []),
  );
  return renderWithProviders(
    <Routes>
      <Route path="/gestion-academica/cursos/:id" element={<CourseSheetPage />} />
    </Routes>,
    { route: '/gestion-academica/cursos/5' },
  );
}

const webCard = async () => within(await screen.findByRole('region', { name: 'Web' }));

async function editAndReview(user) {
  const card = await webCard();
  await user.click(await card.findByRole('button', { name: 'Editar contenido web' }));
  await user.type(card.getByLabelText('Frase corta'), 'Cuidar en casa');
  await user.type(card.getByLabelText('Dirección de la página'), 'primeros-auxilios');
  await user.click(card.getByRole('button', { name: /Preguntas frecuentes/ }));
  await user.click(card.getByRole('switch', { name: 'Mostrar en la web: Preguntas frecuentes' }));
  await user.click(card.getByRole('button', { name: 'Subir Preguntas frecuentes' }));
  await user.click(card.getByRole('button', { name: 'Revisar cambios' }));
  await user.click(screen.getByRole('button', { name: 'Siguiente' }));
  await user.click(screen.getByRole('button', { name: 'Aplicar cambios' }));
}

describe('CourseSheetPage web content', () => {
  it('saves the edited web content after reviewing the changes', async () => {
    const bodies = [];
    const user = userEvent.setup();
    openSheet({
      onSave: async ({ request }) => {
        const body = await request.json();
        bodies.push(body);
        return HttpResponse.json(body);
      },
    });

    await editAndReview(user);

    expect(await (await webCard()).findByText('Cuidar en casa')).toBeInTheDocument();
    expect(bodies).toEqual([{
      tagline: 'Cuidar en casa',
      slug: 'primeros-auxilios',
      featured: false,
      showSeats: false,
      howItIsStudied: null,
      practicePlaces: null,
      planNote: null,
      faqs: [],
      sections: [
        { key: 'HOW_IT_IS_STUDIED', visible: true },
        { key: 'STUDY_PLAN', visible: true },
        { key: 'FAQ', visible: false },
        { key: 'CERTIFICATE_AND_OUTCOMES', visible: true },
      ],
    }]);
  });

  it('explains that the page address is taken and keeps the changes', async () => {
    const user = userEvent.setup();
    openSheet({ onSave: () => HttpResponse.json({ code: 'COURSE_WEB_SLUG_TAKEN', retryable: false }, { status: 409 }) });

    await editAndReview(user);

    expect(await screen.findByRole('alert')).toHaveTextContent('Otro curso ya usa esa dirección de página');
    expect(screen.getByRole('button', { name: 'Aplicar cambios' })).toBeInTheDocument();
  });

  it('blocks the review while the page address has invalid characters', async () => {
    const user = userEvent.setup();
    openSheet();
    const card = await webCard();

    await user.click(await card.findByRole('button', { name: 'Editar contenido web' }));
    await user.type(card.getByLabelText('Dirección de la página'), 'Curso Nuevo');

    expect(card.getByText('Usá minúsculas sin acentos, números y guiones.')).toBeInTheDocument();
    expect(card.getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();
  });

  it('hides the web content from people who cannot manage courses', async () => {
    openSheet({ permissionCodes: ['academicstructure.change_course_status'] });

    await screen.findByRole('region', { name: 'Publicación' });

    expect(screen.queryByRole('region', { name: 'Web' })).not.toBeInTheDocument();
  });
});
