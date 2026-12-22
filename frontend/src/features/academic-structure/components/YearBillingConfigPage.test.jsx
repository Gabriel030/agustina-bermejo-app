import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { YearBillingConfigPage } from './YearBillingConfigPage';
import { termFixture } from '@/test/fixtures/terms';

const TEMPLATE = {
  id: 3, programId: 12, termId: 7, recurringFeeInvoicesCount: 10, enrollmentFeeCount: 1, firstEnrollmentFeeMonth: 2,
  secondEnrollmentFeeMonth: null, enrollmentFeeLeadMonths: 1, lateEnrollmentFeeDueDays: 10, paysWhilePaused: false, blocksEnrollment: true, blocksExamRegistration: true,
  blocksCertificates: true, requireEnrollmentFeeForFinalExamOnlyStudents: false,
};

function renderPage(template = TEMPLATE) {
  return renderWithProviders(
    <YearBillingConfigPage template={template} title="Año lectivo 2027" term={termFixture({ id: 7, year: 2027 })} onClose={vi.fn()} />,
  );
}

describe('YearBillingConfigPage', () => {
  it('groups the settings into Matrícula, Quién paga and the blocks of an unpaid enrollment fee', () => {
    renderPage();

    expect(screen.getByRole('heading', { name: 'Matrícula' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Quién paga' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /Qué se bloquea con matrícula impaga/ })).toBeInTheDocument();
  });

  it('shows each blocking switch as Activado or Desactivado and flips the label when toggled', async () => {
    const user = userEvent.setup();
    renderPage({ ...TEMPLATE, blocksEnrollment: false, blocksExamRegistration: false, blocksCertificates: true });

    expect(screen.getByText('Activado')).toBeInTheDocument();
    await user.click(screen.getByRole('switch', { name: 'Pedido de certificados' }));

    expect(screen.queryByText('Activado')).not.toBeInTheDocument();
    expect(screen.getAllByText('Desactivado')).toHaveLength(5);
  });

  it('shows the unit meses next to the lead months and explains it with an info button', () => {
    renderPage();

    expect(screen.getByRole('spinbutton', { name: 'Meses de anticipación a la inscripción' })).toHaveValue(1);
    expect(screen.getByText('meses')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Qué significa Meses de anticipación' })).toBeInTheDocument();
  });

  it('keeps the review disabled with no changes, and Descartar restores the saved values', async () => {
    const user = userEvent.setup();
    renderPage();

    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');

    await user.click(screen.getByLabelText('Pedido de certificados'));
    expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).not.toHaveAttribute('aria-disabled', 'true');

    await user.click(screen.getByRole('button', { name: 'Descartar' }));
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(screen.getByLabelText('Pedido de certificados')).toBeChecked();
  });

  it('blocks the review and says why when the second enrollment fee is not after the first', async () => {
    const user = userEvent.setup();
    renderPage();

    await user.selectOptions(screen.getByLabelText('Cantidad de matrículas por año'), '2');
    await user.selectOptions(screen.getByLabelText('Mes de la segunda matrícula'), '2');

    expect(screen.getByText('Corregí los campos marcados para poder revisar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    expect(screen.queryByRole('heading', { name: 'Qué cambia' })).not.toBeInTheDocument();
  });

  it('moves to the confirm step with the changes table after a valid review', async () => {
    const user = userEvent.setup();
    renderPage();

    await user.click(screen.getByLabelText('Inscripción a mesas de examen'));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(screen.getByRole('heading', { name: 'Qué cambia' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar cambios' })).toBeInTheDocument();
  });
});
