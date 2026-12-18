import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { feeSimulationCharge, feeSimulationDiscount, feeSimulationFixture, simulationMoney, studentSearchItem } from '@/test/fixtures/feeSimulation';
import { currentMonth } from '@/features/billing/discounts/grantForm';
import { FeeSimulatorPage } from './FeeSimulatorPage';

const API = 'http://localhost:8080';
const AMOUNT_TOTAL = /^\$\s50\.400,00$/;

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['ADMINISTRATIVO'] } }),
}));

vi.setConfig({ testTimeout: 30000 });

const luciaPerez = studentSearchItem({ id: 9, nombre: 'Lucía', apellido: 'Pérez', dni: '40123456' });
const martinPerez = studentSearchItem({ id: 10, nombre: 'Martín', apellido: 'Pérez', dni: '38765432', username: '38765432', email: 'martin.perez@demo.test' });

function renderSimulator() {
  return renderWithProviders(
    <Routes>
      <Route path="/:role/simulador-de-cuota" element={<FeeSimulatorPage />} />
    </Routes>,
    { route: '/administrativo/simulador-de-cuota' },
  );
}

function mockStudents({ programs = [{ id: 4, programId: 2, programName: 'Tecnicatura en Programación', status: 'ENROLLED' }], courses = [] } = {}) {
  server.use(
    http.get(`${API}/students`, ({ request }) => {
      const search = new URL(request.url).searchParams.get('search') ?? '';
      const items = [luciaPerez, martinPerez].filter((student) => `${student.apellido} ${student.nombre} ${student.dni}`.toLowerCase().includes(search.toLowerCase()));
      return HttpResponse.json({ items, page: 0, size: 25, totalElements: items.length });
    }),
    http.get(`${API}/students/9/program-enrollments`, () => HttpResponse.json(programs)),
    http.get(`${API}/students/9/course-enrollments`, () => HttpResponse.json(courses)),
  );
}

function mockSimulation({ body = feeSimulationFixture(), status = 200, onRequest } = {}) {
  server.use(
    http.post(`${API}/fee-simulations`, async ({ request }) => {
      onRequest?.(await request.json());
      return HttpResponse.json(body, { status });
    }),
  );
}

async function chooseStudentAndEnrollment(user, enrollmentValue = 'program-4') {
  await user.type(screen.getByRole('combobox', { name: 'Alumno' }), 'Pérez');
  await user.click(await screen.findByRole('option', { name: /Pérez, Lucía/ }));
  await user.selectOptions(await screen.findByRole('combobox', { name: 'Inscripción' }), enrollmentValue);
}

