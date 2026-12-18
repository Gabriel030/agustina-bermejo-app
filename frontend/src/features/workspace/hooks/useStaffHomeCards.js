import { useMyModules } from '@/hooks/useMyModules';
import { useConfigsPendientes, useClosureList, useGradePublicationSummary, useMesas } from '@/features/evaluation';
import { useEgresosPendientes, useEgresosPorVerificar, usePendingRegularRequests } from '@/features/graduation';
import { useExcepcionesPendientes, usePendingApplications, useWaitlists } from '@/features/enrollment';
import { useAuthorizationRequests } from '@/features/billing';
import { usePendingOfferCycles } from '@/features/academic-structure';
import { useAlumnos } from '@/features/identity';
import { useJustificacionesPendientes, useSolicitudesPendientes } from '@/features/attendance';
import { formatearFecha } from '@/lib/comisiones';
import { oldestAgeDays, toCard, upcomingBoards } from '@/features/workspace/lib/homeCards';
import { ATTENTION_LIMIT, boardsNeedingAttention } from '@/features/workspace/lib/examBoardAttention';
import { daysSince } from '@/lib/aprobaciones';

const DELAYED_DAYS = 3;

const BILLING_PENDING_SEARCH = { statuses: ['PENDING'], sort: 'EXPIRES_ON', descending: false, page: 0, size: 50 };
const CLOSURES_WAITING = { status: 'TEACHER_CONFIRMED', termId: '', q: '', page: 1 };

function listCard(definition, query, dateField) {
  return toCard(definition, [query], () => {
    const items = query.data ?? [];
    return { count: items.length, ageDays: oldestAgeDays(items.map((item) => item[dateField])) };
  });
}

function closuresCard(definition, query) {
  return toCard(definition, [query], () => {
    const items = query.data?.items ?? [];
    const total = query.data?.totalElements ?? items.length;
    return { count: total, ageDays: oldestAgeDays(items.map((item) => item.statusDate), total) };
  });
}

function pagedCard(definition, query, dateField) {
  return toCard(definition, [query], () => {
    const items = query.data?.items ?? [];
    const total = query.data?.totalElements ?? items.length;
    return { count: total, ageDays: oldestAgeDays(items.map((item) => item[dateField]), total) };
  });
}

export function useDirectorHomeCards() {
  const modules = useMyModules();
  const graduations = useEgresosPendientes();
  const offers = usePendingOfferCycles();
  const configs = useConfigsPendientes();
  const exceptions = useExcepcionesPendientes();
  const closures = useClosureList(CLOSURES_WAITING);
  const boards = useMesas('SCHEDULED');
  const gradeInbox = useGradePublicationSummary();
  const authorizations = useAuthorizationRequests(BILLING_PENDING_SEARCH, { enabled: modules.billingEnabled });

  const approvalRows = [
    { label: 'Egresos', count: graduations.data?.length ?? 0, to: '/director/aprobaciones/egresos' },
    { label: 'Oferta académica', count: offers.data?.length ?? 0, to: '/director/aprobaciones/oferta-academica' },
    { label: 'Configuración de evaluación', count: configs.data?.length ?? 0, to: '/director/aprobaciones/configuracion-evaluacion' },
  ];

  const cards = [
    toCard(
      { id: 'approvals', title: 'Otras aprobaciones', icon: 'inbox', to: '/director/aprobaciones', unit: 'pendientes', tip: 'Trámites que esperan tu decisión, por tipo. No incluye excepciones ni facturación, que tienen su propia tarjeta.', wide: true },
      [graduations, offers, configs],
      () => ({
        count: approvalRows.reduce((sum, row) => sum + row.count, 0),
        ageDays: oldestAgeDays([
          ...graduations.data.map((item) => item.requestedAt),
          ...offers.data.map((item) => item.submittedAt),
          ...configs.data.map((item) => item.submittedAt),
        ]),
        rows: approvalRows,
      }),
    ),
    ...(gradeInbox.data?.enabled === true
      ? [
          toCard(
            { id: 'gradePublication', title: 'Notas por publicar', icon: 'inbox', to: '/director/aprobaciones/notas-por-publicar', unit: 'pendientes', tip: 'Evaluaciones que los docentes enviaron a autorización y esperan que las publiques o las devuelvas.' },
            [gradeInbox],
            () => ({ count: gradeInbox.data.pendingCount, ageDays: null }),
          ),
        ]
      : []),
    closuresCard({ id: 'closures', title: 'Cierres sin acta', icon: 'lock', to: '/director/cierres-de-comision?status=TEACHER_CONFIRMED', unit: 'pendientes', tip: 'Comisiones confirmadas por el docente que esperan el acta de cierre.' }, closures),
    listCard({ id: 'exceptions', title: 'Excepciones elevadas', icon: 'alert', to: '/director/aprobaciones/excepciones?status=PENDING', unit: 'pendientes', tip: 'Excepciones que Secretaría elevó a Dirección para decidir.' }, exceptions, 'requestedAt'),
    toCard(
      { id: 'boards', title: 'Mesas de examen', icon: 'calendar', to: '/director/mesas-de-examen', unit: 'esta semana', agenda: true, tip: 'Mesas de examen programadas para los próximos 7 días.' },
      [boards],
      () => {
        const upcoming = upcomingBoards(boards.data ?? []);
        return { count: upcoming.length, ageDays: null, foot: upcoming[0] ? `Próxima: ${formatearFecha(upcoming[0].examDate)}` : null, tone: 'warning' };
      },
    ),
  ];

  if (modules.billingEnabled) {
    cards.push(pagedCard({ id: 'authorizations', title: 'Facturación por autorizar', icon: 'receipt', to: '/director/aprobaciones/facturacion?status=PENDING', unit: 'pendientes', tip: 'Operaciones de facturación que Administración pidió autorizar.' }, authorizations, 'requestedAt'));
  }
  return cards;
}

