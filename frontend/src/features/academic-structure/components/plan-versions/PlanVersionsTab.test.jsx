import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { PLAN_VERSIONS, curriculumPlanFixture } from '@/test/fixtures/curriculumPlans';
import { PlanVersionsTab } from './PlanVersionsTab';

vi.setConfig({ testTimeout: 20000 });

const API = 'http://localhost:8080';

function mockPlans({ plans = PLAN_VERSIONS } = {}) {
  const hits = { subjects: 0 };
  server.use(
    http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json(plans)),
    http.get(`${API}/curriculum-plans/:id/subjects`, () => {
      hits.subjects += 1;
      return HttpResponse.json([]);
    }),
  );
  return hits;
}

function mount(onViewSubjects = vi.fn()) {
  renderWithProviders(<PlanVersionsTab programId="9" onViewSubjects={onViewSubjects} />);
  return onViewSubjects;
}

async function rowOf(name) {
  const cell = await screen.findByText(name, { selector: 'td span' });
  return cell.closest('tr');
}

describe('PlanVersionsTab states', () => {
  it('lists every version with its derived status pill', async () => {
    mockPlans();
    mount();

    const current = await rowOf('Plan 2023');
    expect(within(current).getByText('Vigente')).toBeInTheDocument();
    expect(within(await rowOf('Plan 2018')).getByText('Vencida')).toBeInTheDocument();
    expect(within(await rowOf('Plan 2099')).getByText('Borrador')).toBeInTheDocument();
  });

  it('shows the subject count of each version from the plan itself without fetching subjects', async () => {
    const hits = mockPlans();
    mount();

    const current = await rowOf('Plan 2023');
    expect(within(current).getByText('5')).toBeInTheDocument();
    expect(within(await rowOf('Plan 2018')).getByText('4')).toBeInTheDocument();
    expect(within(await rowOf('Plan 2100')).getByText('Sin materias')).toBeInTheDocument();
    expect(hits.subjects).toBe(0);
  });

  it('shows Vence el dd/mm for an expired version that still admits admissions, and Vencida once past', async () => {
    mockPlans({ plans: [
      curriculumPlanFixture({ id: 12, versionNumber: 2, name: 'Plan por vencer', status: 'EXPIRED', validUntil: '2099-02-28' }),
      curriculumPlanFixture({ id: 11, versionNumber: 1, name: 'Plan viejo', status: 'EXPIRED', validUntil: '2023-02-28' }),
    ] });
    mount();

    const expiring = await rowOf('Plan por vencer');
    expect(within(expiring).getByText('Vence el 28/02')).toBeInTheDocument();
    expect(within(expiring).getByText('Admite ingresos hasta el 28/02/2099')).toBeInTheDocument();
    expect(within(await rowOf('Plan viejo')).getByText('Vencida')).toBeInTheDocument();
  });

  it('shows Programada for an active version that starts in the future', async () => {
    mockPlans({ plans: [curriculumPlanFixture({ id: 12, name: 'Plan futuro', validFrom: '2099-03-01' })] });
    mount();

    expect(within(await rowOf('Plan futuro')).getByText('Programada')).toBeInTheDocument();
  });

  it('shows a loading placeholder while the versions load', () => {
    server.use(http.get(`${API}/programs/9/curriculum-plans`, () => new Promise(() => {})));
    mount();

    expect(screen.getByRole('status', { name: 'Cargando las versiones del plan' })).toBeInTheDocument();
  });

  it('shows the empty state with a create action when there are no versions', async () => {
    mockPlans({ plans: [] });
    mount();

    expect(await screen.findByText('Esta carrera todavía no tiene versiones')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Crear versión/ })).toBeInTheDocument();
  });

  it('shows an error with retry when the versions fail to load', async () => {
    server.use(http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    mount();

    expect(await screen.findByText('No pudimos cargar las versiones del plan')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('shows the access notice when the versions request is forbidden', async () => {
    server.use(http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    mount();

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });
});

describe('PlanVersionsTab rules', () => {
  it('marks locked versions with the student count and offers a new version only there', async () => {
    mockPlans();
    mount();

    const current = await rowOf('Plan 2023');
    expect(within(current).getByText('Bloqueada: 124 alumnos')).toBeInTheDocument();
    expect(within(current).getByRole('button', { name: 'Crear versión nueva a partir de esta' })).toBeInTheDocument();
    expect(within(current).getByRole('button', { name: 'Vencer' })).toBeInTheDocument();
    expect(within(current).getByRole('button', { name: 'Ver materias' })).toBeInTheDocument();
    const draft = await rowOf('Plan 2099');
    expect(within(draft).queryByText(/Bloqueada/)).not.toBeInTheDocument();
    expect(within(draft).queryByRole('button', { name: 'Crear versión nueva a partir de esta' })).not.toBeInTheDocument();
  });

  it('disables Activar on a draft without subjects and says why', async () => {
    mockPlans();
    mount();

    const empty = await rowOf('Plan 2100');
    expect(within(empty).getByText('Agregá materias para activar')).toBeInTheDocument();
    const activate = within(empty).getByRole('button', { name: 'Activar' });
    expect(activate).toBeDisabled();
    expect(activate).toHaveAccessibleDescription('Agregá materias para activar');
    expect(within(await rowOf('Plan 2099')).getByRole('button', { name: 'Activar' })).toBeEnabled();
  });

  it('gives expired versions no activate or expire action', async () => {
    mockPlans();
    mount();

    const expired = await rowOf('Plan 2018');
    expect(within(expired).queryByRole('button', { name: 'Activar' })).not.toBeInTheDocument();
    expect(within(expired).queryByRole('button', { name: 'Vencer' })).not.toBeInTheDocument();
  });

  it('opens the subjects of a version through the callback', async () => {
    mockPlans();
    const onViewSubjects = mount();
    const user = userEvent.setup();

    await user.click(within(await rowOf('Plan 2099')).getByRole('button', { name: 'Editar materias' }));

    expect(onViewSubjects).toHaveBeenCalledWith(13);
  });
});

describe('create version dialog', () => {
  it('preselects the current version in Copiar de and creates the draft with copyFromPlanId', async () => {
    mockPlans();
    let body;
    server.use(http.post(`${API}/programs/9/curriculum-plans`, async ({ request }) => {
      body = await request.json();
      return HttpResponse.json(curriculumPlanFixture({ id: 20, versionNumber: 5, status: 'DRAFT' }), { status: 201 });
    }));
    mount();
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: /Crear versión$/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Crear versión' });
    expect(within(dialog).getByLabelText('Copiar de')).toHaveValue('12');
    await user.type(within(dialog).getByLabelText(/Nombre/), 'Plan 2101');
    await user.type(within(dialog).getByLabelText(/Inicio de vigencia/), '2101-03-01');
    await user.click(within(dialog).getByRole('button', { name: 'Crear borrador' }));

    await waitFor(() => expect(body).toEqual({ name: 'Plan 2101', validFrom: '2101-03-01', copyFromPlanId: 12 }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('asks for the name and start date before creating', async () => {
    mockPlans();
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: /Crear versión$/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Crear versión' });
    await user.click(within(dialog).getByRole('button', { name: 'Crear borrador' }));

    expect(await within(dialog).findByText('Poné un nombre para la versión.')).toBeInTheDocument();
    expect(within(dialog).getByText('Indicá desde cuándo rige.')).toBeInTheDocument();
  });

  it('preselects the locked version when opened from its row', async () => {
    mockPlans();
    const user = userEvent.setup();
    mount();

    await user.click(within(await rowOf('Plan 2018')).getByRole('button', { name: 'Crear versión nueva a partir de esta' }));

    expect(await screen.findByLabelText('Copiar de')).toHaveValue('11');
    expect(screen.getByText('4 materias · Se copian desde v1')).toBeInTheDocument();
  });

  it('updates the copy summary from the chosen version without fetching its subjects', async () => {
    const hits = mockPlans();
    const user = userEvent.setup();
    mount();

    await user.click(within(await rowOf('Plan 2023')).getByRole('button', { name: 'Crear versión nueva a partir de esta' }));
    expect(await screen.findByText('5 materias · Se copian desde v2')).toBeInTheDocument();
    await user.selectOptions(screen.getByLabelText('Copiar de'), '11');

    expect(screen.getByText('4 materias · Se copian desde v1')).toBeInTheDocument();
    await user.selectOptions(screen.getByLabelText('Copiar de'), '');
    expect(screen.getByText('0 materias')).toBeInTheDocument();
    expect(hits.subjects).toBe(0);
  });

  it('shows the permission notice when the server answers 403', async () => {
    mockPlans();
    server.use(http.post(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    const user = userEvent.setup();
    mount();

    await user.click(await screen.findByRole('button', { name: /Crear versión$/ }));
    const dialog = await screen.findByRole('dialog', { name: 'Crear versión' });
    await user.type(within(dialog).getByLabelText(/Nombre/), 'Plan X');
    await user.type(within(dialog).getByLabelText(/Inicio de vigencia/), '2101-03-01');
    await user.click(within(dialog).getByRole('button', { name: 'Crear borrador' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('No tenés permiso para cambiar versiones.');
  });
});

describe('activate version dialog', () => {
  async function openActivate(user, name = 'Plan 2099') {
    await user.click(within(await rowOf(name)).getByRole('button', { name: 'Activar' }));
    return screen.findByRole('dialog', { name: /Activar v3/ });
  }

  it('walks Cambios then Confirmar with the comparison table and sends the previous expiry', async () => {
    mockPlans();
    let body;
    server.use(http.post(`${API}/curriculum-plans/13/activate`, async ({ request }) => {
      body = await request.json();
      return HttpResponse.json(curriculumPlanFixture({ id: 13, status: 'ACTIVE' }));
    }));
    const user = userEvent.setup();
    mount();

    const dialog = await openActivate(user);
    expect(within(dialog).getByLabelText(/vence el/)).toHaveValue('2099-02-28');
    await user.type(within(dialog).getByLabelText(/Fecha límite de egreso/), '2100-12-31');
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));

    const confirm = await screen.findByRole('dialog', { name: 'Confirmar activación' });
    expect(within(confirm).getByRole('group', { name: 'Estado de v3' })).toHaveTextContent('Programada, desde el 01/03/2099');
    expect(within(confirm).getByRole('group', { name: 'Límite de egreso de v2' })).toHaveTextContent('31/12/2100');
    await user.click(within(confirm).getByRole('button', { name: 'Activar versión' }));

    await waitFor(() => expect(body).toEqual({ previousExpiresOn: '2099-02-28', previousGraduationDeadline: '2100-12-31' }));
  });

  it('does not continue when the previous expiry is not before the new start', async () => {
    mockPlans();
    const user = userEvent.setup();
    mount();

    const dialog = await openActivate(user);
    const expiry = within(dialog).getByLabelText(/vence el/);
    await user.clear(expiry);
    await user.type(expiry, '2099-03-05');
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));

    expect(await within(dialog).findByText(/anterior al inicio de la nueva versión/)).toBeInTheDocument();
    expect(screen.queryByRole('dialog', { name: 'Confirmar activación' })).not.toBeInTheDocument();
  });

  it('can go back from Confirmar to Cambios', async () => {
    mockPlans();
    const user = userEvent.setup();
    mount();

    const dialog = await openActivate(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Volver' }));

    expect(await screen.findByRole('button', { name: 'Continuar' })).toBeInTheDocument();
  });

  it('shows the stale notice with Actualizar on a 409 transition conflict', async () => {
    mockPlans();
    server.use(http.post(`${API}/curriculum-plans/13/activate`, () => HttpResponse.json(errorBody('INVALID_CURRICULUM_PLAN_TRANSITION'), { status: 409 })));
    const user = userEvent.setup();
    mount();

    const dialog = await openActivate(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Activar versión' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Otra persona ya cambió esta versión');
    await user.click(within(alert).getByRole('button', { name: 'Actualizar' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('shows the server message when activating a draft without subjects', async () => {
    mockPlans();
    server.use(http.post(`${API}/curriculum-plans/13/activate`, () => HttpResponse.json(errorBody('CURRICULUM_PLAN_WITHOUT_SUBJECTS'), { status: 409 })));
    const user = userEvent.setup();
    mount();

    const dialog = await openActivate(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Activar versión' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('El plan de estudios no tiene materias');
  });

  it('shows the permission notice on 403', async () => {
    mockPlans();
    server.use(http.post(`${API}/curriculum-plans/13/activate`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    const user = userEvent.setup();
    mount();

    const dialog = await openActivate(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Activar versión' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('No tenés permiso para cambiar versiones.');
  });

  it('closes with Escape without activating', async () => {
    mockPlans();
    const user = userEvent.setup();
    mount();

    await openActivate(user);
    await user.keyboard('{Escape}');

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });
});

describe('expire version dialog', () => {
  async function openExpire(user) {
    await user.click(within(await rowOf('Plan 2023')).getByRole('button', { name: 'Vencer' }));
    return screen.findByRole('dialog', { name: /Vencer v2/ });
  }

  it('requires the expiry date and sends it with the optional graduation deadline', async () => {
    mockPlans();
    let body;
    server.use(http.post(`${API}/curriculum-plans/12/expire`, async ({ request }) => {
      body = await request.json();
      return HttpResponse.json(curriculumPlanFixture({ id: 12, status: 'EXPIRED' }));
    }));
    const user = userEvent.setup();
    mount();

    const dialog = await openExpire(user);
    const expiry = within(dialog).getByLabelText(/Vence el/);
    await user.clear(expiry);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    expect(await within(dialog).findByText('Indicá la fecha de vencimiento.')).toBeInTheDocument();

    await user.type(expiry, '2099-06-30');
    await user.type(within(dialog).getByLabelText(/Fecha límite de egreso/), '2100-06-30');
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));
    const confirm = await screen.findByRole('dialog', { name: 'Confirmar vencimiento' });
    expect(within(confirm).getByRole('group', { name: 'Alumnos de v2' })).toHaveTextContent('124 alumnos siguen hasta egresar');
    await user.click(within(confirm).getByRole('button', { name: 'Vencer versión' }));

    await waitFor(() => expect(body).toEqual({ expiresOn: '2099-06-30', graduationDeadline: '2100-06-30' }));
  });

  it('warns when no other version stays current', async () => {
    mockPlans();
    const user = userEvent.setup();
    mount();

    const dialog = await openExpire(user);
    await user.click(within(dialog).getByRole('button', { name: 'Continuar' }));

    expect(await screen.findByText('No hay otra versión vigente ni programada.')).toBeInTheDocument();
  });
});
