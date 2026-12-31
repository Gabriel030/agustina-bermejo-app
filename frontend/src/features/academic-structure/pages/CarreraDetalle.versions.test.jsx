import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { subjectFixture } from '@/test/fixtures/subjects';
import { PLAN_VERSIONS } from '@/test/fixtures/curriculumPlans';
import { CarreraDetalle } from './CarreraDetalle';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

vi.setConfig({ testTimeout: 20000 });

const API = 'http://localhost:8080';

function CurrentSearch() {
  return <span data-testid="search">{useLocation().search}</span>;
}

function subject(id, name) {
  return { id, programId: 9, subjectId: id, subjectCode: `S${id}`, subjectName: name, category: 'MANDATORY', curricularTerm: 'FIRST', curricularYear: 1, credits: 6, status: 'ACTIVE' };
}

function mockProgram({ plans = PLAN_VERSIONS } = {}) {
  const hits = { program: 0, plan: [] };
  server.use(
    http.get(`${API}/programs/9`, () => HttpResponse.json({ id: 9, name: 'Enfermería', status: 'ACTIVE', totalYears: 3, visibleInCatalog: true })),
    http.get(`${API}/programs/9/subjects`, () => {
      hits.program += 1;
      return HttpResponse.json([subject(1, 'Anatomía')]);
    }),
    http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json(plans)),
    http.get(`${API}/curriculum-plans/:id/subjects`, ({ params }) => {
      hits.plan.push(params.id);
      return HttpResponse.json([subject(50 + Number(params.id), `Materia del plan ${params.id}`)]);
    }),
  );
  return hits;
}

function mount(search = '') {
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/administrativo/gestion-academica/carreras/:id" element={<CarreraDetalle />} />
      </Routes>
      <CurrentSearch />
    </>,
    { route: `/administrativo/gestion-academica/carreras/9${search}` },
  );
}

