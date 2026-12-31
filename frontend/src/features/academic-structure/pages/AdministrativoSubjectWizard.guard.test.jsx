import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AdministrativoSubjectWizard } from './AdministrativoSubjectWizard';
import { writeTabRole } from '@/lib/activeRole';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

beforeEach(() => writeTabRole('ADMINISTRATIVO'));

vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: ['DIRECTOR'] } }) }));

vi.setConfig({ testTimeout: 20000 });

const API = 'http://localhost:8080';

function Bank() {
  return <span data-testid="bank">{useLocation().search}</span>;
}

function mount(route) {
  return renderWithProviders(
    <Routes>
      <Route path="/gestion-academica/nueva" element={<AdministrativoSubjectWizard />} />
      <Route path="/gestion-academica/:id" element={<AdministrativoSubjectWizard />} />
      <Route path="/gestion-academica" element={<Bank />} />
    </Routes>,
    { route },
  );
}

describe('AdministrativoSubjectWizard — exit protection', () => {
  it('leaves a new untouched subject without asking', async () => {
    const user = userEvent.setup();
    mount('/gestion-academica/nueva');

    await user.click(screen.getByRole('link', { name: /Volver al banco/ }));

    expect(await screen.findByTestId('bank')).toHaveTextContent('');
  });

  it('asks before leaving with edits and returns to the tab of the subject status', async () => {
    server.use(
      http.get(`${API}/subjects/5`, () =>
        HttpResponse.json({
          id: 5,
          code: 'ANAT',
          name: 'Anatomía',
          description: null,
          weeklyHours: 4,
          weeklyHoursLab: null,
          rejectionReason: null,
          gradeMode: 'NUMERIC',
          maxFinalExamAttempts: 3,
          status: 'DRAFT',
          evaluationSchemeId: null,
          periodType: 'QUARTERLY',
          gradePublicationCircuit: 'DIRECT',
          regularityValidityYears: null,
          lateExamAllowed: true,
          excludedFromGraduation: false,
          excludedFromAverage: false,
          freeExamAllowed: false,
          enrollmentDebtBlock: { mode: 'GENERAL', cap: null },
          finalDebtBlock: { mode: 'GENERAL', cap: null },
        }),
      ),
    );
    const user = userEvent.setup();
    mount('/gestion-academica/5');

    await user.type(await screen.findByDisplayValue('Anatomía'), ' I');
    await user.click(screen.getByRole('link', { name: /Volver al banco/ }));
    expect(await screen.findByRole('alertdialog', { name: '¿Salir sin guardar?' })).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Salir sin guardar' }));
    expect(await screen.findByTestId('bank')).toHaveTextContent('?section=materias&tab=DRAFT');
  });
});
