import { describe, expect, it, vi } from 'vitest';
import { cleanup, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithAppCache } from '@/test/renderWithAppCache';
import { recordApiRequests } from '@/test/recordApiRequests';
import { settledRequests } from '@/test/apiRequestCount';
import { errorBody } from '@/test/fixtures/errors';
import { contractList, contractObject } from '@/test/fixtures/fromContract';
import { AdministrativoInicio, SubdirectorInicio } from '@/features/workspace/pages/StaffHome';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: ['DIRECTOR'] } }),
}));

const API = 'http://localhost:8080';
const daysAgo = (days) => new Date(Date.now() - days * 86400000).toISOString();
const tomorrow = () => new Date(Date.now() + 86400000).toISOString();

const inDays = (days) => {
  const date = new Date(Date.now());
  date.setDate(date.getDate() + days);
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
};
const at = (date) => `${date}T12:00:00.000Z`;
const holiday = (id, date, name) => ({ id, date, name, type: 'NATIONAL', description: name });
const term = (id, overrides = {}) => ({
  id,
  type: 'FIRST_SEMESTER',
  status: 'ACTIVE',
  year: 2026,
  description: null,
  enrollmentOpen: false,
  enrollmentOverride: null,
  startDate: at(inDays(200)),
  endDate: at(inDays(260)),
  enrollmentStart: at(inDays(200)),
  enrollmentEnd: at(inDays(201)),
  ...overrides,
});

const SOURCES = {
  '/holidays': () => contractList('/holidays', []),
  '/terms': () => contractList('/terms', []),
  '/graduation-requests': () => contractList('/graduation-requests', [{ requestedAt: daysAgo(9) }, { requestedAt: daysAgo(2) }]),
  '/academic-offering-cycles': () => contractList('/academic-offering-cycles', [{ submittedAt: daysAgo(7) }]),
  '/section-evaluation-configs': () => contractList('/section-evaluation-configs', [{ submittedAt: daysAgo(3) }]),
  '/director-approval-requests': () => contractList('/director-approval-requests', [{ requestedAt: daysAgo(4) }]),
  '/commission-closures': () => contractList('/commission-closures', [{ statusDate: daysAgo(6) }]),
  '/exam-boards': () => contractList('/exam-boards', [{ id: 1, examDate: tomorrow(), status: 'SCHEDULED', subjectName: 'Didáctica' }]),
  '/authorization-requests': () => contractList('/authorization-requests', [{ requestedAt: daysAgo(5), amount: null }]),
  '/regular-certificate-requests': () => contractList('/regular-certificate-requests', [{ requestedAt: daysAgo(3) }]),
  '/program-enrollment-applications/pending': () => contractList('/program-enrollment-applications/pending', [{ requestedAt: daysAgo(5), admissionInvoice: null }]),
  '/attendance/justifications': () => contractList('/attendance/justifications', [{ classDate: daysAgo(4).slice(0, 10) }]),
  '/attendance/change-requests': () => contractList('/attendance/change-requests', [{ createdAt: daysAgo(1) }]),
  '/monthly-invoice-runs': () => contractList('/monthly-invoice-runs', []),
  '/financial-dashboard': () => contractObject('/financial-dashboard', { studentsInDebt: 7 }),
  '/billing/account-statements/summary': () => contractObject('/billing/account-statements/summary', { month: '2026-12', blockedStudents: 3 }),
};

function serve({ billing = 'FULL', empty = false, failing = [], boards, holidays = [], terms = [] } = {}) {
  const handlers = Object.entries(SOURCES).map(([path, build]) =>
    http.get(`${API}${path}`, () => {
      if (failing.includes(path)) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
      if (path === '/holidays' && !empty) return HttpResponse.json(contractList(path, holidays));
      if (path === '/terms' && !empty) return HttpResponse.json(contractList(path, terms));
      if (path === '/exam-boards' && boards) return HttpResponse.json(contractList(path, boards));
      if (path === '/billing/account-statements/summary') return HttpResponse.json(contractObject(path, { month: '2026-12', blockedStudents: empty ? 0 : 3 }));
      if (path === '/financial-dashboard') return HttpResponse.json(contractObject(path, { studentsInDebt: empty ? 0 : 7 }));
      return HttpResponse.json(empty ? contractList(path, []) : build());
    }),
  );
  server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(contractObject('/me/modules', { billing: { mode: billing } }))), ...handlers);
}

