import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';
const CUTOFF = '2026-12-21';
const CUTOFF_MONTH = '2026-12';
const DEFAULT_MONTHS = 12;
const MAXIMUM_MONTHS = 24;

const OFFERS = [
  { offerType: 'PROGRAM', offerId: 12, name: 'Tecnicatura en Programación', monthlyFee: 3850000 },
  { offerType: 'PROGRAM', offerId: 14, name: 'Logística y Transporte', monthlyFee: 2900000 },
  { offerType: 'PROGRAM', offerId: 15, name: 'Seguridad e Higiene', monthlyFee: 2400000 },
  { offerType: 'COURSE', offerId: 7, name: 'Inglés', monthlyFee: 640000 },
  { offerType: 'COURSE', offerId: 9, name: 'Excel avanzado', monthlyFee: 310000 },
];

const PAID_BY_MONTH = { '2026-12': 18400000 };
const ISSUED_BY_MONTH = { '2026-12': 6200000, '2027-01': 2100000 };
const POSSIBLES = [
  { stage: 'UNPAID_REQUEST', people: 38, monthlyFee: 95000 },
  { stage: 'UNPAID_REQUEST', people: 4, monthlyFee: 64000 },
];

const ars = (amount) => ({ amount: amount.toFixed(2), currency: 'ARS' });

const DEFAULT_PAGE_SIZE = 20;
const SAVED_BY = 'Marcela Quiroga';

const seededSnapshots = () => [
  {
    id: 1,
    cutoffDate: '2026-09-04',
    savedAt: '2026-09-04T10:15:00',
    savedBy: SAVED_BY,
    programId: 12,
    courseId: null,
    assumptions: { moraPercent: 10, dropPercent: 5, scheduledIncreases: true },
    total: ars(41200000),
    deviation: { closedMonths: 3, expected: ars(11800000), collected: ars(12500000), difference: ars(700000) },
  },
  {
    id: 2,
    cutoffDate: '2026-10-06',
    savedAt: '2026-10-06T09:40:00',
    savedBy: SAVED_BY,
    programId: null,
    courseId: null,
    assumptions: { moraPercent: 10, dropPercent: 5, scheduledIncreases: true },
    total: ars(301400000),
    deviation: { closedMonths: 2, expected: ars(52300000), collected: ars(49800000), difference: ars(-2500000) },
  },
  {
    id: 3,
    cutoffDate: '2026-12-03',
    savedAt: '2026-12-03T16:05:00',
    savedBy: SAVED_BY,
    programId: 14,
    courseId: null,
    assumptions: { moraPercent: 0, dropPercent: 0, scheduledIncreases: true },
    total: ars(38900000),
    deviation: null,
  },
];

let savedSnapshots = seededSnapshots();

export function resetForecastSnapshots() {
  savedSnapshots = seededSnapshots();
}

const floorCents = (amount) => Math.floor(amount * 100 + 1e-6) / 100;

const addMonths = (yearMonth, count) => {
  const [year, month] = yearMonth.split('-').map(Number);
  const date = new Date(Date.UTC(year, month - 1 + count, 1));
  return `${date.getUTCFullYear()}-${String(date.getUTCMonth() + 1).padStart(2, '0')}`;
};

const numberParam = (params, name, fallback) => (params.has(name) ? Number(params.get(name)) : fallback);

function invalidForecast(message) {
  return HttpResponse.json({ code: 'INVALID_FORECAST_REQUEST', message }, { status: 400 });
}

function offersInScope(params) {
  const programId = params.get('programId');
  const courseId = params.get('courseId');
  if (programId) return OFFERS.filter((offer) => offer.offerType === 'PROGRAM' && String(offer.offerId) === programId);
  if (courseId) return OFFERS.filter((offer) => offer.offerType === 'COURSE' && String(offer.offerId) === courseId);
  return OFFERS;
}

function projectedAmount(offer, monthIndex, month, assumptions) {
  if (month === CUTOFF_MONTH) return 0;
  const retention = (1 - assumptions.moraPercent / 100) * (1 - assumptions.dropPercent / 100) ** monthIndex;
  return floorCents(offer.monthlyFee * retention);
}

