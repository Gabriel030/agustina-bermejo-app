import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { FinancieroTab } from './FinancieroTab';
import { myModulesFixture } from '@/test/fixtures/myModules';
import { permissionsOf } from '@/test/mocks/rolePermissions';

const API = 'http://localhost:8080';

function mockStudent({ obligations, exemptions = [], courses = [], discounts = [] }) {
  server.use(
    http.get(`${API}/students/9/program-enrollments`, () =>
      HttpResponse.json([{ id: 4, programId: 2, programName: 'Tecnicatura', status: 'ENROLLED' }])),
    http.get(`${API}/program-enrollments/4/enrollment-fee-status`, () => HttpResponse.json(obligations)),
    http.get(`${API}/program-enrollments/4/enrollment-fee-exemptions`, () => HttpResponse.json(exemptions)),
    http.get(`${API}/students/9/course-enrollments`, () => HttpResponse.json(courses)),
    http.get(`${API}/program-enrollments/4/student-discounts`, () => HttpResponse.json(discounts)),
    http.get(`${API}/students/9/refunds`, () => HttpResponse.json([])),
  );
}

describe('FinancieroTab', () => {
  it('stays as coming soon for roles that cannot grant exemptions', async () => {
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancieroTab studentId={9} />);

    expect(await screen.findByText('Disponible próximamente')).toBeInTheDocument();
  });

  it('requires a reason of at least 10 characters and posts the exemption with the fee identity', async () => {
    mockStudent({ obligations: [{ templateId: 5, slot: 1, status: 'PENDING', satisfied: false, dueDate: '2027-03-10' }] });
    let body;
    server.use(
      http.post(`${API}/program-enrollments/4/enrollment-fee-exemptions`, async ({ request }) => {
        body = await request.json();
        return HttpResponse.json({ id: 1 }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancieroTab studentId={9} puedeHabilitar roleBase="director" />);

    await user.click(await screen.findByRole('button', { name: 'Permitir inscripción sin matrícula 1' }));
    const submit = screen.getByRole('button', { name: 'Registrar habilitación' });
    expect(submit).toBeDisabled();
    await user.type(screen.getByLabelText('Motivo'), 'corto');
    expect(submit).toBeDisabled();
    await user.type(screen.getByLabelText('Motivo'), ' y ahora sí alcanza');
    expect(submit).toBeEnabled();
    await user.click(submit);

    await waitFor(() => expect(body).toEqual({ templateId: 5, slot: 1, reason: 'corto y ahora sí alcanza' }));
  });

  it('lists who granted each exemption and allows revoking the active ones', async () => {
    mockStudent({
      obligations: [{ templateId: 5, slot: 1, status: 'EXEMPTED', satisfied: true }],
      exemptions: [
        { id: 8, slot: 1, reason: 'Plan de pago acordado', grantedByName: 'Ana Dir', grantedAt: '2027-02-01T10:00:00', active: true },
        { id: 9, slot: 1, reason: 'Anterior', grantedByName: 'Ana Dir', grantedAt: '2026-02-01T10:00:00', revokedByName: 'Ana Dir', revokedAt: '2026-03-01T10:00:00', active: false },
      ],
    });
    let revoked;
    server.use(http.post(`${API}/enrollment-fee-exemptions/8/revoke`, async ({ request }) => {
      revoked = await request.json();
      return new HttpResponse(null, { status: 204 });
    }));
    const user = userEvent.setup();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancieroTab studentId={9} puedeHabilitar roleBase="director" />);

    expect(await screen.findByText('Habilitado sin pagar')).toBeInTheDocument();
    expect(screen.getByText(/Otorgada por Ana Dir el 01\/02\/2027/)).toBeInTheDocument();
    expect(screen.getByText('Revocada')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Revocar habilitación de matrícula 1' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: 'Revocar' }));
    expect(await within(dialog).findByText('El motivo es obligatorio.')).toBeInTheDocument();
    expect(revoked).toBeUndefined();
    await user.type(within(dialog).getByPlaceholderText('Motivo de la revocación'), 'Cargada por error');
    await user.click(within(dialog).getByRole('button', { name: 'Revocar' }));

    await waitFor(() => expect(revoked).toEqual({ notes: 'Cargada por error' }));
  });

  it('shows an empty state when the career has no enrollment fee configured', async () => {
    mockStudent({ obligations: [] });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancieroTab studentId={9} puedeHabilitar roleBase="director" />);

    expect(await screen.findByText('Sin matrícula configurada')).toBeInTheDocument();
  });

  it('shows the discounts of the only enrollment and offers to grant one', async () => {
    mockStudent({ obligations: [], discounts: [] });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancieroTab studentId={9} puedeHabilitar roleBase="director" />);

    expect(await screen.findByText('Inscripción:')).toBeInTheDocument();
    expect(await screen.findByText('Sin descuentos')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Otorgar descuento' })).toHaveAttribute('href', '/director/alumnos/9/descuentos/nuevo?enrollment=program-4');
  });

  it('switches between the career and the course and keeps the enrollment fee only for the career', async () => {
    mockStudent({
      obligations: [{ templateId: 5, slot: 1, status: 'PENDING', satisfied: false, dueDate: '2027-03-10' }],
      courses: [{ id: 11, courseId: 3, courseName: 'Primeros Auxilios', status: 'ENROLLED', studentId: 9, enrollmentDate: '2026-03-01T00:00:00' }],
      discounts: [],
    });
    server.use(
      http.get(`${API}/course-enrollments/11/student-discounts`, () =>
        HttpResponse.json([
          {
            id: 70, type: 'COHORT_PROMOTION', applicableInvoiceType: 'MONTHLY_INSTALLMENT', calculation: { type: 'PROPORTIONAL', ratePercent: 10 },
            fromPeriod: '2026-10', toPeriod: '2026-11', status: 'ACTIVE', appliedInstallments: [{ period: '2026-10', installmentNumber: 1, installmentsTotal: 2 }],
            lostPeriods: [], definitionName: 'Ingreso Primeros Auxilios', grantedAt: '2026-10-01T10:00:00Z',
          },
        ])),
    );
    const user = userEvent.setup();
    server.use(permissionsOf(() => ['administrativo']));
    renderWithProviders(<FinancieroTab studentId={9} puedeHabilitar roleBase="administrativo" />);

    expect(await screen.findByText('Matrícula 1 del año')).toBeInTheDocument();
    expect((await screen.findByRole('link', { name: 'Proponer descuento' }))).toHaveAttribute('href', '/administrativo/alumnos/9/descuentos/nuevo?enrollment=program-4');
    await user.click(screen.getByRole('combobox', { name: 'Inscripción' }));
    await user.click(await screen.findByRole('option', { name: 'Primeros Auxilios · curso' }));

    expect(await screen.findByText('Ingreso Primeros Auxilios')).toBeInTheDocument();
    expect(screen.getByText('1 de 2')).toBeInTheDocument();
    expect(screen.queryByText('Matrícula 1 del año')).not.toBeInTheDocument();
    expect((await screen.findByRole('link', { name: 'Proponer descuento' }))).toHaveAttribute('href', '/administrativo/alumnos/9/descuentos/nuevo?enrollment=course-11');
  });
});

describe('FinancieroTab — mirror mode', () => {
  it('hides the enrollment fee block and never asks for its status', async () => {
    let asked = false;
    mockStudent({ obligations: [] });
    server.use(
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('MIRROR'))),
      http.get(`${API}/program-enrollments/4/enrollment-fee-status`, () => {
        asked = true;
        return HttpResponse.json([]);
      }),
    );
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancieroTab studentId={9} puedeHabilitar roleBase="director" />);

    expect(await screen.findByRole('heading', { name: 'Descuentos' })).toBeInTheDocument();
    await new Promise((resolve) => setTimeout(resolve, 100));
    expect(screen.queryByText(/Matrícula —/)).not.toBeInTheDocument();
    expect(asked).toBe(false);
  });
});