function delayedFoot(items, dateField) {
  const delayed = items.filter((item) => (daysSince(item[dateField]) ?? 0) > DELAYED_DAYS).length;
  return delayed > 0 ? `${delayed} con más de ${DELAYED_DAYS} días` : null;
}

function attendanceCards(role, justifications, attendanceChanges, { compact = false } = {}) {
  const justificationCard = pagedCard({ id: 'justifications', title: 'Justificaciones', icon: 'clip', to: `/${role}/solicitudes-de-asistencia?tab=justificaciones`, unit: 'pendientes', tip: 'Justificaciones de inasistencia que esperan revisión.' }, justifications, 'classDate');
  const changesCard = listCard({ id: 'attendanceChanges', title: 'Cambios de asistencia', icon: 'userCheck', to: `/${role}/solicitudes-de-asistencia?tab=correcciones`, unit: 'pendientes', tip: 'Cambios de asistencia pedidos por docentes que esperan aprobación.' }, attendanceChanges, 'createdAt');
  if (!compact) return [justificationCard, changesCard];
  const justificationItems = justifications.data?.items ?? [];
  return [
    justificationCard.state === 'ready'
      ? { ...justificationCard, linkLabel: 'Ver solicitudes', tone: 'neutral', foot: delayedFoot(justificationItems, 'classDate') }
      : justificationCard,
    { ...changesCard, compact: true },
  ];
}

export function useAdministrativeHomeCards(role) {
  const graduations = useEgresosPorVerificar();
  const certificates = usePendingRegularRequests();
  const applications = usePendingApplications();
  const justifications = useJustificacionesPendientes();
  const attendanceChanges = useSolicitudesPendientes();
  const closures = useClosureList(CLOSURES_WAITING);

  return [
    listCard({ id: 'graduations', title: 'Egresos por verificar', icon: 'cap', to: `/${role}/egresos-por-verificar`, unit: 'pendientes', tip: 'Solicitudes de egreso a las que les falta verificar la documentación antes de elevarlas a Dirección.' }, graduations, 'requestedAt'),
    listCard({ id: 'certificates', title: 'Constancias solicitadas', icon: 'file', to: `/${role}/constancias`, unit: 'pendientes', tip: 'Constancias que pidieron los alumnos y todavía no se emitieron.' }, certificates, 'requestedAt'),
    listCard({ id: 'applications', title: 'Solicitudes de ingreso', icon: 'userPlus', to: `/${role}/solicitudes-de-ingreso`, unit: 'pendientes', tip: 'Postulantes con solicitud de ingreso sin resolver.' }, applications, 'requestedAt'),
    ...attendanceCards(role, justifications, attendanceChanges),
    closuresCard({ id: 'closures', title: 'Cierres a aprobar', icon: 'lock', to: `/${role}/cierres-de-comision?status=TEACHER_CONFIRMED`, unit: 'pendientes', tip: 'Cierres de comisión que esperan la aprobación administrativa.' }, closures),
  ];
}

export function usePreceptorHomeCards() {
  const applications = usePendingApplications();
  const justifications = useJustificacionesPendientes();
  const attendanceChanges = useSolicitudesPendientes();
  const documents = useAlumnos({ status: 'ACTIVE', onboardingStatus: 'CONFIRMADO', missingDocuments: true, page: 0, size: 1 });
  const waitlists = useWaitlists({ withFreeSeat: true, page: 0 });

  return [
    ...attendanceCards('preceptor', justifications, attendanceChanges, { compact: true }),
    { ...listCard({ id: 'applications', title: 'Solicitudes de ingreso', icon: 'userPlus', to: '/preceptor/solicitudes-de-ingreso', unit: 'pendientes', tip: 'Postulantes con solicitud de ingreso sin resolver.' }, applications, 'requestedAt'), compact: true },
    pagedCard({ id: 'documents', title: 'Documentación pendiente', icon: 'file', to: '/preceptor/alumnos?documentacion=pendiente', unit: 'alumnos', support: 'Les falta al menos un documento', linkLabel: 'Ver en el padrón', tip: 'Alumnos activos a los que les falta algún documento obligatorio.' }, documents, null),
    toCard(
      { id: 'waitlists', title: 'Listas de espera con cupo libre', icon: 'seat', compact: true, to: '/preceptor/inscripciones/listas-de-espera?withFreeSeat=true', unit: 'listas', tip: 'Comisiones y cursos con lugar libre y personas esperando: hay que promover a alguien.' },
      [waitlists],
      () => ({ count: waitlists.data?.totalElements ?? waitlists.data?.items?.length ?? 0, ageDays: null }),
    ),
  ];
}

export function usePreceptorExamBoardsAttention() {
  const boards = useMesas('SCHEDULED');
  if (boards.isError) return { state: boards.error?.status === 403 ? 'forbidden' : 'error', items: [] };
  if (boards.isLoading) return { state: 'loading', items: [] };
  return { state: 'ready', items: boardsNeedingAttention(boards.data ?? []).slice(0, ATTENTION_LIMIT) };
}