async function readyCard(title) {
  return waitFor(() => {
    const element = screen.getByRole('article', { name: title });
    if (element.querySelector('[aria-busy]')) throw new Error('card still loading');
    return element;
  });
}

async function summaryLink(title) {
  return screen.findByRole('link', { name: new RegExp(`^${title}`) });
}

describe('StaffHome', () => {
  it('forbidden upcoming events keeps the page', async () => {
    serve();
    server.use(http.get(`${API}/holidays`, () => HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 })));
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    await screen.findByRole('article', { name: 'Próximos eventos' });
    await waitFor(() => expect(within(screen.getByRole('article', { name: 'Próximos eventos' })).getByText('No tenés acceso a esto')).toBeInTheDocument());
    expect(screen.queryByText('No tenés acceso a esta pantalla')).not.toBeInTheDocument();
  });

  it('upcoming card lists at most five events of the next 30 days in date order', async () => {
    serve({
      boards: [],
      holidays: [
        ...[1, 2, 3, 4, 5, 6].map((days) => holiday(days, inDays(days), `Feriado ${days}`)),
        holiday(7, inDays(45), 'Feriado lejano'),
      ],
      terms: [term(8, { startDate: at(inDays(90)), endDate: at(inDays(120)), enrollmentStart: at(inDays(91)), enrollmentEnd: at(inDays(92)) })],
    });
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const upcoming = await readyCard('Próximos eventos');
    expect(within(upcoming).getAllByRole('listitem')).toHaveLength(5);
    expect(within(upcoming).getByText('Feriado 1')).toBeInTheDocument();
    expect(within(upcoming).getByText('Feriado 5')).toBeInTheDocument();
    expect(within(upcoming).queryByText('Feriado 6')).not.toBeInTheDocument();
    expect(within(upcoming).queryByText('Feriado lejano')).not.toBeInTheDocument();
    expect(within(upcoming).queryByText('Primer cuatrimestre')).not.toBeInTheDocument();
  });

  it('upcoming card shows a specific empty text when nothing falls in the window', async () => {
    serve({ boards: [], holidays: [holiday(1, inDays(45), 'Feriado lejano')] });
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const upcoming = await readyCard('Próximos eventos');
    expect(within(upcoming).getByText('No hay eventos próximos')).toBeInTheDocument();
    expect(within(upcoming).queryByRole('alert')).not.toBeInTheDocument();
  });

  it('upcoming card reports a failed source instead of an empty calendar', async () => {
    serve({ failing: ['/holidays'] });
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('No pudimos cargar los próximos eventos');
    expect(alert.closest('article')).toHaveAccessibleName('Próximos eventos');
    expect(screen.queryByText('No hay eventos próximos')).not.toBeInTheDocument();
    expect(screen.queryByText('Todo al día')).not.toBeInTheDocument();
  });

  it('administrativo sees the upcoming events card', async () => {
    serve({ holidays: [holiday(1, inDays(2), 'Feriado de prueba')] });
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    expect(await readyCard('Próximos eventos')).toHaveTextContent('Feriado de prueba');
  });

  it('administrativo does not see director cards', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    expect(await summaryLink('Egresos por verificar')).toHaveAttribute('href', '/administrativo/egresos-por-verificar');
    expect(screen.queryByRole('article', { name: 'Otras aprobaciones' })).not.toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Excepciones elevadas' })).not.toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Mesas de examen' })).not.toBeInTheDocument();
  });

  it.each(['FULL', 'OFF'])('administrativo does not request director-only endpoints with billing %s', async (billing) => {
    serve({ billing });
    const forbidden = [];
    ['/financial-dashboard/debtors/page', '/director-approval-requests', '/authorization-requests'].forEach((path) =>
      server.use(
        http.get(`${API}${path}`, () => {
          forbidden.push(path);
          return HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 });
        }),
      ),
    );
    const recorder = recordApiRequests();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    await summaryLink('Egresos por verificar');
    await screen.findByRole('link', { name: /Cierres a aprobar/ });
    await settledRequests(recorder);
    recorder.stop();
    expect(forbidden).toEqual([]);
    expect(screen.queryByText(/Morosos/)).not.toBeInTheDocument();
    expect(screen.queryByText(/Facturación por autorizar/)).not.toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('administrativo requests each source once', async () => {
    serve();
    const recorder = recordApiRequests();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    await summaryLink('Egresos por verificar');
    const requests = await settledRequests(recorder);
    recorder.stop();
    expect(recorder.duplicates()).toEqual([]);
    expect(requests.filter((request) => request.startsWith('GET /commission-closures'))).toHaveLength(1);
  });

  it('administrativo cards link to their pending destinations', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const summaryDestinations = {
      'Solicitudes de asistencia': '/administrativo/solicitudes-de-asistencia',
      'Egresos por verificar': '/administrativo/egresos-por-verificar',
      'Alumnos con cuota vencida': '/administrativo/financiero',
      'Alumnos en riesgo': '/administrativo/asistencia/en-riesgo',
    };
    for (const [title, href] of Object.entries(summaryDestinations)) {
      expect(await summaryLink(title)).toHaveAttribute('href', href);
    }
    const pendingDestinations = {
      'Solicitudes de ingreso': '/administrativo/solicitudes-de-ingreso',
      'Constancias pedidas': '/administrativo/constancias',
      'Cierres a aprobar': '/administrativo/cierres-de-comision?status=TEACHER_CONFIRMED',
    };
    for (const [title, href] of Object.entries(pendingDestinations)) {
      expect(await screen.findByRole('link', { name: new RegExp(title) })).toHaveAttribute('href', href);
    }
  });

  it('administrativo failing card shows retry and recovers on retry', async () => {
    serve({ failing: ['/attendance/justifications'] });
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const alert = await screen.findByRole('alert');
    const failed = alert.closest('article');
    expect(failed).toHaveAccessibleName('Solicitudes de asistencia');
    expect(alert).toHaveTextContent('No pudimos cargar esta tarjeta');
    serve();
    await userEvent.click(within(failed).getByRole('button', { name: 'Reintentar' }));
    expect(await summaryLink('Solicitudes de asistencia')).toHaveTextContent('1 justificación y 1 corrección');
  });

  it('subdirector home shows its role and the administrative cards', async () => {
    serve({ empty: true });
    renderWithAppCache(<SubdirectorInicio />, { route: '/subdirector/inicio' });
    expect(await screen.findByText('Todo al día')).toBeInTheDocument();
    expect(screen.getByText('Subdirector')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Hola, Ana');
  });

  it('subdirector cards link inside the subdirector area', async () => {
    serve();
    renderWithAppCache(<SubdirectorInicio />, { route: '/subdirector/inicio' });
    const destinations = {
      'Egresos por verificar': '/subdirector/egresos-por-verificar',
      'Constancias solicitadas': '/subdirector/constancias',
      'Solicitudes de ingreso': '/subdirector/solicitudes-de-ingreso',
      Justificaciones: '/subdirector/solicitudes-de-asistencia?tab=justificaciones',
      'Cambios de asistencia': '/subdirector/solicitudes-de-asistencia?tab=correcciones',
      'Cierres a aprobar': '/subdirector/cierres-de-comision?status=TEACHER_CONFIRMED',
    };
    for (const [title, href] of Object.entries(destinations)) {
      expect(within(await readyCard(title)).getByRole('link', { name: title })).toHaveAttribute('href', href);
    }
    expect(screen.queryByRole('article', { name: 'Otras aprobaciones' })).not.toBeInTheDocument();
  });

  it('subdirector upcoming events link inside the subdirector area', async () => {
    serve({ holidays: [holiday(1, inDays(2), 'Feriado de prueba')] });
    renderWithAppCache(<SubdirectorInicio />, { route: '/subdirector/inicio' });
    const upcoming = await readyCard('Próximos eventos');
    expect(within(upcoming).getByRole('link', { name: /Feriado de prueba/ })).toHaveAttribute('href', '/subdirector/feriados');
  });
});

