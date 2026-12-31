import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { curriculumPlanFixture } from '@/test/fixtures/curriculumPlans';
import { CarreraDetalle } from './CarreraDetalle';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

vi.setConfig({ testTimeout: 20000 });

const API = 'http://localhost:8080';

function subject() {
  return { id: 1, programId: 9, subjectId: 1, subjectCode: 'S1', subjectName: 'Anatomía', category: 'MANDATORY', curricularTerm: 'FIRST', curricularYear: 1, credits: 6, status: 'ACTIVE' };
}

function mount(plan) {
  server.use(
    http.get(`${API}/programs/9`, () => HttpResponse.json({ id: 9, name: 'Enfermería', status: 'ACTIVE', totalYears: 3, visibleInCatalog: true })),
    http.get(`${API}/programs/9/curriculum-plans`, () => HttpResponse.json([plan])),
    http.get(`${API}/curriculum-plans/:id/subjects`, () => HttpResponse.json([subject()])),
    http.get(`${API}/elective-groups`, () => HttpResponse.json([{ id: 4, name: 'Optativas', description: null }])),
    http.get(`${API}/programs/9/elective-groups`, () => HttpResponse.json([{ programId: 9, electiveGroupId: 4, minRequired: 0, maxAllowed: 2 }])),
  );
  renderWithProviders(
    <Routes>
      <Route path="/director/gestion-academica/carreras/:id" element={<CarreraDetalle />} />
    </Routes>,
    { route: '/director/gestion-academica/carreras/9' },
  );
}

describe('CarreraDetalle plan editing', () => {
  it('givenEditablePlan_whenClickingEdit_thenSubjectSheetOpensWithSaveAction', async () => {
    mount(curriculumPlanFixture({ id: 5, status: 'DRAFT', validFrom: '2099-03-01' }));
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: 'Editar Anatomía' }));

    expect(await screen.findByRole('dialog', { name: 'Anatomía' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeInTheDocument();
  });

  it('givenLockedPlan_whenClickingView_thenSubjectSheetIsReadOnly', async () => {
    mount(curriculumPlanFixture({ id: 5, locked: true, enrolledStudentCount: 42 }));
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: 'Ver Anatomía' }));

    expect(await screen.findByText('Este plan tiene 42 alumnos matriculados.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar' })).not.toBeInTheDocument();
  });

  it('givenAssignedElectiveGroup_whenClickingEdit_thenGroupSheetOpens', async () => {
    mount(curriculumPlanFixture({ id: 5, status: 'DRAFT', validFrom: '2099-03-01' }));
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: 'Editar el grupo Optativas' }));

    expect(await screen.findByLabelText('Nombre')).toHaveValue('Optativas');
  });

  it('givenPlan_whenClickingPlanDetails_thenPlanSheetShowsCurrentName', async () => {
    mount(curriculumPlanFixture({ id: 5, name: 'Plan 2023' }));
    const user = userEvent.setup();

    await user.click(await screen.findByRole('button', { name: 'Datos del plan' }));

    expect(await screen.findByLabelText('Nombre')).toHaveValue('Plan 2023');
  });
});