describe('CarreraDetalle versions tab and selector', () => {
  it('adds a Versiones tab as the second tab', async () => {
    mockProgram();
    mount();

    const tabs = await screen.findAllByRole('tab');
    expect(tabs.map((tab) => tab.textContent)).toEqual(['Plan de estudios', 'Versiones', 'Años lectivos', 'Cohortes']);
  });

  it('opens the versions tab from the URL', async () => {
    mockProgram();
    mount('?tab=versiones');

    expect(await screen.findByRole('tab', { name: 'Versiones' })).toHaveAttribute('aria-selected', 'true');
    expect(await screen.findByText('Versiones del plan')).toBeInTheDocument();
  });

  it('shows the current plan by default through its own curriculum plan endpoint and writes it to ?version=', async () => {
    const hits = mockProgram();
    mount();

    expect(await screen.findByText('Materia del plan 12')).toBeInTheDocument();
    expect(screen.getByLabelText('Versión')).toHaveValue('12');
    await waitFor(() => expect(screen.getByTestId('search')).toHaveTextContent('version=12'));
    expect(hits.program).toBe(0);
  });

  it('shows the latest started version read-only with a notice when none is open today', async () => {
    mockProgram({ plans: PLAN_VERSIONS.filter((plan) => plan.id !== 12) });
    mount();

    expect(await screen.findByText(/No hay una versión vigente/)).toBeInTheDocument();
    expect(screen.getByLabelText('Versión')).toHaveValue('11');
    expect(screen.queryByRole('button', { name: 'Agregar materia' })).not.toBeInTheDocument();
  });

  it('treats an expired version that is still open today as the one in view, read-only', async () => {
    const expiring = { ...PLAN_VERSIONS[1], status: 'EXPIRED', validUntil: '2099-02-28', locked: false };
    mockProgram({ plans: [PLAN_VERSIONS[0], expiring] });
    mount();

    expect(await screen.findByText(/Vence el 28\/02 · Solo lectura/)).toBeInTheDocument();
    expect(screen.getByLabelText('Versión')).toHaveValue('12');
    expect(screen.queryByRole('button', { name: 'Agregar materia' })).not.toBeInTheDocument();
  });

  it('lists the subjects of the chosen draft from the curriculum plan endpoint and keeps it in ?version=', async () => {
    mockProgram();
    const user = userEvent.setup();
    mount();

    await user.selectOptions(await screen.findByLabelText('Versión'), '13');

    expect(await screen.findByText('Materia del plan 13')).toBeInTheDocument();
    expect(screen.getByTestId('search')).toHaveTextContent('version=13');
    expect(screen.getByText(/se puede editar/)).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Agregar materia' }).length).toBeGreaterThan(0);
  });

  it('keeps ?version= when the current plan is picked again', async () => {
    mockProgram();
    const user = userEvent.setup();
    mount('?tab=plan&version=13');

    await screen.findByText('Materia del plan 13');
    await user.selectOptions(screen.getByLabelText('Versión'), '12');

    expect(await screen.findByText('Materia del plan 12')).toBeInTheDocument();
    expect(screen.getByTestId('search')).toHaveTextContent('version=12');
  });

  it('shows a locked version as read-only with a link to Versiones and no edit actions', async () => {
    mockProgram();
    mount();

    expect(await screen.findByText(/Solo lectura · Bloqueada: 124 alumnos/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Agregar materia' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Quitar/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Correlativas/ })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Versiones' })).toHaveAttribute('href', '/administrativo/gestion-academica/carreras/9?tab=versiones');
  });

  it('shows an expired version as read-only', async () => {
    mockProgram();
    mount('?tab=plan&version=11');

    expect(await screen.findByText(/Versión vencida/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Agregar materia' })).not.toBeInTheDocument();
  });

  it('keeps editing available when the versions request fails', async () => {
    mockProgram();
    server.use(http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json({ code: 'INTERNAL_ERROR', requestId: 'r', retryable: false, violations: [] }, { status: 500 })));
    mount();

    expect(await screen.findByText('Anatomía')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Agregar materia' }).length).toBeGreaterThan(0);
    expect(screen.queryByLabelText('Versión')).not.toBeInTheDocument();
  });

  it('jumps from Editar materias in the versions tab to the draft in the plan tab', async () => {
    mockProgram();
    const user = userEvent.setup();
    mount('?tab=versiones');

    const row = (await screen.findByText('Plan 2099', { selector: 'td span' })).closest('tr');
    await user.click(within(row).getByRole('button', { name: 'Editar materias' }));

    expect(await screen.findByText('Materia del plan 13')).toBeInTheDocument();
    expect(screen.getByTestId('search')).toHaveTextContent('tab=plan&version=13');
  });

  it('tells the user the plan got locked while adding a subject and refreshes the plan on Actualizar', async () => {
    mockProgram();
    let planListHits = 0;
    server.use(
      http.get(`${API}/programs/9/curriculum-plans`, () => {
        planListHits += 1;
        return HttpResponse.json(PLAN_VERSIONS);
      }),
      http.get(`${API}/subjects`, () => HttpResponse.json([subjectFixture({ id: 20, code: 'S020', name: 'Microbiología', status: 'ACTIVE' })])),
      http.post(`${API}/curriculum-plans/13/subjects`, () => HttpResponse.json(errorBody('CURRICULUM_PLAN_LOCKED'), { status: 409 })),
    );
    const user = userEvent.setup();
    mount();
    await user.selectOptions(await screen.findByLabelText('Versión'), '13');
    await screen.findByText('Materia del plan 13');

    await user.click(screen.getAllByRole('button', { name: 'Agregar materia' })[0]);
    await user.click(await screen.findByRole('button', { name: /Microbiología/ }));
    await user.selectOptions(screen.getByLabelText('Categoría'), 'ADDITIONAL_MANDATORY');
    await user.type(screen.getByLabelText('Créditos'), '4');
    await user.click(screen.getByRole('button', { name: 'Agregar' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('tiene alumnos matriculados y no se puede editar');
    expect(alert).toHaveTextContent('desde la pestaña Versiones');
    expect(screen.getByRole('button', { name: 'Agregar' })).toBeDisabled();
    const hitsBefore = planListHits;
    await user.click(within(alert).getByRole('button', { name: 'Actualizar' }));

    await waitFor(() => expect(planListHits).toBeGreaterThan(hitsBefore));
    await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Agregar materia' })).not.toBeInTheDocument());
  });
});