describe('AdministrativoHome', () => {
  it('shows the role label above the greeting', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    expect(await screen.findByText('Administrativo')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Hola');
  });

  it('shows the four summary cards with billing on, leaving out the debt card when billing is off', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    for (const title of ['Solicitudes de asistencia', 'Egresos por verificar', 'Alumnos con cuota vencida', 'Alumnos en riesgo']) {
      expect(await summaryLink(title)).toBeInTheDocument();
    }
    cleanup();
    serve({ billing: 'OFF' });
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    await summaryLink('Alumnos en riesgo');
    expect(screen.queryByRole('link', { name: /^Alumnos con cuota vencida/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Facturación del mes' })).not.toBeInTheDocument();
  });

it('the debt card says how many of those students are blocked by debt', async () => {
  serve();
  renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
  const debtCard = await summaryLink('Alumnos con cuota vencida');
  expect(debtCard).toHaveTextContent('3 bloqueados por deuda');
});

it('the debt card leaves out the blocked line when nobody is blocked', async () => {
  serve({ empty: true });
  renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
  const debtCard = await summaryLink('Alumnos con cuota vencida');
  expect(debtCard).not.toHaveTextContent(/bloqueado/);
});

  it('every summary card is clickable and shows a chevron', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    for (const title of ['Solicitudes de asistencia', 'Egresos por verificar', 'Alumnos con cuota vencida', 'Alumnos en riesgo']) {
      const card = await summaryLink(title);
      expect(card.querySelector('svg.lucide-chevron-right')).not.toBeNull();
    }
  });

  it('counts students in debt and links the card to Financiero', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const debt = await summaryLink('Alumnos con cuota vencida');
    expect(debt).toHaveTextContent('7');
    expect(debt).toHaveAttribute('href', '/administrativo/financiero');
  });

  it('pending strip shows each pending source as a button with its count', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const strip = await screen.findByRole('region', { name: 'Con pendientes' });
    const applications = await within(strip).findByRole('link', { name: /Solicitudes de ingreso/ });
    expect(applications).toHaveAttribute('href', '/administrativo/solicitudes-de-ingreso');
    expect(within(applications).getByText('1')).toBeInTheDocument();
    expect(within(strip).getByRole('link', { name: /Constancias pedidas/ })).toHaveAttribute('href', '/administrativo/constancias');
    expect(within(strip).getByRole('link', { name: /Cierres a aprobar/ })).toHaveAttribute('href', '/administrativo/cierres-de-comision?status=TEACHER_CONFIRMED');
  });

  it('billing card shows the state of the real run of the month', async () => {
    serve();
    server.use(
      http.get(`${API}/monthly-invoice-runs`, () =>
        HttpResponse.json(
          [{ ...contractList('/monthly-invoice-runs', [{ mode: 'REAL', status: 'COMPLETED', counters: { issued: 414, failed: 0, retriesExhausted: 0, alreadyIssued: 0, notApplicable: 0 } }])[0] }],
          { headers: { 'X-Total-Count': '1' } },
        ),
      ),
    );
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const billing = await readyCard('Facturación del mes');
    expect(await within(billing).findByText('Completada')).toBeInTheDocument();
    expect(within(billing).getByText('414 emitidas')).toBeInTheDocument();
    expect(within(billing).getByRole('link', { name: /Ver corridas/ })).toHaveAttribute('href', '/administrativo/corridas-de-facturacion');
  });

  it('billing card says there is no run when the month has none', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const billing = await readyCard('Facturación del mes');
    expect(await within(billing).findByText('Sin corrida')).toBeInTheDocument();
    expect(within(billing).getByText('Todavía no corrió.')).toBeInTheDocument();
  });
});
