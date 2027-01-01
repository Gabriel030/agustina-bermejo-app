import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { CursoWizard } from '@/features/academic-structure/pages/CursoWizard';
import { PriceStatusNotices, PriceStatusPill } from '@/features/academic-structure/components/PriceStatus';
import { toCourseDraft, toCoursePayload, validateCourseDraft } from '@/features/academic-structure/lib/offeringDraft';
import { priceStartError, priceSummary, tomorrowIsoDate } from '@/features/academic-structure/lib/priceStart';
import { todayIsoDate } from '@/lib/billing';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

const unpricedCourse = { id: 3, name: 'Excel avanzado', termId: 4, capacity: 30, durationMonths: 4, price: null };

function status(value, extra = {}) {
  return {
    approvalRequired: true,
    tuition: { status: value, amount: { amount: '15000.00', currency: 'ARS' }, effectiveFrom: '2027-03-01', rejectionReason: null, ...extra },
    enrollmentFee: null,
  };
}

describe('initial price approval', () => {
  it('asks for a future start date before leaving the first step when approval is required', async () => {
    server.use(
      http.get(`${API}/terms`, () => HttpResponse.json([])),
      http.get(`${API}/courses/price-approval`, () => HttpResponse.json({ required: true })),
    );
    const user = userEvent.setup();
    renderWithProviders(<CursoWizard />, { route: '/gestion-academica/cursos/nuevo', withAuth: true });

    expect(await screen.findByLabelText('Rige desde')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Continuar' }));

    expect(screen.getByText('Elegí desde cuándo rige el precio.')).toBeInTheDocument();
  });

  it('rejects today as a start date', () => {
    expect(priceStartError(todayIsoDate())).toBe('La fecha tiene que ser posterior a hoy.');
    expect(priceStartError(tomorrowIsoDate())).toBeNull();
  });

  it('summarizes what will be sent for approval', () => {
    expect(priceSummary({ price: '48000', enrollmentFee: '95000', approvalRequired: true, effectiveFrom: '2027-03-01' }))
      .toMatch(/^Cuota .*48.000.* y matrícula .*95.000.* · rigen desde el 01\/03\/2027 · requieren aprobación$/);
  });

  it('lets a course without an effective price be saved without one', () => {
    const draft = toCourseDraft(unpricedCourse);

    expect(validateCourseDraft(draft, unpricedCourse)).not.toHaveProperty('price');
    expect(toCoursePayload(draft)).not.toHaveProperty('price');
  });

  it('sends the chosen start date together with a new price', () => {
    const draft = { ...toCourseDraft(unpricedCourse), price: '16000', priceEffectiveFrom: '2027-03-01' };

    expect(toCoursePayload(draft, 'ARS', { needsStartDate: true }))
      .toMatchObject({ price: { amount: '16000', currency: 'ARS' }, priceEffectiveFrom: '2027-03-01' });
  });

  it('shows the rejection reason and how to propose the price again', () => {
    const rejected = status('REJECTED', { rejectionReason: 'revisar' });
    renderWithProviders(
      <>
        <PriceStatusPill status={rejected} />
        <PriceStatusNotices status={rejected} retry="Cargá uno nuevo desde «Editar»." />
      </>,
    );

    expect(screen.getByText('Sin precio aprobado')).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('El director rechazó la cuota. Motivo: «revisar». Cargá uno nuevo desde «Editar».');
  });

  it('sends the approver to the approvals inbox for a pending price', () => {
    renderWithProviders(
      <PriceStatusNotices status={{ ...status('PENDING_APPROVAL'), approvalRequired: false }} approvalsPath="/aprobaciones/facturacion" />,
    );

    expect(screen.getByRole('link', { name: 'Revisar' })).toHaveAttribute('href', '/aprobaciones/facturacion');
  });
});