describe('FeeSimulatorPage', () => {
  it('showsAnEmptyStateAndADisabledSimulateButtonBeforeAnyQuery', async () => {
    mockStudents();
    renderSimulator();

    expect(await screen.findByText('Elegí un alumno para simular')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Simular' })).toBeDisabled();
  });

  it('explainsHowToSearchAndWhySimulateIsLocked', async () => {
    mockStudents();
    const user = userEvent.setup();
    renderSimulator();

    expect(await screen.findByText('Escribí al menos 2 letras y elegí una opción de la lista.')).toBeInTheDocument();
    expect(screen.getByText('El resultado muestra el descuento que gana y cuánto paga, sin emitir ni cobrar.')).toBeInTheDocument();
    await user.hover(screen.getByRole('button', { name: 'Simular' }).parentElement);
    expect((await screen.findAllByText('Elegí un alumno para simular.')).length).toBeGreaterThan(0);
  });

  it('keepsSimulateDisabledUntilStudentEnrollmentAndPeriodAreChosen', async () => {
    mockStudents();
    const user = userEvent.setup();
    renderSimulator();

    await user.type(screen.getByRole('combobox', { name: 'Alumno' }), 'Pérez');
    await user.click(await screen.findByRole('option', { name: /Pérez, Lucía/ }));

    expect(await screen.findByRole('combobox', { name: 'Inscripción' })).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Simular' })).toBeDisabled();

    await user.selectOptions(screen.getByRole('combobox', { name: 'Inscripción' }), 'program-4');

    expect(screen.getByRole('button', { name: 'Simular' })).toBeEnabled();
  });

  it('showsTheChargeAmountTheWinningDiscountAndTheDiscardedOnesWithTheirReason', async () => {
    mockStudents();
    const requests = [];
    mockSimulation({ onRequest: (body) => requests.push(body) });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    const result = await screen.findByRole('region', { name: /Cargos de marzo 2027/ });
    expect(within(result).getByText(AMOUNT_TOTAL)).toBeInTheDocument();
    expect(within(result).getByText('Gana')).toBeInTheDocument();
    expect(within(result).getAllByText('Descartado')).toHaveLength(2);
    expect(within(result).getByText('Otro descuento es más favorable para esta cuota.')).toBeInTheDocument();
    expect(within(result).getByText('No corresponde a este tipo de cargo.')).toBeInTheDocument();
    expect(requests).toEqual([{ enrollmentType: 'PROGRAM', enrollmentId: 4, period: currentMonth() }]);
  });

  it('marksTheResultAsOutdatedWhenTheQueryChanges', async () => {
    mockStudents();
    mockSimulation();
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));
    await screen.findByText(AMOUNT_TOTAL);

    await user.type(screen.getByRole('combobox', { name: 'Alumno' }), 'x');

    expect(await screen.findByText('La consulta cambió. Tocá «Simular» para actualizar el resultado.')).toBeInTheDocument();
  });

  it('offersARetryAfterAnErrorAndShowsTheResultWhenItSucceeds', async () => {
    mockStudents();
    let attempts = 0;
    server.use(
      http.post(`${API}/fee-simulations`, () => {
        attempts += 1;
        if (attempts === 1) return HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: true }, { status: 500 });
        return HttpResponse.json(feeSimulationFixture());
      }),
    );
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));
    await user.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText(AMOUNT_TOTAL)).toBeInTheDocument();
    expect(attempts).toBe(2);
  });

  it('showsThePermissionMessageWhenTheSimulationIsForbidden', async () => {
    mockStudents();
    mockSimulation({ body: { code: 'FORBIDDEN', retryable: false }, status: 403 });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('No tenés permiso para ver esta pantalla')).toBeInTheDocument();
  });

  it('tellsTheStaffWhenTheStudentHasNoEnrollments', async () => {
    mockStudents({ programs: [], courses: [] });
    const user = userEvent.setup();
    renderSimulator();

    await user.type(screen.getByRole('combobox', { name: 'Alumno' }), 'Pérez');
    await user.click(await screen.findByRole('option', { name: /Pérez, Lucía/ }));

    expect(await screen.findByText('Este alumno no tiene inscripciones')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Simular' })).toBeDisabled();
  });

  it('showsAnAlreadyIssuedChargeWithALinkToTheStudentInvoices', async () => {
    mockStudents();
    mockSimulation({
      body: feeSimulationFixture({
        charges: [feeSimulationCharge({ outcome: 'ALREADY_ISSUED', existingInvoiceId: 77, discounts: [] })],
      }),
    });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('Este cargo ya está emitido')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ver las cuotas del alumno' })).toHaveAttribute('href', '/administrativo/facturacion?alumno=9');
  });

  it('showsARejectedChargeWithAGenericReason', async () => {
    mockStudents();
    mockSimulation({
      body: feeSimulationFixture({ charges: [feeSimulationCharge({ outcome: 'REJECTED', discounts: [] })] }),
    });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('Cargo rechazado')).toBeInTheDocument();
    expect(screen.getByText('No se puede emitir este cargo con la configuración actual.')).toBeInTheDocument();
  });

  it('explainsWhyThereAreNoChargesWhenTheInstallmentWasAlreadyIssued', async () => {
    mockStudents();
    mockSimulation({ body: feeSimulationFixture({ charges: [], planningDecisionCodes: ['ELIGIBLE', 'ALREADY_ISSUED'] }) });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('No se emite ningún cargo en este período')).toBeInTheDocument();
    expect(screen.getByText('La cuota de este período ya fue emitida.')).toBeInTheDocument();
  });

  it('explainsWhyThereAreNoChargesWhenTheEnrollmentIsNotEligible', async () => {
    mockStudents();
    mockSimulation({ body: feeSimulationFixture({ charges: [], planningDecisionCodes: ['SUSPENDED_OR_WITHDRAWN'] }) });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('La inscripción está suspendida o dada de baja por falta de pago.')).toBeInTheDocument();
  });

  it('showsAChargeWithoutAPriceAndKeepsTheOtherChargesOfTheSimulation', async () => {
    mockStudents();
    mockSimulation({
      body: feeSimulationFixture({
        charges: [
          feeSimulationCharge({ feeType: 'ENROLLMENT_FEE', outcome: 'NO_PRICE', listPrice: null, marketingDiscount: null, priceWithMarketing: null, total: null, discounts: [] }),
          feeSimulationCharge(),
        ],
      }),
    });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('Sin precio vigente')).toBeInTheDocument();
    expect(screen.getByText('Este cargo no tiene un precio vigente en el período elegido. Cargá el precio para poder simularlo.')).toBeInTheDocument();
    expect(screen.getAllByText('Simulación · no se emite ni se cobra')).toHaveLength(1);
  });

  it('explainsTheRejectionWithAnActionableMessageWhenTheCodeIsKnown', async () => {
    mockStudents();
    mockSimulation({
      body: feeSimulationFixture({
        charges: [feeSimulationCharge({ outcome: 'REJECTED', rejectionCodes: ['ENROLLMENT_FEE_SLOT_NOT_CONFIGURED'], discounts: [] })],
      }),
    });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('La carrera no tiene configurada esta matrícula. Configurala en el año lectivo.')).toBeInTheDocument();
  });

  it('showsADashWhenADiscountSavesNothing', async () => {
    mockStudents();
    mockSimulation({
      body: feeSimulationFixture({
        charges: [feeSimulationCharge({ discounts: [feeSimulationDiscount({ saving: simulationMoney('0.00'), winner: false, discardCode: 'DISCOUNT_NOT_APPLICABLE_TO_INVOICE_TYPE' })] })],
      }),
    });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('—')).toBeInTheDocument();
  });

  it('showsTheLoadingStateWhileTheSimulationRuns', async () => {
    mockStudents();
    server.use(http.post(`${API}/fee-simulations`, async () => {
      await new Promise(() => {});
    }));
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('Calculando la cuota…')).toBeInTheDocument();
  });

  it('movesThroughTheStudentsWithTheArrowKeysAndClosesTheListWithEscape', async () => {
    mockStudents();
    const user = userEvent.setup();
    renderSimulator();

    const input = screen.getByRole('combobox', { name: 'Alumno' });
    await user.type(input, 'Pérez');
    expect(await screen.findByRole('option', { name: /Pérez, Lucía/ })).toBeInTheDocument();

    await user.keyboard('{ArrowDown}');
    expect(screen.getByRole('option', { name: /Pérez, Lucía/ })).toHaveAttribute('aria-selected', 'true');
    expect(input).toHaveAttribute('aria-activedescendant', screen.getByRole('option', { name: /Pérez, Lucía/ }).id);

    await user.keyboard('{Escape}');
    expect(screen.queryByRole('option', { name: /Pérez, Lucía/ })).not.toBeInTheDocument();
    expect(input).toHaveAttribute('aria-expanded', 'false');
  });

  it('saysThatNoDiscountApplieswhenTheChargeHasNone', async () => {
    mockStudents();
    mockSimulation({ body: feeSimulationFixture({ charges: [feeSimulationCharge({ discounts: [] })] }) });
    const user = userEvent.setup();
    renderSimulator();

    await chooseStudentAndEnrollment(user);
    await user.click(screen.getByRole('button', { name: 'Simular' }));

    expect(await screen.findByText('Sin descuentos aplicables para este cargo.')).toBeInTheDocument();
  });

  it('showsNoResultsWhenTheSearchMatchesNoStudent', async () => {
    mockStudents();
    const user = userEvent.setup();
    renderSimulator();

    await user.type(screen.getByRole('combobox', { name: 'Alumno' }), 'Zzzz');

    expect((await screen.findAllByText('Sin resultados para esa búsqueda.')).length).toBeGreaterThan(0);
  });
});
