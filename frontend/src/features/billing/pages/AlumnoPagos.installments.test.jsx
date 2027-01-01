import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { creditBalanceFixture, discountFixture, invoiceFixture, money } from '@/test/fixtures/invoices';
import { AlumnoPagos } from './AlumnoPagos';

const API = 'http://localhost:8080';

function Destination() {
  return <div data-testid="destination">{useLocation().pathname}</div>;
}

function billing(productName, invoices) {
  return { enrollmentId: 1, enrollmentType: 'ProgramEnrollment', productId: 1, productName, paymentStatus: 'UP_TO_DATE', paymentStatusUpdatedAt: '2026-09-01T10:00:00', invoices };
}

function mountWithInstallments({ route = '/alumno/pagos', programInvoices, courseInvoices = [] } = {}) {
  server.use(
    http.get(`${API}/me/credit-balance`, () => HttpResponse.json(creditBalanceFixture('0.00'))),
    http.get(`${API}/me/program-enrollments`, () =>
      HttpResponse.json([{ id: 1, studentId: 1, programId: 2, programName: 'Tecnicatura en Diseño', status: 'ENROLLED', enrollmentDate: '2026-03-01T10:00:00' }]),
    ),
    http.get(`${API}/me/course-enrollments`, () =>
      HttpResponse.json(courseInvoices.length ? [{ id: 5, studentId: 1, courseId: 9, courseName: 'Curso de Fotografía', status: 'ENROLLED', enrollmentDate: '2026-04-01T10:00:00' }] : []),
    ),
    http.get(`${API}/me/program-enrollments/1/invoices`, () => HttpResponse.json(billing('Tecnicatura en Diseño', programInvoices))),
    http.get(`${API}/me/course-enrollments/5/invoices`, () => HttpResponse.json(billing('Curso de Fotografía', courseInvoices))),
  );
  return renderWithProviders(
    <Routes>
      <Route path="/alumno/pagos" element={<AlumnoPagos />} />
      <Route path="*" element={<Destination />} />
    </Routes>,
    { route },
  );
}

const MIXED_INVOICES = [
  invoiceFixture({ id: 1, period: '2026-03', dueDate: '2026-03-10', paymentStatus: 'PAID', paid: '48000.00' }),
  invoiceFixture({ id: 2, period: '2026-04', dueDate: '2026-04-10', paymentStatus: 'PAID', paid: '48000.00' }),
  invoiceFixture({ id: 3, period: '2026-05', dueDate: '2026-05-10', paymentStatus: 'OVERDUE' }),
  invoiceFixture({ id: 4, period: '2099-06', dueDate: '2099-06-10', paymentStatus: 'PENDING' }),
  invoiceFixture({ id: 5, period: '2099-07', dueDate: '2099-07-10', paymentStatus: 'PENDING' }),
  invoiceFixture({ id: 6, period: '2099-08', dueDate: '2099-08-10', paymentStatus: 'PENDING' }),
];

function chip(name) {
  return screen.getByRole('button', { name });
}