describe('FinancieroTab — billing recipient', () => {
  const student = { id: 9, nombre: 'Ana', apellido: 'Pérez', dni: '30111222', minor: false };

  it('given staff who manage billing recipients, when the tab opens, then shows who the student is billed to', async () => {
    mockStudent({ obligations: [] });
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['billing.manage_any_billing_recipient'] })));
    renderWithProviders(<FinancieroTab studentId={9} student={student} puedeHabilitar roleBase="director" />);

    expect(await screen.findByRole('heading', { name: 'Datos de facturación' })).toBeInTheDocument();
    expect(await screen.findByText('Por defecto')).toBeInTheDocument();
  });

  it('given billing off, when the tab opens, then the billing recipient block is not shown', async () => {
    server.use(
      http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('OFF'))),
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: ['billing.manage_any_billing_recipient'] })),
      http.get(`${API}/students/9/mirror-external-payer`, () => HttpResponse.json({ markingAvailable: false, marks: [] })),
    );
    renderWithProviders(<FinancieroTab studentId={9} student={student} puedeHabilitar roleBase="director" />);

    await screen.findByRole('heading', { name: /Paga por fuera/ });
    expect(screen.queryByRole('heading', { name: 'Datos de facturación' })).not.toBeInTheDocument();
  });
});
