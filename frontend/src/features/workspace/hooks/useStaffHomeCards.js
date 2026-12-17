import { useClosureList } from '@/features/evaluation';
import { useEgresosPorVerificar, usePendingRegularRequests } from '@/features/graduation';
import { usePendingApplications, useWaitlists } from '@/features/enrollment';
import { useAlumnos } from '@/features/identity';
import { useJustificacionesPendientes, useSolicitudesPendientes } from '@/features/attendance';
import { oldestAgeDays, toCard } from '@/features/workspace/lib/homeCards';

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

function attendanceCards(role, justifications, attendanceChanges) {
  return [
    pagedCard({ id: 'justifications', title: 'Justificaciones', icon: 'clip', to: `/${role}/solicitudes-de-asistencia?tab=justificaciones`, unit: 'pendientes', tip: 'Justificaciones de inasistencia que esperan revisión.' }, justifications, 'classDate'),
    listCard({ id: 'attendanceChanges', title: 'Cambios de asistencia', icon: 'userCheck', to: `/${role}/solicitudes-de-asistencia?tab=correcciones`, unit: 'pendientes', tip: 'Cambios de asistencia pedidos por docentes que esperan aprobación.' }, attendanceChanges, 'createdAt'),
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
    ...attendanceCards('preceptor', justifications, attendanceChanges),
    listCard({ id: 'applications', title: 'Solicitudes de ingreso', icon: 'userPlus', to: '/preceptor/solicitudes-de-ingreso', unit: 'pendientes', tip: 'Postulantes con solicitud de ingreso sin resolver.' }, applications, 'requestedAt'),
    pagedCard({ id: 'documents', title: 'Documentación pendiente', icon: 'file', to: '/preceptor/alumnos?documentacion=pendiente', unit: 'alumnos', tip: 'Alumnos activos a los que les falta algún documento obligatorio.' }, documents, null),
    toCard(
      { id: 'waitlists', title: 'Listas de espera con cupo libre', icon: 'seat', to: '/preceptor/inscripciones/listas-de-espera?withFreeSeat=true', unit: 'listas', tip: 'Comisiones y cursos con lugar libre y personas esperando: hay que promover a alguien.' },
      [waitlists],
      () => ({ count: waitlists.data?.totalElements ?? waitlists.data?.items?.length ?? 0, ageDays: null }),
    ),
  ];
}
