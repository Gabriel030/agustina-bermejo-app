import { cloneElement } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { FinancialDashboardPage } from './FinancialDashboardPage';
import { currentMonth, formatPointsDelta, rangeFor, shiftMonth } from './dashboardMetrics';
import { permissionsOf } from '@/test/mocks/rolePermissions';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

vi.mock('recharts', async (importOriginal) => {
  const original = await importOriginal();
  return { ...original, ResponsiveContainer: ({ children }) => cloneElement(children, { width: 640, height: 260 }) };
});

const API = 'http://localhost:8080';
const normalize = (text) => text.replace(/\s/g, ' ');

function monthsOf(url) {
  const params = new URL(url).searchParams;
  const months = [];
  let [year, month] = params.get('from').split('-').map(Number);
  const [lastYear, lastMonth] = params.get('to').split('-').map(Number);
  while (year < lastYear || (year === lastYear && month <= lastMonth)) {
    months.push(`${year}-${String(month).padStart(2, '0')}`);
    month += 1;
    if (month > 12) {
      year += 1;
      month = 1;
    }
  }
  return months;
}

function filled(months, last, previous, fill = null) {
  return months.map((_, index) => (index === months.length - 1 ? last : index === months.length - 2 ? previous : fill));
}

const money = (amount, currency = 'ARS') => ({ amount, currency });

function onTimeMetric(url, { goal = true, last = 80, previous = 75, evaluation = 'BELOW' } = {}) {
  const months = monthsOf(url);
  return {
    panel: 'on-time-payment',
    available: true,
    partial: false,
    months,
    series: [
      { key: 'onTimePercent', unit: 'PERCENT', values: filled(months, last, previous) },
      { key: 'consideredInvoices', unit: 'COUNT', values: filled(months, 40, 38, 0) },
      { key: 'averageDelayDays', unit: 'DAYS', values: filled(months, 4.5, 3) },
      { key: 'collected', unit: 'MONEY', values: filled(months, money('500000.00'), money('450000.00'), money('0.00')) },
    ],
    ...(goal
      ? {
          goal: {
            indicator: 'ON_TIME_PAYMENT',
            comparator: 'AT_LEAST',
            thresholdPercent: 85,
            evaluation: months.map((_, index) => (index === months.length - 1 ? evaluation : 'NO_DATA')),
          },
        }
      : {}),
  };
}

function issuedMetric(url) {
  const months = monthsOf(url);
  return {
    panel: 'issued-invoices',
    available: true,
    partial: false,
    months,
    series: [
      { key: 'zeroTotalScholarship', unit: 'COUNT', values: filled(months, 1, 0, 0) },
      { key: 'count.MONTHLY_INSTALLMENT', unit: 'COUNT', values: filled(months, 38, 30, 0) },
      { key: 'count.ENROLLMENT_FEE', unit: 'COUNT', values: filled(months, 2, 1, 0) },
      { key: 'amount.MONTHLY_INSTALLMENT', unit: 'MONEY', values: filled(months, money('380000.00'), money('300000.00'), money('0.00')) },
      { key: 'amount.ENROLLMENT_FEE', unit: 'MONEY', values: filled(months, money('10000.00'), money('5000.00'), money('0.00')) },
    ],
  };
}

function lateFeesMetric(url, available = true) {
  const months = monthsOf(url);
  if (!available) return { panel: 'late-fees', available: false, partial: false, months, series: [] };
  return {
    panel: 'late-fees',
    available: true,
    partial: false,
    months,
    series: [
      { key: 'issuedCount', unit: 'COUNT', values: filled(months, 5, 7, 0) },
      { key: 'annulledCount', unit: 'COUNT', values: filled(months, 1, 0, 0) },
      { key: 'issuedAmount', unit: 'MONEY', values: filled(months, money('25000.00'), money('35000.00'), money('0.00')) },
    ],
  };
}

function emptyMetric(panel, url) {
  return { panel, available: true, partial: false, months: monthsOf(url), series: [] };
}

function remindersMetric(url, withGoal) {
  const months = monthsOf(url);
  const count = (last, previous) => ({ unit: 'COUNT', values: filled(months, last, previous, 0) });
  return {
    panel: 'collection-reminders',
    available: true,
    partial: false,
    months,
    series: [
      { key: 'sent', ...count(620, 300) },
      { key: 'suppressed', ...count(40, 10) },
      { key: 'deferred', ...count(30, 0) },
      { key: 'failed', ...count(5, 0) },
      { key: 'sentByChannel.EMAIL', ...count(500, 250) },
      { key: 'sentByChannel.IN_APP', ...count(120, 50) },
      { key: 'suppressedByReason.OPTED_OUT', ...count(40, 10) },
      { key: 'deferredByReason.DAILY_CAP_REACHED', ...count(30, 0) },
      { key: 'paidWithin72HoursPercent', unit: 'PERCENT', values: filled(months, 30, 20) },
    ],
    ...(withGoal && { goal: { indicator: 'REMINDER_PAYMENT_WITHIN_72H', comparator: 'AT_LEAST', thresholdPercent: 70, evaluation: months.map((_, index) => (index === months.length - 1 ? 'BELOW' : 'NO_DATA')) } }),
  };
}

