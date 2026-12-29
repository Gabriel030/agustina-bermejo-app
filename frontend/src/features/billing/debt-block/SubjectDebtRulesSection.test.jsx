import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { useCan } from '@/hooks/useCan';
import { SubjectDebtRulesSection } from './SubjectDebtRulesSection';

const API = 'http://localhost:8080';

vi.mock('@/hooks/useCan', () => ({ useCan: vi.fn(() => true) }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

function subject(id, name, enrollmentDebtBlock, finalDebtBlock) {
  return {
    id,
    name,
    code: name.slice(0, 3).toUpperCase(),
    description: null,
    evaluationSchemeId: null,
    excludedFromAverage: false,
    excludedFromGraduation: false,
    freeExamAllowed: false,
    lateExamAllowed: false,
    gradeMode: 'NUMERIC',
    gradePublicationCircuit: 'DIRECT',
    maxFinalExamAttempts: 3,
    periodType: 'ANNUAL',
    regularityValidityYears: null,
    rejectionReason: null,
    status: 'ACTIVE',
    weeklyHours: 4,
    weeklyHoursLab: null,
    enrollmentDebtBlock,
    finalDebtBlock,
  };
}

const GENERAL = { mode: 'GENERAL', cap: null };
const SUBJECTS = [subject(1, 'Anatomía', { mode: 'OWN_CAP', cap: 2 }, { mode: 'NEVER', cap: null }), subject(2, 'Fisiología', GENERAL, GENERAL)];

function useSubjectList() {
  server.use(http.get(`${API}/subjects`, () => HttpResponse.json(SUBJECTS)));
}

describe('SubjectDebtRulesSection', () => {
  it('shows the rule of each subject', async () => {
    useSubjectList();
    renderWithProviders(<SubjectDebtRulesSection />);

    expect(await screen.findByText('Tope propio: 2')).toBeInTheDocument();
    expect(screen.getByText('Nunca bloquea')).toBeInTheDocument();
    expect(screen.getAllByText('Regla general')).toHaveLength(2);
  });

  it('saves the new rule with its reason', async () => {
    useSubjectList();
    let body;
    server.use(
      http.put(`${API}/subjects/2/debt-block`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json(SUBJECTS[1]);
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<SubjectDebtRulesSection />);

    await user.click(await screen.findByRole('button', { name: 'Editar regla de Fisiología' }));
    const dialog = screen.getByRole('dialog');
    await user.click(within(dialog).getAllByRole('radio', { name: 'Nunca bloquear' })[0]);
    await user.click(within(dialog).getByRole('button', { name: 'Guardar regla' }));
    expect(within(dialog).getByRole('alert')).toHaveTextContent('El motivo es obligatorio.');
    await user.type(within(dialog).getByLabelText('Motivo del cambio (obligatorio)'), 'Acuerdo del consejo');
    await user.click(within(dialog).getByRole('button', { name: 'Guardar regla' }));

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(body).toEqual({ enrollmentDebtBlock: { mode: 'NEVER' }, finalDebtBlock: { mode: 'GENERAL' }, reason: 'Acuerdo del consejo' });
  });

  it('hides the edit action without the permission', async () => {
    useCan.mockReturnValue(false);
    useSubjectList();
    renderWithProviders(<SubjectDebtRulesSection />);

    expect(await screen.findByText('Fisiología')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Editar regla/ })).not.toBeInTheDocument();
  });
});
