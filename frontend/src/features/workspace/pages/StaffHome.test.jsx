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
import { AdministrativoInicio, DirectorInicio, SubdirectorInicio } from '@/features/workspace/pages/StaffHome';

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
};

function serve({ billing = 'FULL', empty = false, failing = [], boards, holidays = [], terms = [] } = {}) {
  const handlers = Object.entries(SOURCES).map(([path, build]) =>
    http.get(`${API}${path}`, () => {
      if (failing.includes(path)) return HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 });
      if (path === '/holidays' && !empty) return HttpResponse.json(contractList(path, holidays));
      if (path === '/terms' && !empty) return HttpResponse.json(contractList(path, terms));
      if (path === '/exam-boards' && boards) return HttpResponse.json(contractList(path, boards));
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

describe('StaffHome', () => {
  it('director sees pending counts and navigates', async () => {
    serve();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const approvals = await readyCard('Otras aprobaciones');
    expect(within(approvals).getByText('4')).toBeInTheDocument();
    expect(within(approvals).getByRole('link', { name: 'Otras aprobaciones' })).toHaveAttribute('href', '/director/aprobaciones');
    expect(within(approvals).getByRole('link', { name: /Egresos/ })).toHaveAttribute('href', '/director/aprobaciones/egresos');
    expect(within(approvals).queryByText(/Más antiguo/)).not.toBeInTheDocument();
    expect(within(await readyCard('Excepciones elevadas')).getByRole('link', { name: 'Excepciones elevadas' })).toHaveAttribute('href', '/director/aprobaciones/excepciones?status=PENDING');
    expect(within(await readyCard('Cierres sin acta')).getByText('Más antiguo: hace 6 días')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Empezar por lo más urgente' })).toHaveAttribute('href', '/director/aprobaciones');
    expect(screen.getByText('Alumnos en riesgo')).toBeInTheDocument();
    const risk = screen.getByRole('region', { name: 'Alumnos en riesgo' });
    expect(await within(risk).findByText('2')).toBeInTheDocument();
    expect(within(risk).getByRole('link', { name: '1 superó el máximo' })).toHaveAttribute('href', '/director/asistencia/en-riesgo?status=FREE');
    expect(within(risk).getByRole('link', { name: '1 cerca del límite' })).toHaveAttribute('href', '/director/asistencia/en-riesgo?status=NEAR_LIMIT');
  });

  it('summary adds up pending counts and shows the oldest wait, leaving exam boards out', async () => {
    serve();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Otras aprobaciones');
    await readyCard('Mesas de examen');
    await readyCard('Facturación por autorizar');
    const summary = screen.getByRole('status');
    expect(summary).toHaveTextContent('7 pendientes');
    expect(summary).toHaveTextContent('lo más antiguo espera hace 9 días');
  });

  it('summary omits the oldest wait when a card cannot tell its age', async () => {
    serve({ billing: 'OFF' });
    server.use(
      http.get(`${API}/commission-closures`, () =>
        HttpResponse.json({ ...contractList('/commission-closures', [{ statusDate: daysAgo(6) }]), totalElements: 15 }),
      ),
    );
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Cierres sin acta');
    await readyCard('Otras aprobaciones');
    await readyCard('Excepciones elevadas');
    const summary = await screen.findByText(/20 pendientes/);
    expect(summary.closest('[role="status"]')).not.toHaveTextContent('lo más antiguo');
  });

  it('highlights only the most urgent card, without an age footer', async () => {
    serve();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const approvals = await readyCard('Otras aprobaciones');
    expect(approvals.className).toContain('border-highlight');
    const closures = await readyCard('Cierres sin acta');
    expect(closures.className).not.toContain('border-highlight');
    expect(within(closures).getByText('Más antiguo: hace 6 días')).toBeInTheDocument();
    expect(screen.queryByText('Lo más urgente')).not.toBeInTheDocument();
  });

  it('partial state says at least N and counts the cards that did not load', async () => {
    serve({ failing: ['/commission-closures'] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await screen.findByRole('alert');
    await readyCard('Otras aprobaciones');
    await readyCard('Excepciones elevadas');
    await readyCard('Facturación por autorizar');
    const summary = screen.getByRole('status');
    await waitFor(() => expect(summary).toHaveTextContent('Al menos 6 pendientes'));
    expect(summary).toHaveTextContent('1 tarjeta sin cargar');
    expect(summary).not.toHaveTextContent('lo más antiguo');
  });

  it('error card keeps the danger color in text only, not in the border', async () => {
    serve({ failing: ['/commission-closures'] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const alert = await screen.findByRole('alert');
    expect(alert.closest('article').className).not.toContain('border-danger');
    expect(alert.className).toContain('text-danger-ink');
  });

  it('loading state shows card skeletons and no call to action', async () => {
    serve();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(screen.getByRole('article', { name: 'Cierres sin acta' }).querySelector('[aria-busy]')).not.toBeNull();
    expect(screen.queryByRole('link', { name: 'Empezar por lo más urgente' })).not.toBeInTheDocument();
    expect(screen.queryByText('Todo al día')).not.toBeInTheDocument();
    await readyCard('Cierres sin acta');
  });

  it('all clear state says it once without repeating zeros', async () => {
    serve({ empty: true });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByText('Todo al día')).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('Sin pendientes');
    expect(screen.queryByText('0')).not.toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Cierres sin acta' })).not.toBeInTheDocument();
    expect(screen.getByText('Alumnos en riesgo')).toBeInTheDocument();
  });

  it('every card forbidden replaces the whole page with an access message', async () => {
    serve();
    server.use(...Object.keys(SOURCES).map((path) => http.get(`${API}${path}`, () => HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 }))));
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Empezar por lo más urgente' })).not.toBeInTheDocument();
  });

  it('one forbidden card keeps the page and does not count as unloaded or urgent', async () => {
    serve();
    server.use(http.get(`${API}/commission-closures`, () => HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 })));
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await screen.findByRole('article', { name: 'Cierres sin acta' });
    await waitFor(() => expect(within(screen.getByRole('article', { name: 'Cierres sin acta' })).getByText('No tenés acceso a esto')).toBeInTheDocument());
    const card = screen.getByRole('article', { name: 'Cierres sin acta' });
    expect(screen.queryByText('No tenés acceso a esta pantalla')).not.toBeInTheDocument();
    expect(within(card).queryByRole('button', { name: /Reintentar/ })).not.toBeInTheDocument();
    await waitFor(() => expect(screen.queryByText(/sin cargar/i)).not.toBeInTheDocument());
    expect(await screen.findByRole('link', { name: 'Empezar por lo más urgente' })).toBeInTheDocument();
  });

  it('forbidden upcoming events keeps the page', async () => {
    serve();
    server.use(http.get(`${API}/holidays`, () => HttpResponse.json(errorBody('ACCESS_DENIED'), { status: 403 })));
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await screen.findByRole('article', { name: 'Próximos eventos' });
    await waitFor(() => expect(within(screen.getByRole('article', { name: 'Próximos eventos' })).getByText('No tenés acceso a esto')).toBeInTheDocument());
    expect(screen.queryByText('No tenés acceso a esta pantalla')).not.toBeInTheDocument();
  });

  it('billing cards hidden when billing is off', async () => {
    serve({ billing: 'OFF' });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Excepciones elevadas');
    expect(screen.queryByText(/Facturación por autorizar/)).not.toBeInTheDocument();
  });

  it('billing cards shown when billing is on', async () => {
    serve({ billing: 'FULL' });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await readyCard('Facturación por autorizar')).toBeInTheDocument();
  });

  it('one failing card does not break the others', async () => {
    serve({ failing: ['/director-approval-requests'] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const alert = await screen.findByRole('alert');
    const failed = alert.closest('article');
    expect(failed).toHaveAccessibleName('Excepciones elevadas');
    expect(alert).toHaveTextContent('No pudimos cargar esta tarjeta');
    expect(screen.getAllByRole('alert')).toHaveLength(1);
    expect(within(await readyCard('Cierres sin acta')).getByText('1')).toBeInTheDocument();
    serve();
    await userEvent.click(within(failed).getByRole('button', { name: 'Reintentar' }));
    expect(within(await readyCard('Excepciones elevadas')).getByText('1')).toBeInTheDocument();
  });

  it('empty state when nothing is pending', async () => {
    serve({ empty: true });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByText('Todo al día')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Empezar por lo más urgente' })).not.toBeInTheDocument();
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
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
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
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    const upcoming = await readyCard('Próximos eventos');
    expect(within(upcoming).getByText('No hay eventos próximos')).toBeInTheDocument();
    expect(within(upcoming).queryByRole('alert')).not.toBeInTheDocument();
  });

  it('upcoming card reports a failed source instead of an empty calendar', async () => {
    serve({ failing: ['/holidays'] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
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
    const graduations = await readyCard('Egresos por verificar');
    expect(within(graduations).getByRole('link', { name: 'Egresos por verificar' })).toHaveAttribute('href', '/administrativo/egresos-por-verificar');
    expect(screen.queryByRole('article', { name: 'Otras aprobaciones' })).not.toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Excepciones elevadas' })).not.toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Mesas de examen' })).not.toBeInTheDocument();
  });

  it('director requests each source once in parallel', async () => {
    serve();
    const recorder = recordApiRequests();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    await readyCard('Facturación por autorizar');
    await readyCard('Otras aprobaciones');
    const requests = await settledRequests(recorder);
    recorder.stop();
    expect(recorder.duplicates()).toEqual([]);
    expect(requests.filter((request) => request.startsWith('GET /graduation-requests'))).toHaveLength(1);
    expect(requests.filter((request) => request.startsWith('GET /me/modules'))).toHaveLength(1);
    expect(requests.filter((request) => request.startsWith('GET /authorization-requests'))).toHaveLength(1);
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
    await readyCard('Egresos por verificar');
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
    await readyCard('Egresos por verificar');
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
      expect(within(await readyCard(title)).getByRole('link', { name: title })).toHaveAttribute('href', href);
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

  it('director cards link to their pending destinations', async () => {
    serve();
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(within(await readyCard('Cierres sin acta')).getByRole('link', { name: 'Cierres sin acta' })).toHaveAttribute('href', '/director/cierres-de-comision?status=TEACHER_CONFIRMED');
    expect(within(await readyCard('Facturación por autorizar')).getByRole('link', { name: 'Facturación por autorizar' })).toHaveAttribute('href', '/director/aprobaciones/facturacion?status=PENDING');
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
    expect(await within(await readyCard('Solicitudes de asistencia')).findByText('1 justificación y 1 corrección')).toBeInTheDocument();
  });

  it('director failing card is not counted as settled', async () => {
    serve({ empty: true, failing: ['/commission-closures'] });
    renderWithAppCache(<DirectorInicio />, { route: '/director/inicio' });
    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar esta tarjeta');
    expect(screen.getByRole('article', { name: 'Cierres sin acta' })).toBeInTheDocument();
    expect(await screen.findByText(/^Sin pendientes: .*Mesas de examen/)).not.toHaveTextContent('Cierres sin acta');
    expect(screen.queryByText('Todo al día')).not.toBeInTheDocument();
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
      expect(await readyCard(title)).toBeInTheDocument();
    }
    cleanup();
    serve({ billing: 'OFF' });
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    await readyCard('Alumnos en riesgo');
    expect(screen.queryByRole('article', { name: 'Alumnos con cuota vencida' })).not.toBeInTheDocument();
    expect(screen.queryByRole('article', { name: 'Facturación del mes' })).not.toBeInTheDocument();
  });

  it('every summary card is clickable and shows a chevron', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    for (const title of ['Solicitudes de asistencia', 'Egresos por verificar', 'Alumnos con cuota vencida', 'Alumnos en riesgo']) {
      const card = await readyCard(title);
      expect(card.querySelector('svg.lucide-chevron-right')).not.toBeNull();
    }
  });

  it('counts students in debt and links the card to Financiero', async () => {
    serve();
    renderWithAppCache(<AdministrativoInicio />, { route: '/administrativo/inicio' });
    const debt = await readyCard('Alumnos con cuota vencida');
    expect(within(debt).getByText('7')).toBeInTheDocument();
    expect(within(debt).getByRole('link', { name: 'Alumnos con cuota vencida' })).toHaveAttribute('href', '/administrativo/financiero');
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