function programBarsMetric(url) {
  const months = monthsOf(url);
  return {
    panel: 'on-time-by-program',
    available: true,
    partial: false,
    months,
    series: [
      { key: 'onTimePercent.program.5', unit: 'PERCENT', values: months.map(() => 92) },
      { key: 'onTimePercent.program.7', unit: 'PERCENT', values: months.map(() => 63) },
      { key: 'consideredInvoices.program.5', unit: 'COUNT', values: months.map(() => 40) },
    ],
  };
}

function ageBarsMetric(url) {
  const months = monthsOf(url);
  const counts = { FROM_1_TO_30: 54, FROM_31_TO_60: 27, FROM_61_TO_90: 13, OVER_90: 9 };
  return {
    panel: 'overdue-students-by-age',
    available: true,
    partial: false,
    months,
    series: Object.entries(counts).map(([bucket, count]) => ({ key: `students.${bucket}`, unit: 'COUNT', values: months.map(() => count) })),
  };
}

const BAR_PANELS = ['on-time-by-program', 'overdue-students-by-age'];

function billingMetricRequests(requests) {
  return requests.filter((url) => url.pathname.startsWith('/billing/metrics/'));
}

function install({ currencies = ['ARS'], serverCurrencies = currencies, onTime = {}, lateFeesAvailable = true, failing = [], reminderGoal = false, requests = [], refusals = [], dashboardStatus = 200, debtorsStatus = 200, debtorRequests = [], debtorPages = 1, discounts, firstMonth = '2020-01', emptyBars = false } = {}) {
  server.use(
    http.get(`${API}/financial-dashboard`, () =>
      dashboardStatus !== 200 ? new HttpResponse(null, { status: dashboardStatus }) : HttpResponse.json({
        studentsInDebt: 12,
        studentsUpToDate: 140,
        totalsByCurrency: currencies.map((currency) => ({
          totalDebt: money('1743500.00', currency),
          monthlyProjected: money('1.00', currency),
          monthlyCollected: money('1.00', currency),
          monthlyDebt: money('1.00', currency),
        })),
      }),
    ),
    http.get(`${API}/financial-dashboard/debtors/page`, ({ request }) => {
      const url = new URL(request.url);
      debtorRequests.push(url);
      const page = Number(url.searchParams.get('page'));
      const debtor = (id, fullName) => ({ studentId: id, fullName, dni: '30111222', enrollmentName: 'Tecnicatura', totalDebt: money('150000.00'), debtAgeDays: 20 });
      return debtorsStatus !== 200
        ? new HttpResponse(null, { status: debtorsStatus })
        : HttpResponse.json({ items: [page === 0 ? debtor(7, 'Ana Pérez') : debtor(8, 'Beto Gómez')], page, size: 25, totalElements: debtorPages * 25 });
    }),
    http.get(`${API}/notification-metrics/collection-reminders`, ({ request }) => {
      requests.push(new URL(request.url));
      if (failing.includes('collection-reminders')) return new HttpResponse(null, { status: 500 });
      return HttpResponse.json(remindersMetric(request.url, reminderGoal));
    }),
    http.get(`${API}/billing/metrics/first-month`, () => HttpResponse.json({ month: firstMonth })),
    http.get(`${API}/billing/metrics/:panel`, ({ request, params }) => {
      if (serverCurrencies.length > 1 && !new URL(request.url).searchParams.has('currency')) {
        refusals.push(new URL(request.url));
        return HttpResponse.json({ code: 'CURRENCY_REQUIRED', message: 'Hay cuentas en más de una moneda' }, { status: 400 });
      }
      requests.push(new URL(request.url));
      if (failing.includes(params.panel)) return new HttpResponse(null, { status: 500 });
      const currency = new URL(request.url).searchParams.get('currency') ?? serverCurrencies[0];
      const respond = (body) => HttpResponse.json({ ...body, currency });
      if (params.panel === 'on-time-payment') return respond(onTimeMetric(request.url, onTime));
      if (params.panel === 'on-time-by-program' && !emptyBars) return respond(programBarsMetric(request.url));
      if (params.panel === 'overdue-students-by-age' && !emptyBars) return respond(ageBarsMetric(request.url));
      if (params.panel === 'issued-invoices') return respond(issuedMetric(request.url));
      if (params.panel === 'discounts' && discounts) return respond(discounts(request.url));
      if (params.panel === 'late-fees') return respond(lateFeesMetric(request.url, lateFeesAvailable));
      return respond(emptyMetric(params.panel, request.url));
    }),
  );
}

async function openIssuingTab() {
  await userEvent.click(await screen.findByRole('tab', { name: 'Emisión' }));
}