describe('AlumnoPagos installments', () => {
  it('listsInstallmentsDirectlyWithCareerSubtitleAndRangeFooter', async () => {
    mountWithInstallments({ programInvoices: MIXED_INVOICES });

    expect(await screen.findByText('Cuota mensual · may 2026')).toBeInTheDocument();
    expect(screen.getAllByText('Tecnicatura en Diseño')).toHaveLength(MIXED_INVOICES.length);
    expect(screen.getByRole('columnheader', { name: 'Concepto' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Vencimiento' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Importe' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Estado' })).toBeInTheDocument();
    expect(screen.queryByText('Inscripto desde')).not.toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–6 de 6');
    expect(screen.getByPlaceholderText('Buscar concepto o carrera…')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Mis notas de crédito' })).toHaveAttribute('href', '/alumno/pagos/notas-de-credito');
  });

  it('keepsTheSearchBoxShortInsteadOfStretchingItAcrossTheRow', async () => {
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · may 2026');

    const box = screen.getByPlaceholderText('Buscar concepto o carrera…').parentElement;
    expect(box).toHaveClass('md:w-1/3', 'md:max-w-xs');
    expect(box).not.toHaveClass('sm:flex-1');
    expect(box).not.toHaveClass('md:max-w-none');
  });

  it('showsEachFilterWithItsCounter', async () => {
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · may 2026');

    expect(chip('Todas 6')).toHaveAttribute('aria-pressed', 'true');
    expect(chip('Pendientes 3')).toBeInTheDocument();
    expect(chip('Vencidas 1')).toBeInTheDocument();
    expect(chip('Pagadas 2')).toBeInTheDocument();
  });

  it.each([
    ['Pendientes 3', 'Pendiente', 3],
    ['Vencidas 1', 'Vencida', 1],
    ['Pagadas 2', 'Pagada', 2],
  ])('filtersByStatusWhen%sIsPressed', async (chipName, pillLabel, expectedRows) => {
    const user = userEvent.setup();
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · may 2026');

    await user.click(chip(chipName));

    expect(chip(chipName)).toHaveAttribute('aria-pressed', 'true');
    const rows = screen.getAllByRole('row').slice(1);
    expect(rows).toHaveLength(expectedRows);
    rows.forEach((row) => expect(within(row).getByText(pillLabel)).toBeInTheDocument());
    expect(screen.getByRole('status')).toHaveTextContent(`Mostrando 1–${expectedRows} de ${expectedRows}`);
  });

  it('startsOnTheOverdueFilterFromTheUrl', async () => {
    mountWithInstallments({ route: '/alumno/pagos?status=overdue', programInvoices: MIXED_INVOICES });

    expect(await screen.findByText('Cuota mensual · may 2026')).toBeInTheDocument();
    expect(chip('Vencidas 1')).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getAllByRole('row')).toHaveLength(2);
  });

  it('goesBackToAllInstallmentsFromAFilter', async () => {
    const user = userEvent.setup();
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · may 2026');

    await user.click(chip('Pagadas 2'));
    await user.click(chip('Todas 6'));

    expect(screen.getAllByRole('row')).toHaveLength(7);
  });

  it('searchesByConceptAndCareerAndRecomputesTheCounters', async () => {
    const user = userEvent.setup();
    mountWithInstallments({
      programInvoices: MIXED_INVOICES,
      courseInvoices: [invoiceFixture({ id: 20, invoiceType: 'EXAM_FEE', period: null, dueDate: '2026-06-01', paymentStatus: 'OVERDUE' })],
    });
    await screen.findByText('Cuota mensual · may 2026');
    expect(chip('Todas 7')).toBeInTheDocument();

    await user.type(screen.getByPlaceholderText('Buscar concepto o carrera…'), 'fotograf');

    expect(chip('Todas 1')).toBeInTheDocument();
    expect(chip('Vencidas 1')).toBeInTheDocument();
    expect(chip('Pendientes 0')).toBeInTheDocument();
    expect(screen.getAllByRole('row')).toHaveLength(2);
    expect(screen.getByText('Derecho a examen')).toBeInTheDocument();
  });

  it('narrowsTheInstallmentsToTheChosenCareerWithItsSelector', async () => {
    const user = userEvent.setup();
    mountWithInstallments({
      programInvoices: MIXED_INVOICES,
      courseInvoices: [invoiceFixture({ id: 20, invoiceType: 'EXAM_FEE', period: null, dueDate: '2026-06-01', paymentStatus: 'OVERDUE' })],
    });
    await screen.findByText('Cuota mensual · may 2026');
    expect(chip('Todas 7')).toBeInTheDocument();

    await user.click(screen.getByRole('combobox', { name: 'Carrera' }));
    await user.click(await screen.findByRole('option', { name: 'Curso de Fotografía' }));

    expect(chip('Todas 1')).toBeInTheDocument();
    expect(screen.getAllByRole('row')).toHaveLength(2);
    expect(screen.getByText('Derecho a examen')).toBeInTheDocument();
    expect(screen.queryByText('Cuota mensual · may 2026')).not.toBeInTheDocument();
  });

  it('listsUnpaidInstallmentsOldestFirstAndThenThePaidOnes', async () => {
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · may 2026');

    const concepts = screen.getAllByRole('row').slice(1).map((row) => within(row).getAllByRole('cell')[0].textContent);
    expect(concepts.map((text) => text.match(/Cuota mensual · (\w+)/)[1])).toEqual(['may', 'jun', 'jul', 'ago', 'abr', 'mar']);
  });

  it('showsTheSearchEmptyStateWhenNothingMatches', async () => {
    const user = userEvent.setup();
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · may 2026');

    await user.type(screen.getByPlaceholderText('Buscar concepto o carrera…'), 'zzz');

    expect(screen.getByText('No hay resultados para esa búsqueda.')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it.each([
    ['Pendientes 0', 'No tenés cuotas pendientes.', ['PAID', 'OVERDUE']],
    ['Vencidas 0', 'No tenés cuotas vencidas.', ['PAID', 'PENDING']],
    ['Pagadas 0', 'No tenés cuotas pagadas.', ['OVERDUE', 'PENDING']],
  ])('showsTheEmptyStateWhen%sHasNoRows', async (chipName, message, statuses) => {
    const user = userEvent.setup();
    mountWithInstallments({
      programInvoices: statuses.map((paymentStatus, index) => invoiceFixture({ id: index + 1, period: `2026-0${index + 3}`, dueDate: `2026-0${index + 3}-10`, paymentStatus })),
    });
    await screen.findByRole('table');

    await user.click(chip(chipName));

    expect(screen.getByText(message)).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('showsAnEmptyStateWhenThereAreNoInstallments', async () => {
    mountWithInstallments({ programInvoices: [] });

    expect(await screen.findByText('Todavía no tenés cuotas.')).toBeInTheDocument();
    expect(chip('Todas 0')).toBeInTheDocument();
  });

  it('showsAnEmptyStateWhenThereAreNoEnrollments', async () => {
    server.use(
      http.get(`${API}/me/credit-balance`, () => HttpResponse.json(creditBalanceFixture('0.00'))),
      http.get(`${API}/me/program-enrollments`, () => HttpResponse.json([])),
      http.get(`${API}/me/course-enrollments`, () => HttpResponse.json([])),
    );
    renderWithProviders(<AlumnoPagos />, { route: '/alumno/pagos' });

    expect(await screen.findByText('No tenés inscripciones activas.')).toBeInTheDocument();
  });

  it('showsRetryWhenInstallmentsFailToLoad', async () => {
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    server.use(http.get(`${API}/me/program-enrollments/1/invoices`, () => HttpResponse.json(errorBody('INTERNAL_ERROR', { retryable: true }), { status: 500 })));

    expect(await screen.findByText('No pudimos cargar tus cuotas')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
    expect(chip('Todas –')).toBeInTheDocument();
  });

  it('enablesPaymentOnlyForTheOldestUnpaidInvoiceAndSaysWhichOneGoesFirst (D-188)', async () => {
    mountWithInstallments({ programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · may 2026');

    const buttons = screen.getAllByRole('button', { name: 'Pagar' });
    expect(buttons[0]).toBeEnabled();
    buttons.slice(1).forEach((button) => expect(button).toBeDisabled());
    expect(screen.getAllByText('Primero pagá: Cuota mensual · may 2026')).toHaveLength(3);
  });

  it('keepsTheAdmissionInvoicePayableDespiteOlderDebt', async () => {
    mountWithInstallments({
      programInvoices: [
        invoiceFixture({ id: 1, period: '2026-05', dueDate: '2026-05-10', paymentStatus: 'OVERDUE' }),
        invoiceFixture({ id: 2, period: null, invoiceType: 'ENROLLMENT_FEE', dueDate: '2099-06-10', issuingReason: 'PROGRAM_ADMISSION' }),
      ],
    });
    await screen.findByText('Cuota mensual · may 2026');

    screen.getAllByRole('button', { name: 'Pagar' }).forEach((button) => expect(button).toBeEnabled());
  });

  it('showsTheDebitNoteUnderItsInstallmentAsItsOwnDocument (D-188)', async () => {
    const user = userEvent.setup();
    mountWithInstallments({
      programInvoices: [
        invoiceFixture({ id: 9, invoiceType: 'LATE_FEE', period: '2026-04', dueDate: '2099-01-10', total: '2400.00', originInvoiceId: 1, invoiceNumber: 'ND-00000012', documentType: 'DEBIT_NOTE' }),
        invoiceFixture({ id: 1, period: '2026-04', dueDate: '2026-04-10', paymentStatus: 'OVERDUE' }),
        invoiceFixture({ id: 2, period: '2026-05', dueDate: '2026-05-10', paymentStatus: 'OVERDUE' }),
      ],
    });
    await screen.findByText('Nota de débito ND-00000012');

    const rows = screen.getAllByRole('row').slice(1);
    expect(rows[0]).toHaveTextContent('Cuota mensual · abr 2026');
    expect(rows[1]).toHaveTextContent('Nota de débito ND-00000012');
    expect(rows[1]).toHaveTextContent('Recargo por mora de Cuota mensual · abr 2026');
    expect(rows[2]).toHaveTextContent('Cuota mensual · may 2026');

    await user.click(screen.getByRole('button', { name: 'Ver detalle de Nota de débito ND-00000012' }));
    expect(screen.getByText(/Nota de débito ND-00000012 ·/)).toBeInTheDocument();
  });

  it('showsTheUnpaidTotalAndTheOverdueAmountOfTheWholeAccountWhileFiltering (D-200)', async () => {
    mountWithInstallments({ route: '/alumno/pagos?status=paid', programInvoices: MIXED_INVOICES });
    await screen.findByText('Cuota mensual · abr 2026');

    expect(screen.getByText('Total impago').parentElement).toHaveTextContent('$ 192.000');
    expect(screen.getByText('Vencido').parentElement).toHaveTextContent('$ 48.000');
  });

  it('showsWhyTheReceiptWasRejectedAndLetsTheStudentSendItAgain', async () => {
    server.use(
      http.get(`${API}/me/bank-transfer-receipts`, () =>
        HttpResponse.json([{ id: 301, invoiceId: 3, status: 'REJECTED', rejectionReason: 'Es de otro período', uploadedAt: '2026-10-01T10:00:00' }]),
      ),
    );
    mountWithInstallments({ programInvoices: MIXED_INVOICES });

    expect(await screen.findByText('Comprobante rechazado: Es de otro período')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Volver a enviar' })).toBeEnabled();
  });

  it('skipsTheInvoiceUnderReviewAndEnablesTheNextOne', async () => {
    server.use(
      http.get(`${API}/me/bank-transfer-receipts`, () =>
        HttpResponse.json([{ id: 300, invoiceId: 3, status: 'PENDING_REVIEW', uploadedAt: '2026-10-01T10:00:00' }]),
      ),
    );
    const user = userEvent.setup();
    mountWithInstallments({ programInvoices: MIXED_INVOICES });

    expect(await screen.findByRole('button', { name: 'Ver estado' })).toBeInTheDocument();
    const buttons = screen.getAllByRole('button', { name: 'Pagar' });
    expect(buttons[0]).toBeEnabled();
    await user.click(buttons[0]);
    expect(await screen.findByTestId('destination')).toHaveTextContent('/alumno/pagos/4/seleccion');
  });

  it('showsThePaymentDateAndEachPaymentInTheExpandedDetail', async () => {
    const user = userEvent.setup();
    mountWithInstallments({
      programInvoices: [
        invoiceFixture({
          id: 1,
          period: '2026-03',
          dueDate: '2026-03-10',
          paymentStatus: 'PAID',
          paid: '48000.00',
          paymentDate: '2026-03-12T09:05:00',
          payments: [
            { paymentId: 1, method: 'MERCADO_PAGO', cardType: 'CREDIT', cardInstallments: 3, externalReference: '998877', amountApplied: money('48000.00'), paymentTotal: money('48000.00'), paidAt: '2026-03-12T09:05:00' },
          ],
        }),
      ],
    });
    await screen.findByText('Cuota mensual · mar 2026');
    expect(screen.getByText('12/03/2026')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Ver detalle de Cuota mensual · mar 2026' }));

    expect(screen.getByText('Mercado Pago · Tarjeta de crédito · 3 cuotas')).toBeInTheDocument();
    expect(screen.getByText(/Ref\. 998877/)).toBeInTheDocument();
  });

  it('saysWhenAScholarshipCoversTheWholeInstallment', async () => {
    mountWithInstallments({
      programInvoices: [invoiceFixture({ id: 1, period: '2026-03', dueDate: '2026-03-10', total: '0.00', paymentStatus: 'PAID', discount: discountFixture() })],
    });

    expect(await screen.findByText('Cubierta 100% por beca')).toBeInTheDocument();
  });

  it('paginatesWithTheStandardFooter', async () => {
    const user = userEvent.setup();
    const many = Array.from({ length: 30 }, (_, index) =>
      invoiceFixture({ id: index + 1, period: `2026-${String((index % 12) + 1).padStart(2, '0')}`, dueDate: `2026-${String((index % 12) + 1).padStart(2, '0')}-10`, paymentStatus: 'PAID' }),
    );
    mountWithInstallments({ programInvoices: many });

    expect(await screen.findByRole('status')).toHaveTextContent('Mostrando 1–10 de 30');
    expect(screen.getAllByRole('row')).toHaveLength(11);
    await user.click(screen.getByRole('button', { name: /Siguiente/ }));
    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 11–20 de 30');
    expect(screen.getAllByRole('row')).toHaveLength(11);
  });

  it('keepsTheDiscountsTab', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/me/student-discounts`, () => HttpResponse.json([])));
    mountWithInstallments({ programInvoices: MIXED_INVOICES });

    await user.click(await screen.findByRole('tab', { name: 'Mis descuentos' }));

    expect(screen.queryByPlaceholderText('Buscar concepto o carrera…')).not.toBeInTheDocument();
  });
});
