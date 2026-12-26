import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { GradePublicationCircuitField } from './GradePublicationCircuitField';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const API = 'http://localhost:8080';

describe('GradePublicationCircuitField', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
  });

  it('keeps the actions disabled until the circuit changes', () => {
    renderWithProviders(<GradePublicationCircuitField subjectId={5} initial="DIRECT" />);

    expect(screen.getByRole('radio', { name: /El docente publica/ })).toBeChecked();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Cancelar' })).toBeDisabled();
  });

  it('shows the change and saves it after confirming', async () => {
    const put = [];
    server.use(
      http.put(`${API}/subjects/5/grade-publication-circuit`, async ({ request }) => {
        put.push(await request.json());
        return HttpResponse.json({
          id: 5, code: 'ALG', name: 'Algoritmos', description: null, weeklyHours: 4, weeklyHoursLab: null, gradeMode: 'NUMERIC',
          maxFinalExamAttempts: 1, status: 'ACTIVE', rejectionReason: null, evaluationSchemeId: null, periodType: null,
          enrollmentDebtBlock: { mode: 'GENERAL', cap: null }, finalDebtBlock: { mode: 'GENERAL', cap: null }, gradePublicationCircuit: 'SECRETARIAT_AUTHORIZATION', regularityValidityYears: null, lateExamAllowed: true, excludedFromGraduation: false, excludedFromAverage: false, freeExamAllowed: false,
        });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<GradePublicationCircuitField subjectId={5} initial="DIRECT" />);

    await user.click(screen.getByRole('radio', { name: /Dirección autoriza antes/ }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByText('El docente publica')).toBeInTheDocument();
    expect(within(dialog).getAllByText('Dirección autoriza antes').length).toBeGreaterThan(0);
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar' }));

    await waitFor(() => expect(put).toEqual([{ gradePublicationCircuit: 'SECRETARIAT_AUTHORIZATION' }]));
    await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Cambios guardados'));
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();
  });
});