describe('FinancialDashboardPage', () => {
  it('opens the Proyección tab with the forecast of the chosen currency and leaves the metric panels out', async () => {
    install();
    let forecastQuery = '';
    server.events.on('request:start', ({ request }) => {
      if (request.url.includes('/billing/forecast')) forecastQuery = new URL(request.url).search;
    });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await userEvent.click(await screen.findByRole('tab', { name: 'Proyección' }));

    expect(await screen.findByText('Es un techo.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Proyección de ingresos' })).toBeInTheDocument();
    expect(forecastQuery).toContain('currency=ARS');
    server.events.removeAllListeners();
  });

  it('e31 requests the financial dashboard only once on mount', async () => {
    install();
    let dashboardRequests = 0;
    server.use(
      http.get(`${API}/financial-dashboard`, () => {
        dashboardRequests += 1;
        return HttpResponse.json({ studentsInDebt: 12, studentsUpToDate: 140, totalsByCurrency: [{ totalDebt: money('1743500.00'), monthlyProjected: money('1.00'), monthlyCollected: money('1.00'), monthlyDebt: money('1.00') }] });
      }),
    );
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Alumnos al día');
    await screen.findByText('Ana Pérez');
    expect(dashboardRequests).toBe(1);
  });

  it('requests the metrics without waiting for the financial dashboard', async () => {
    const requests = [];
    install({ requests });
    let releaseDashboard;
    const dashboardReleased = new Promise((resolve) => {
      releaseDashboard = resolve;
    });
    server.use(
      http.get(`${API}/financial-dashboard`, async () => {
        await dashboardReleased;
        return HttpResponse.json({ studentsInDebt: 12, studentsUpToDate: 140, totalsByCurrency: [{ totalDebt: money('1743500.00'), monthlyProjected: money('1.00'), monthlyCollected: money('1.00'), monthlyDebt: money('1.00') }] });
      }),
    );
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await waitFor(() => expect(requests.some((url) => url.pathname.endsWith('/on-time-payment'))).toBe(true));

    releaseDashboard();
    await screen.findByText('Alumnos al día');
  });

  it('e31 does not request again the currency metrics when the first answer already carries the chosen currency', async () => {
    const requests = [];
    install({ requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Alumnos al día');
    await screen.findAllByText(/Por debajo de la meta/);
    const metricRequests = billingMetricRequests(requests).filter((url) => !url.pathname.endsWith('/first-month'));
    const keys = metricRequests.map((url) => `${url.pathname}${url.search}`);
    expect(new Set(keys).size).toBe(keys.length);
    expect(metricRequests.filter((url) => url.searchParams.has('currency'))).toEqual([]);
  });

  it('does not stay on a skeleton when the server needs a currency the dashboard did not list', async () => {
    const requests = [];
    install({ currencies: ['ARS'], serverCurrencies: ['ARS', 'USD'], requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findAllByText(/Por debajo de la meta/);
    expect(requests.some((url) => url.searchParams.get('currency') === 'ARS')).toBe(true);
    expect(screen.queryByText('No se pudo cargar')).not.toBeInTheDocument();
  });

  it('still shows the metrics when the financial dashboard fails', async () => {
    const requests = [];
    install({ dashboardStatus: 500, requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findAllByText(/Por debajo de la meta/);
    expect(requests.some((url) => url.pathname.endsWith('/on-time-payment'))).toBe(true);
  });

  it('asks again with the explicit currency when several currencies are in use without showing an error', async () => {
    const requests = [];
    const refusals = [];
    install({ currencies: ['ARS', 'USD'], requests, refusals });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Pago a término', { selector: 'h3' });
    await waitFor(() => expect(requests.some((url) => url.searchParams.get('currency') === 'ARS')).toBe(true));
    expect(refusals.length).toBeGreaterThan(0);
    expect(screen.queryByText('No se pudo cargar')).not.toBeInTheDocument();
  });

  it('e05 shows the reminders panel with its chart, the goal line and every breakdown in the table view', async () => {
    const requests = [];
    install({ requests, reminderGoal: true, onTime: { goal: false } });
    server.use(permissionsOf(() => ['director']));
    const { container } = renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const title = await screen.findByText('Avisos de cobranza', { selector: 'h3' });
    expect(title).toBeInTheDocument();
    await waitFor(() => expect(requests.some((url) => url.pathname === '/notification-metrics/collection-reminders')).toBe(true));
    await waitFor(() => expect(container.textContent).toContain('Meta 70 %'));

    const card = title.closest('[class*="p-5"]') ?? title.closest('section') ?? title.parentElement.parentElement;
    await userEvent.click(within(card).getByRole('button', { name: /Ver como tabla/ }));
    const table = await within(card).findByRole('table');
    for (const label of ['Enviados', 'Suprimidos', 'Diferidos', 'Fallidos', 'Mail', 'En la app', 'Prefirió no recibirlo', 'Tope diario de mails', 'Pagó dentro de 72 h']) {
      expect(within(table).getAllByText(label).length).toBeGreaterThan(0);
    }
  });

  it('e05 keeps the other panels when the reminders panel fails', async () => {
    install({ failing: ['collection-reminders'] });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    expect(await screen.findByText('Pago a término', { selector: 'h3' })).toBeInTheDocument();
    expect(await screen.findAllByRole('button', { name: /Reintentar/ })).not.toHaveLength(0);
  });

it('shows the reminder indicators of the chosen month above the chart', async () => {
  install();
  server.use(permissionsOf(() => ['director']));
  renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

  const card = (await screen.findByText('Avisos de cobranza', { selector: 'h3' })).closest('[class*="p-5"]');
  const sent = await within(card).findByText('Enviados', { selector: 'dt' });
  expect(within(sent.parentElement).getByText('620')).toBeInTheDocument();
  expect(within(card).getByText('Fallidos', { selector: 'dt' }).parentElement).toHaveTextContent('5');
  expect(within(card).getByText('Pagó dentro de 72 h', { selector: 'dt' }).parentElement).toHaveTextContent('30 %');
});

it('shows the uploaded receipts of the chosen month in the center of the donut and the review days as an indicator', async () => {
  install();
  server.use(
    http.get(`${API}/billing/metrics/receipts`, ({ request }) => {
      const months = monthsOf(request.url);
      return HttpResponse.json({
        panel: 'receipts',
        available: true,
        partial: false,
        months,
        series: [
          { key: 'uploaded', unit: 'COUNT', values: filled(months, 140, 90, 0) },
          { key: 'approved', unit: 'COUNT', values: filled(months, 100, 60, 0) },
          { key: 'appliedToDebt', unit: 'COUNT', values: filled(months, 20, 10, 0) },
          { key: 'rejected', unit: 'COUNT', values: filled(months, 20, 20, 0) },
          { key: 'averageReviewBusinessDays', unit: 'DAYS', values: filled(months, 2, 1, 0) },
        ],
      });
    }),
  );
  server.use(permissionsOf(() => ['director']));
  renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

  const card = (await screen.findByText('Comprobantes de transferencia', { selector: 'h3' })).closest('[class*="p-5"]');
  expect(await within(card).findByText('140')).toBeInTheDocument();
  expect(within(card).getByText('Subidos')).toBeInTheDocument();
  expect(within(card).getByText('Días hábiles de revisión', { selector: 'dt' }).parentElement).toHaveTextContent('2 días');
});

  it('d2-04 marks the month as below the goal on the card, the chart badge and draws the goal line', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    const { container } = renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const card = (await screen.findByText('Pago a término', { selector: 'div' })).closest('[class*="p-5"]');
    expect(await within(card).findByText('Por debajo de la meta')).toBeInTheDocument();
    expect(normalize(within(card).getByText(/80/).textContent)).toBe('80 %');
    await waitFor(() => expect(container.querySelector('.recharts-reference-line')).not.toBeNull());
    expect(container.textContent).toContain('Meta 85 %');
    expect(screen.getAllByText(/Por debajo de la meta/).length).toBeGreaterThanOrEqual(2);
  });

  it('d2-04 shows "Cumplida" when the month met the goal', async () => {
    install({ onTime: { last: 90, evaluation: 'MET' } });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    expect((await screen.findAllByText(/Cumplida/)).length).toBeGreaterThanOrEqual(1);
    expect(screen.queryByText(/Por debajo de la meta/)).not.toBeInTheDocument();
  });

  it('draws no goal line and no chip when the goal is not configured', async () => {
    install({ onTime: { goal: false } });
    server.use(permissionsOf(() => ['director']));
    const { container } = renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Pago a término', { selector: 'h3' });
    await waitFor(() => expect(container.querySelector('.recharts-line')).not.toBeNull());
    expect(container.querySelector('.recharts-reference-line')).toBeNull();
    expect(screen.queryByText(/Cumplida|Por debajo de la meta/)).not.toBeInTheDocument();
  });

  it('d2-07 shows the delta in percentage points against the previous month', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    expect(await screen.findByText('+5 pp')).toBeInTheDocument();
    expect(formatPointsDelta(5)).toBe('+5 pp');
    expect(formatPointsDelta(-2.5)).toBe('−2,5 pp');
    expect(formatPointsDelta(null)).toBeNull();
  });

  it('shows the invoices issued with the delta in invoices against the previous month', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const card = (await screen.findByText('Facturas emitidas')).closest('[class*="p-5"]');
    expect(await within(card).findByText('40')).toBeInTheDocument();
    expect(within(card).getByText(/\+9 facturas/)).toBeInTheDocument();
  });

  it('d2-05 shows "Disponible cuando esté la mora" for an unavailable panel while the others load', async () => {
    install({ lateFeesAvailable: false });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await openIssuingTab();

    expect(await screen.findByText('Disponible cuando esté la mora', { selector: 'div.font-heading' })).toBeInTheDocument();
    expect(await screen.findByText('Emisión mensual', { selector: 'h3' })).toBeInTheDocument();
    expect(screen.queryByText('No se pudo cargar')).not.toBeInTheDocument();
  });

  it('keeps the other panels when one fails and retries only that one', async () => {
    const requests = [];
    install({ failing: ['discounts'], requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await openIssuingTab();
    expect(await screen.findByText('No se pudo cargar')).toBeInTheDocument();
    expect(await screen.findByText('Emisión mensual', { selector: 'h3' })).toBeInTheDocument();

    const before = requests.filter((url) => url.pathname.endsWith('/discounts')).length;
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));
    await waitFor(() => expect(requests.filter((url) => url.pathname.endsWith('/discounts')).length).toBe(before + 1));
  });

  it('d2-03 reloads every panel with the other currency without leaving the page', async () => {
    const requests = [];
    install({ currencies: ['ARS', 'USD'], requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Pago a término', { selector: 'h3' });
    await waitFor(() => expect(requests.some((url) => url.searchParams.get('currency') === 'ARS')).toBe(true));
    expect(billingMetricRequests(requests).every((url) => url.searchParams.get('currency') === 'ARS')).toBe(true);

    requests.length = 0;
    await userEvent.click(screen.getByRole('combobox', { name: 'Moneda' }));
    await userEvent.click(await screen.findByRole('option', { name: 'USD' }));

    await waitFor(() => expect(billingMetricRequests(requests).length).toBeGreaterThanOrEqual(4));
    expect(billingMetricRequests(requests).every((url) => url.searchParams.get('currency') === 'USD')).toBe(true);
    expect(new Set(requests.map((url) => url.pathname.split('/').pop()))).toContain('on-time-payment');
  });

  async function pickOffer(name) {
    await userEvent.click(await screen.findByRole('combobox', { name: /Oferta/ }));
    await userEvent.click(await screen.findByRole('option', { name }));
  }

  function installOffers() {
    server.use(
      http.get(`${API}/programs`, () => HttpResponse.json([{ id: 5, name: 'Tecnicatura en Diseño' }])),
      http.get(`${API}/courses`, () => HttpResponse.json([{ id: 9, name: 'Curso de Fotografía' }])),
    );
  }

  it('d2-03 reloads every panel with the chosen program and replaces it when a course is chosen', async () => {
    const requests = [];
    install({ requests });
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    await waitFor(() => expect(requests.length).toBeGreaterThan(0));
    expect(requests.every((url) => !url.searchParams.has('programId') && !url.searchParams.has('courseId'))).toBe(true);
    expect(screen.getByText('Cobranza y emisión del instituto.', { selector: 'p' })).toBeInTheDocument();

    requests.length = 0;
    await pickOffer('Tecnicatura en Diseño');

    await waitFor(() => expect(requests.length).toBeGreaterThanOrEqual(4));
    expect(requests.every((url) => url.searchParams.get('programId') === '5' && !url.searchParams.has('courseId'))).toBe(true);
    expect(new Set(requests.map((url) => url.pathname.split('/').pop()))).toContain('on-time-payment');

    requests.length = 0;
    await pickOffer('Curso de Fotografía');

    await waitFor(() => expect(requests.length).toBeGreaterThanOrEqual(4));
    expect(requests.every((url) => url.searchParams.get('courseId') === '9' && !url.searchParams.has('programId'))).toBe(true);
    expect(screen.getByRole('combobox', { name: /Oferta/ })).toHaveTextContent('Curso de Fotografía');
    expect(screen.getByText('Curso: Curso de Fotografía')).toBeInTheDocument();
  }, 20000);

  it('replaces the course with the program when the program is chosen after it', async () => {
    const requests = [];
    install({ requests });
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });

    await pickOffer('Curso de Fotografía');
    await waitFor(() => expect(requests.some((url) => url.searchParams.get('courseId') === '9')).toBe(true));
    requests.length = 0;
    await pickOffer('Tecnicatura en Diseño');

    await waitFor(() => expect(requests.length).toBeGreaterThanOrEqual(4));
    expect(requests.every((url) => url.searchParams.get('programId') === '5' && !url.searchParams.has('courseId'))).toBe(true);
  }, 20000);

  it('shows the active offer on a chip that removes the scope and shows it in the subtitle', async () => {
    const requests = [];
    install({ requests });
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });

    await pickOffer('Tecnicatura en Diseño');
    expect(await screen.findByText('Carrera: Tecnicatura en Diseño')).toBeInTheDocument();
    expect(screen.getByText('Cobranza y emisión del instituto.', { selector: 'p' })).toBeInTheDocument();

    requests.length = 0;
    await userEvent.click(screen.getByRole('button', { name: 'Quitar filtro de oferta' }));

    await waitFor(() => expect(requests.length).toBeGreaterThanOrEqual(4));
    expect(requests.every((url) => !url.searchParams.has('programId'))).toBe(true);
    expect(screen.queryByText('Carrera: Tecnicatura en Diseño')).not.toBeInTheDocument();
    expect(screen.getByText('Cobranza y emisión del instituto.', { selector: 'p' })).toBeInTheDocument();
  });

  it('removes the offer with "Quitar filtros"', async () => {
    const requests = [];
    install({ requests });
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });

    await pickOffer('Tecnicatura en Diseño');
    await waitFor(() => expect(requests.some((url) => url.searchParams.get('programId') === '5')).toBe(true));

    requests.length = 0;
    await userEvent.click(screen.getByRole('button', { name: 'Quitar filtros' }));

    await waitFor(() => expect(requests.length).toBeGreaterThanOrEqual(4));
    expect(requests.every((url) => !url.searchParams.has('programId'))).toBe(true);
  });

  it('tells there are no offers loaded when both lists are empty', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });

    await userEvent.click(await screen.findByRole('combobox', { name: /Oferta/ }));

    expect(await screen.findByText('No hay carreras ni cursos cargados')).toBeInTheDocument();
  });

  it('searches the offers by name ignoring case and accents, keeping the fixed option and the groups', async () => {
    install();
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    await userEvent.click(await screen.findByRole('combobox', { name: /Oferta/ }));
    const search = await screen.findByPlaceholderText('Buscar carrera o curso…');

    await userEvent.type(search, 'FOTOGRAFIA');

    expect(screen.getByRole('option', { name: /Curso de Fotografía/ })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /Tecnicatura en Diseño/ })).not.toBeInTheDocument();
    expect(screen.getByRole('option', { name: /Todas las ofertas/ })).toBeInTheDocument();
    expect(screen.getByText('Cursos')).toBeVisible();
    expect(screen.getByText('Carreras')).not.toBeVisible();

    await userEvent.clear(search);
    await userEvent.type(search, 'diseno');

    expect(screen.getByRole('option', { name: /Tecnicatura en Diseño/ })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /Curso de Fotografía/ })).not.toBeInTheDocument();
  }, 20000);

  it('tells there are no results when the search matches no offer', async () => {
    install();
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    await userEvent.click(await screen.findByRole('combobox', { name: /Oferta/ }));

    await userEvent.type(await screen.findByPlaceholderText('Buscar carrera o curso…'), 'zzz');

    expect(screen.getByText('Sin resultados')).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /Curso de Fotografía/ })).not.toBeInTheDocument();
  });

  it('picks the searched offer with the keyboard and keeps the scope state', async () => {
    const requests = [];
    install({ requests });
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    await userEvent.click(await screen.findByRole('combobox', { name: /Oferta/ }));
    await userEvent.type(await screen.findByPlaceholderText('Buscar carrera o curso…'), 'tecni');
    requests.length = 0;

    await userEvent.keyboard('{Enter}');

    await waitFor(() => expect(requests.length).toBeGreaterThanOrEqual(4));
    expect(requests.every((url) => url.searchParams.get('programId') === '5' && !url.searchParams.has('courseId'))).toBe(true);
    expect(screen.getByRole('combobox', { name: /Oferta/ })).toHaveTextContent('Tecnicatura en Diseño');
    expect(screen.getByText('Carrera: Tecnicatura en Diseño')).toBeInTheDocument();
  });

  it('closes the offer search with Escape without changing the offer', async () => {
    install();
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    await userEvent.click(await screen.findByRole('combobox', { name: /Oferta/ }));
    await screen.findByPlaceholderText('Buscar carrera o curso…');

    await userEvent.keyboard('{Escape}');

    await waitFor(() => expect(screen.queryByPlaceholderText('Buscar carrera o curso…')).not.toBeInTheDocument());
    expect(screen.getByRole('combobox', { name: /Oferta/ })).toHaveTextContent('Todas las ofertas');
  });

  it('extends the chart range to include a month picked before it and does not extend it for a month inside', async () => {
    const requests = [];
    install({ requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    const today = currentMonth();
    const year = Number(today.slice(0, 4));
    const picked = `${year - 2}-01`;
    await waitFor(() => expect(requests.length).toBeGreaterThan(0));
    expect(screen.queryByText(/Rango ampliado/)).not.toBeInTheDocument();

    requests.length = 0;
    await userEvent.click(screen.getByRole('button', { name: /^Mes, / }));
    await userEvent.click(screen.getByRole('button', { name: `Elegir año, ${year}` }));
    await userEvent.click(screen.getByRole('button', { name: String(year - 2) }));
    await userEvent.click(screen.getByRole('button', { name: new RegExp(`^enero ${year - 2}$`) }));

    await waitFor(() => expect(requests.some((url) => url.searchParams.get('from') === shiftMonth(picked, -1))).toBe(true));
    expect(requests.filter((url) => !BAR_PANELS.some((panel) => url.pathname.endsWith(`/${panel}`))).every((url) => url.searchParams.get('to') === today)).toBe(true);
    expect(screen.getByText(`Rango ampliado para incluir enero de ${year - 2}`)).toBeInTheDocument();
  });

  it('asks one month earlier, without the notice, when the picked month is exactly the start of the range', async () => {
    const requests = [];
    install({ requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    const { from } = rangeFor('LAST_12');
    const [fromYear, fromMonth] = from.split('-').map(Number);
    const monthName = new Intl.DateTimeFormat('es-AR', { month: 'long', timeZone: 'UTC' }).format(new Date(Date.UTC(2000, fromMonth - 1, 1)));
    await waitFor(() => expect(requests.length).toBeGreaterThan(0));

    requests.length = 0;
    await userEvent.click(screen.getByRole('button', { name: /^Mes, / }));
    if (fromYear !== Number(currentMonth().slice(0, 4))) await userEvent.click(screen.getByRole('button', { name: 'Año anterior' }));
    await userEvent.click(screen.getByRole('button', { name: `${monthName} ${fromYear}` }));

    await waitFor(() => expect(requests.some((url) => url.searchParams.get('from') === shiftMonth(from, -1))).toBe(true));
    expect(screen.queryByText(/Rango ampliado/)).not.toBeInTheDocument();
  });

  it('does not offer months before the first billed month', async () => {
    install({ firstMonth: '2025-06' });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    await waitFor(() => expect(screen.getByRole('button', { name: /^Mes, / })).toBeEnabled());
    await userEvent.click(screen.getByRole('button', { name: /^Mes, / }));
    const year = Number(currentMonth().slice(0, 4));
    await userEvent.click(screen.getByRole('button', { name: `Elegir año, ${year}` }));

    expect(await screen.findByRole('button', { name: '2024, sin datos de este año' })).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByRole('button', { name: '2025' })).not.toHaveAttribute('aria-disabled');
  });

  it('disables the month picker with a reason when nothing was ever billed', async () => {
    install({ firstMonth: null });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });

    await waitFor(() => expect(screen.getByRole('button', { name: /^Mes, / })).toHaveAttribute('aria-disabled', 'true'));
    await userEvent.hover(screen.getByRole('button', { name: /^Mes, / }));
    expect(await screen.findByRole('tooltip')).toHaveTextContent('Todavía no hay facturación emitida');
  });

  it('labels the cards of today as independent from the offer filter', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    expect(await screen.findByRole('heading', { name: 'Hoy · todas las ofertas' })).toBeInTheDocument();
  });

  it('shows no currency toggle when only one currency is in use', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Pago a término', { selector: 'h3' });
    expect(screen.queryByRole('radio', { name: 'USD' })).not.toBeInTheDocument();
  });

  it('asks for the selected range and filters the invoice type', async () => {
    const requests = [];
    install({ requests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Pago a término', { selector: 'h3' });
    const expected = rangeFor('LAST_12');
    await waitFor(() => expect(requests.length).toBeGreaterThan(0));
    expect(requests[0].searchParams.get('from')).toBe(expected.from);
    expect(requests[0].searchParams.get('to')).toBe(expected.to);
    expect(requests[0].searchParams.get('invoiceType')).toBeNull();
  });

  it('shows the amounts of the day for the chosen currency and the director link only for the director', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    const { unmount } = renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    expect(await screen.findByText(/1\.743\.500/)).toBeInTheDocument();
    expect(screen.getByText(/de 152/)).toBeInTheDocument();
    expect(screen.getByText('Alumnos al día')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Configurar el cobro/ })).toBeInTheDocument();
    unmount();

    server.use(permissionsOf(() => ['administrativo']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/administrativo/financiero' });
    await screen.findByText('Pago a término', { selector: 'h3' });
    expect(screen.queryByRole('link', { name: /Configurar el cobro/ })).not.toBeInTheDocument();
  });

  it('does not ask the administrative role for the debtors list (director only) nor draw the section', async () => {
    const debtorRequests = [];
    install({ debtorRequests });
    server.use(permissionsOf(() => ['administrativo']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/administrativo/financiero' });

    await screen.findByText('Pago a término', { selector: 'h3' });
    expect(await screen.findByText('Alumnos al día')).toBeInTheDocument();
    expect(debtorRequests).toHaveLength(0);
    expect(screen.queryByLabelText('Ordenar por')).not.toBeInTheDocument();
    expect(screen.queryByText('Sin alumnos con deuda vencida')).not.toBeInTheDocument();
  });

  it('asks the director for the debtors list and offers each student as a focusable button', async () => {
    const debtorRequests = [];
    install({ debtorRequests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const row = (await screen.findByText('Ana Pérez')).closest('tr');
    expect(debtorRequests.length).toBeGreaterThan(0);
    expect(row).toHaveClass('cursor-pointer');
  });

  it('asks for the next page of debtors when the director clicks "Siguiente"', async () => {
    const debtorRequests = [];
    install({ debtorRequests, debtorPages: 2 });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Ana Pérez');
    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(await screen.findByText('Beto Gómez')).toBeInTheDocument();
    expect(debtorRequests.at(-1).searchParams.get('page')).toBe('1');
  });

  it('asks the debtors list with the typed search and goes back to the first page', async () => {
    const debtorRequests = [];
    install({ debtorRequests, debtorPages: 2 });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Ana Pérez');
    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));
    await screen.findByText('Beto Gómez');
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar alumno con deuda' }), '30111222');

    await waitFor(() => expect(debtorRequests.at(-1).searchParams.get('q')).toBe('30111222'));
    expect(debtorRequests.at(-1).searchParams.get('page')).toBe('0');
  });

  it('says that no student matches the search instead of claiming there are no debtors', async () => {
    install();
    server.use(http.get(`${API}/financial-dashboard/debtors/page`, ({ request }) => {
      const hasSearch = new URL(request.url).searchParams.has('q');
      const items = hasSearch ? [] : [{ studentId: 7, fullName: 'Ana Pérez', dni: '30111222', enrollmentName: 'Tecnicatura', totalDebt: money('150000.00'), debtAgeDays: 20 }];
      return HttpResponse.json({ items, page: 0, size: 10, totalElements: items.length });
    }));
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Ana Pérez');
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar alumno con deuda' }), 'zzz');

    expect(await screen.findByText('Ningún alumno coincide con la búsqueda')).toBeInTheDocument();
    expect(screen.queryByText('Sin alumnos con deuda vencida')).not.toBeInTheDocument();
  });

  it('does not send the search parameter while the box is empty', async () => {
    const debtorRequests = [];
    install({ debtorRequests });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await screen.findByText('Ana Pérez');

    expect(debtorRequests.at(-1).searchParams.has('q')).toBe(false);
  });

  it.each([403, 500])('shows an error with retry, never "no data", when the debtors list answers %i', async (status) => {
    install({ debtorsStatus: status });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const section = await screen.findByRole('region', { name: 'Alumnos con deuda vencida' });
    expect(await within(section).findByText('No se pudo cargar')).toBeInTheDocument();
    expect(within(section).getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
    expect(screen.queryByText('Sin alumnos con deuda vencida')).not.toBeInTheDocument();
  });

  it('shows an error with retry instead of zeros when the dashboard of the day fails', async () => {
    install({ dashboardStatus: 500 });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const card = (await screen.findByText('Alumnos con deuda vencida', { selector: 'div' })).closest('[class*="p-5"]');
    expect(await within(card).findByText('No se pudo cargar')).toBeInTheDocument();
    expect(within(card).queryByText(/^de \d+/)).not.toBeInTheDocument();
    expect(within(card).queryByText('0')).not.toBeInTheDocument();
    expect(within(card).getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('shows an error with retry on the month card whose metric failed', async () => {
    install({ failing: ['on-time-payment'] });
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });
    const monthCard = () => screen.getByText('Pago a término', { selector: 'div' }).closest('[class*="p-5"]');

    await waitFor(
      () => {
        expect(within(monthCard()).getByText('No se pudo cargar')).toBeInTheDocument();
        expect(within(monthCard()).getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
      },
      { timeout: 4000 },
    );
  });

  it('shows the empty state, and no axes, when the range has no values', async () => {
    install();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await userEvent.click(await screen.findByRole('tab', { name: 'Emisión' }));
    const card = (await screen.findByText('Vencidas detectadas', { selector: 'h3' })).closest('[class*="p-5"]');
    expect(await within(card).findByText('Sin datos para mostrar')).toBeInTheDocument();
    expect(card.querySelector('.recharts-yAxis')).toBeNull();
  });

  it('shows the empty state when every value of the panel is null', async () => {
    install({
      discounts: (url) => {
        const months = monthsOf(url);
        return { panel: 'discounts', available: true, partial: false, months, series: [{ key: 'percentOfGross', unit: 'PERCENT', values: months.map(() => null) }] };
      },
    });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await userEvent.click(await screen.findByRole('tab', { name: 'Emisión' }));
    const card = (await screen.findByText('Becas y descuentos', { selector: 'h3' })).closest('[class*="p-5"]');
    expect(await within(card).findByText('Sin datos para mostrar')).toBeInTheDocument();
  });

  it('draws a discounts panel that only has the percentage series on a single axis', async () => {
    install({
      discounts: (url) => {
        const months = monthsOf(url);
        return { panel: 'discounts', available: true, partial: false, months, series: [{ key: 'percentOfGross', unit: 'PERCENT', values: months.map(() => 8) }] };
      },
    });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    await userEvent.click(await screen.findByRole('tab', { name: 'Emisión' }));
    const card = (await screen.findByText('Becas y descuentos', { selector: 'h3' })).closest('[class*="p-5"]');
    await waitFor(() => expect(card.querySelectorAll('.recharts-yAxis').length).toBe(1));
    expect(card.querySelector('.recharts-line')).not.toBeNull();
  });

  it('draws the two collection bars with the program names, the age buckets and the table view', async () => {
    install();
    installOffers();
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const programs = (await screen.findByText('Pago a término por carrera', { selector: 'h3' })).closest('[class*="p-5"]');
    await waitFor(() => expect(programs.querySelectorAll('.recharts-bar-rectangle').length).toBe(2));
    expect(programs.textContent).toContain('Tecnicatura en Diseño');
    expect(programs.textContent).toContain('Carrera 7');
    await waitFor(() => expect(programs.textContent).toContain('92 %'));
    const age = screen.getByText('Deuda por antigüedad en alumnos', { selector: 'h3' }).closest('[class*="p-5"]');
    await waitFor(() => expect(age.querySelectorAll('.recharts-bar-rectangle').length).toBe(4));
    await waitFor(() => expect(age.textContent).toContain('54 alumnos'));

    await userEvent.click(within(age).getByRole('button', { name: 'Ver como tabla' }));
    const table = within(age).getByRole('table');
    expect(within(table).getByText('31 a 60 días')).toBeInTheDocument();
    expect(within(table).getByText('27')).toBeInTheDocument();
  });

  it('asks the bars only for the picked month and shows their empty state without data', async () => {
    const requests = [];
    install({ requests, emptyBars: true });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const programs = (await screen.findByText('Pago a término por carrera', { selector: 'h3' })).closest('[class*="p-5"]');
    expect(await within(programs).findByText('Sin datos este mes')).toBeInTheDocument();
    const barRequests = requests.filter((url) => url.pathname.endsWith('/on-time-by-program'));
    expect(barRequests.length).toBeGreaterThan(0);
    expect(barRequests.every((url) => url.searchParams.get('from') === url.searchParams.get('to'))).toBe(true);
  });

  it('shows an error with retry on the bar whose metric failed', async () => {
    install({ failing: ['overdue-students-by-age'] });
    server.use(permissionsOf(() => ['director']));
    renderWithProviders(<FinancialDashboardPage />, { route: '/director/financiero' });

    const ageCard = () => screen.getByText('Deuda por antigüedad en alumnos', { selector: 'h3' }).closest('[class*="p-5"]');
    await screen.findByText('Deuda por antigüedad en alumnos', { selector: 'h3' });
    await waitFor(
      () => {
        expect(within(ageCard()).getByText('No se pudo cargar')).toBeInTheDocument();
        expect(within(ageCard()).getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
      },
      { timeout: 4000 },
    );
  });
});
