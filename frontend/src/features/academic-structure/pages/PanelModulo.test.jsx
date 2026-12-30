import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PanelModulo } from './PanelModulo';

const auth = vi.hoisted(() => ({ roles: ['DIRECTOR'] }));
vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: auth.roles } }) }));

const API = 'http://localhost:8080';

const CREATED = {
  id: 77, courseId: 5, name: 'Introducción', sortOrder: 1, status: 'ACTIVE', weeklyWorkload: 2,
  gradingRuleSetId: null, evaluationSchemeId: null, periodType: null, gradePublicationCircuit: 'DIRECT',
};

async function addModule(user) {
  await user.type(screen.getByLabelText(/Nombre/), 'Introducción');
  await user.type(screen.getByLabelText(/Hs. semanales/), '2');
  await user.type(screen.getByLabelText(/Orden/), '1');
  await user.selectOptions(screen.getByLabelText(/Recurrencia/), 'ANNUAL');
  await user.type(screen.getByLabelText(/Tipo de calificación/), 'Numérica');
  await user.click(screen.getByRole('button', { name: 'Agregar' }));
}

describe('PanelModulo grade publication circuit', () => {
  beforeEach(() => {
    auth.roles = ['DIRECTOR'];
    server.use(http.post(`${API}/courses/5/subjects`, () => HttpResponse.json(CREATED, { status: 201 })));
  });

  it('given a director, when the module is added, then the circuit field of that module is offered and saves to the course subject', async () => {
    const put = [];
    server.use(
      http.put(`${API}/course-subjects/77/grade-publication-circuit`, async ({ request }) => {
        put.push(await request.json());
        return HttpResponse.json({ ...CREATED, gradePublicationCircuit: 'SECRETARIAT_AUTHORIZATION' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<PanelModulo open onClose={() => {}} courseId="5" />);

    await addModule(user);

    await user.click(await screen.findByRole('radio', { name: /Dirección autoriza antes/ }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar' }));

    await waitFor(() => expect(put).toEqual([{ gradePublicationCircuit: 'SECRETARIAT_AUTHORIZATION' }]));
  });

  it('given an administrative, when the module is added, then the panel closes without the circuit field', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    const onClose = vi.fn();
    const user = userEvent.setup();
    renderWithProviders(<PanelModulo open onClose={onClose} courseId="5" />);

    await addModule(user);

    await waitFor(() => expect(onClose).toHaveBeenCalled());
    expect(screen.queryByRole('radio', { name: /Dirección autoriza antes/ })).not.toBeInTheDocument();
  });
});