export function buildForecast(params = new URLSearchParams()) {
  const from = params.get('from') ?? CUTOFF_MONTH;
  const months = Array.from({ length: numberParam(params, 'months', DEFAULT_MONTHS) }, (_, index) => addMonths(from, index));
  const assumptions = {
    moraPercent: numberParam(params, 'moraPercent', 0),
    dropPercent: numberParam(params, 'dropPercent', 0),
    scheduledIncreases: params.get('scheduledIncreases') !== 'false',
  };
  const scopedOffers = offersInScope(params);
  const offerSeries = scopedOffers.map((offer) => ({
    offer,
    monthly: months.map((month, index) => ({ month, amount: projectedAmount(offer, index, month, assumptions) })),
  }));
  const projectedByMonth = months.map((month, index) => offerSeries.reduce((sum, series) => sum + series.monthly[index].amount, 0));
  const totalProjected = projectedByMonth.reduce((sum, amount) => sum + amount, 0);
  const paid = months.map((month) => PAID_BY_MONTH[month] ?? 0);
  const issued = months.map((month) => ISSUED_BY_MONTH[month] ?? 0);
  const total = [...paid, ...issued].reduce((sum, amount) => sum + amount, 0) + totalProjected;
  const byOffer = offerSeries
    .map(({ offer, monthly }) => {
      const projected = monthly.reduce((sum, item) => sum + item.amount, 0);
      return {
        offerType: offer.offerType,
        offerId: offer.offerId,
        name: offer.name,
        projected: ars(projected),
        sharePercent: totalProjected === 0 ? 0 : Math.round((projected / totalProjected) * 10000) / 100,
        monthly: monthly.map((item) => ({ month: item.month, amount: ars(item.amount) })),
      };
    })
    .filter((offer) => Number(offer.projected.amount) > 0)
    .sort((left, right) => Number(right.projected.amount) - Number(left.projected.amount));
  return {
    currency: 'ARS',
    cutoffDate: CUTOFF,
    months,
    partialMonth: months.includes(CUTOFF_MONTH) ? CUTOFF_MONTH : null,
    assumptions,
    ceiling: assumptions.moraPercent === 0 && assumptions.dropPercent === 0,
    layers: {
      paid: months.map((month, index) => ({ month, amount: ars(paid[index]) })),
      issued: months.map((month, index) => ({ month, amount: ars(issued[index]) })),
      projected: months.map((month, index) => ({ month, amount: ars(projectedByMonth[index]) })),
    },
    byOffer,
    possibles: POSSIBLES.map((possible) => ({
      stage: possible.stage,
      people: possible.people,
      monthlyFee: ars(possible.monthlyFee),
      total: ars(possible.people * possible.monthlyFee),
    })),
    total: ars(total),
  };
}

function snapshotParamsOf(body) {
  const params = new URLSearchParams();
  Object.entries(body).forEach(([key, value]) => {
    if (value !== null && value !== undefined) params.set(key, String(value));
  });
  return params;
}

export function buildForecastSnapshot(body, id) {
  const forecast = buildForecast(snapshotParamsOf({ ...body, months: DEFAULT_MONTHS }));
  return {
    id,
    cutoffDate: CUTOFF,
    savedAt: `${CUTOFF}T10:00:00`,
    savedBy: SAVED_BY,
    programId: body.programId ?? null,
    courseId: body.courseId ?? null,
    assumptions: forecast.assumptions,
    total: forecast.total,
    deviation: null,
  };
}

const sameScope = (snapshot, body) => (snapshot.programId ?? null) === (body.programId ?? null) && (snapshot.courseId ?? null) === (body.courseId ?? null);

const savedInCutoffMonth = (snapshot) => snapshot.cutoffDate.startsWith(CUTOFF_MONTH);

export const forecastHandlers = [
  http.get(`${API}/billing/forecast/snapshots`, ({ request }) => {
    const params = new URL(request.url).searchParams;
    const page = numberParam(params, 'page', 0);
    const size = numberParam(params, 'size', DEFAULT_PAGE_SIZE);
    const currency = params.get('currency') ?? 'ARS';
    const sorted = savedSnapshots
      .filter((snapshot) => snapshot.total.currency === currency)
      .sort((left, right) => right.savedAt.localeCompare(left.savedAt) || right.id - left.id);
    return HttpResponse.json({ items: sorted.slice(page * size, (page + 1) * size), page, size, totalElements: sorted.length });
  }),
  http.post(`${API}/billing/forecast/snapshots`, async ({ request }) => {
    const body = await request.json().catch(() => ({}));
    if (body.programId && body.courseId) {
      return invalidForecast('La proyección se filtra por una carrera o por un curso, no por los dos a la vez');
    }
    if (savedSnapshots.some((snapshot) => sameScope(snapshot, body) && savedInCutoffMonth(snapshot))) {
      return HttpResponse.json({ code: 'FORECAST_SNAPSHOT_ALREADY_SAVED', requestId: 'req-test-0001', retryable: false, violations: [] }, { status: 409 });
    }
    const snapshot = buildForecastSnapshot(body, Math.max(...savedSnapshots.map((saved) => saved.id)) + 1);
    savedSnapshots = [...savedSnapshots, snapshot];
    return HttpResponse.json(snapshot, { status: 201 });
  }),
  http.get(`${API}/billing/forecast`, ({ request }) => {
    const params = new URL(request.url).searchParams;
    const months = numberParam(params, 'months', DEFAULT_MONTHS);
    if (!Number.isInteger(months) || months < 1 || months > MAXIMUM_MONTHS) {
      return invalidForecast(`La proyección debe abarcar entre 1 y ${MAXIMUM_MONTHS} meses`);
    }
    if (params.get('programId') && params.get('courseId')) {
      return invalidForecast('La proyección se filtra por una carrera o por un curso, no por los dos a la vez');
    }
    return HttpResponse.json(buildForecast(params));
  }),
];
