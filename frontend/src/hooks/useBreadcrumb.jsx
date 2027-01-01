import { generatePath, matchRoutes, useLocation, useParams, useSearchParams } from 'react-router-dom';
import { useMiInscripcion, useMisCursos, useMisMatriculaciones, useMyCourseEnrollment } from '@/features/enrollment/hooks/useStudentEnrollment';
import { useComisionesDictadas } from '@/features/academic-structure/hooks/useTeachingSections';
import { useConfiguracionComision, useConfiguracionComisionStaff } from '@/features/evaluation/hooks/useEvaluationConfig';
import { useLegajoAlumno } from '@/features/identity/hooks/useLegajoAlumno';
import { useLegajoPersonal } from '@/features/identity/hooks/useLegajoPersonal';
import { Skeleton } from '@/components/Skeleton';
import { ROLE_ROUTES, SHARED_ROUTES, foreignStaffRoutesFor } from '@/routes/featureRoutes';
import { procedureOf } from '@/features/graduation/procedures/lib/procedures';
import { useActiveRole } from '@/hooks/useActiveRole';
import { STAFF_ROLE_BASES, appPath, rolePrefix } from '@/lib/appPaths';

const RECORD_ROLES = ['preceptor', 'administrativo', 'subdirector', 'director'];
const OFFICE_ROLES = ['administrativo', 'subdirector', 'director'];

const ETIQUETA_TAB_COMISION = {
  avisos: 'Avisos',
};

const ETIQUETA_TAB = {
  'plan-de-estudio': 'Plan de estudio',
  notas: 'Notas',
  'mesas-de-examen': 'Mesas de examen',
  asistencia: 'Asistencia',
  tramites: 'Trámites',
  egreso: 'Trámites',
};

const ETIQUETA_TAB_PADRON = {
  activos: 'Activos',
  prospectos: 'Prospectos',
  bajas: 'Bajas',
};

function declaredTrail(pathname, activeRoleBase) {
  const routes = [
    ...ROLE_ROUTES.flatMap((route) =>
      route.roles
        .filter((role) => (STAFF_ROLE_BASES.includes(role) ? role === activeRoleBase : true))
        .map((role) => ({ path: appPath(role, route.path), trail: route.trail, base: `${rolePrefix(role)}/` })),
    ),
    ...ROLE_ROUTES.filter((route) => foreignStaffRoutesFor(activeRoleBase, route.path).includes(route))
      .map((route) => ({ path: appPath(activeRoleBase, route.path), trail: route.trail, base: '/' })),
    ...SHARED_ROUTES.map((route) => ({ path: route.path, trail: route.trail, base: '/' })),
  ];
  const match = matchRoutes(routes, pathname)?.at(-1);
  if (!Array.isArray(match?.route.trail)) return [];
  const { base, trail } = match.route;
  return trail.map(([label, to]) => {
    if (!to) return { label };
    return { label, to: generatePath(to.startsWith('/') ? to : `${base}${to}`, match.params) };
  });
}

export function useBreadcrumb() {
  const location = useLocation();
  const params = useParams();
  const [searchParams] = useSearchParams();
  const { roleBase } = useActiveRole();

  const enDetalleMateria = /^\/alumno\/mis-carreras\/materias\/[^/]+$/.test(location.pathname);
  const { data: inscripcion } = useMiInscripcion(params.id, enDetalleMateria);

  const enDetalleMiCurso = /^\/alumno\/mis-cursos\/[^/]+$/.test(location.pathname);
  const { data: cursoDetalle } = useMyCourseEnrollment(params.id, enDetalleMiCurso);

  const enDetallePagosCurso = /^\/alumno\/pagos\/curso\/[^/]+$/.test(location.pathname);
  const enDetallePagosCarrera = /^\/alumno\/pagos\/carrera\/[^/]+$/.test(location.pathname);
  const enMatriculaAnticipada = /^\/alumno\/pagos\/carrera\/[^/]+\/matricula-anticipada$/.test(location.pathname);
  const enDetallePagos = enDetallePagosCurso || enDetallePagosCarrera;
  const { data: cursos } = useMisCursos(enDetallePagosCurso);
  const { data: carreras } = useMisMatriculaciones(enDetallePagosCarrera || enMatriculaAnticipada);

  const enLegajoAlumno = RECORD_ROLES.includes(roleBase) && /^\/alumnos\/(?!nuevo$)[^/]+$/.test(location.pathname);
  const { data: legajo } = useLegajoAlumno(params.id, enLegajoAlumno);

  const enPedirReembolso = OFFICE_ROLES.includes(roleBase) && /^\/alumnos\/[^/]+\/reembolsos\/nuevo$/.test(location.pathname);
  const { data: legajoReembolso } = useLegajoAlumno(params.id, enPedirReembolso);

  const enLegajoPersonal = OFFICE_ROLES.includes(roleBase) && /^\/personal\/[^/]+$/.test(location.pathname);
  const { data: legajoPersonal } = useLegajoPersonal(params.id, enLegajoPersonal);

  const enNuevoAviso = /^\/mis-comisiones\/[^/]+\/avisos\/nuevo$/.test(location.pathname);
  const enEditarAviso = /^\/mis-comisiones\/[^/]+\/avisos\/[^/]+\/editar$/.test(location.pathname);
  const enDetalleComision = /^\/mis-comisiones\/[^/]+$/.test(location.pathname) || enNuevoAviso || enEditarAviso;
  const esCursoSuelto = searchParams.get('type') === 'COURSE';
  const { data: comision } = useConfiguracionComision(enDetalleComision && !esCursoSuelto ? params.sectionId : undefined);
  const { data: dictadas } = useComisionesDictadas(enDetalleComision && esCursoSuelto);

  const enRevisarConfiguracion = /^\/revisar-configuracion\/[^/]+$/.test(location.pathname);
  const { data: configRevisar } = useConfiguracionComisionStaff(enRevisarConfiguracion ? params.sectionId : undefined);

  const enNotaDeCredito = OFFICE_ROLES.includes(roleBase) && /^\/facturacion\/cuotas\/[^/]+\/nota-de-credito$/.test(location.pathname);
  const billingInboxDetail = /^\/aprobaciones(?:\/facturacion)?\/(\d+)$/.exec(location.pathname);
  if (billingInboxDetail) {
    const requestLabel = `Pedido N.º ${billingInboxDetail[1]}`;
    if (roleBase === 'director') {
      return [
        { label: 'Aprobaciones', to: '/aprobaciones' },
        { label: 'Operaciones de facturación', to: '/aprobaciones/facturacion' },
        { label: requestLabel },
      ];
    }
    return [{ label: 'Aprobaciones', to: `/aprobaciones` }, { label: requestLabel }];
  }

  const exceptionDetail = /^\/(aprobaciones\/excepciones-por-reclamo|constancias\/excepciones)\/(\d+)$/.exec(location.pathname);
  if (exceptionDetail) {
    const label = `Pedido ${exceptionDetail[2]}`;
    if (exceptionDetail[1].startsWith('aprobaciones')) {
      return [
        { label: 'Aprobaciones', to: '/aprobaciones' },
        { label: 'Excepciones por reclamo', to: '/aprobaciones/excepciones-por-reclamo' },
        { label },
      ];
    }
    return [
      { label: 'Constancias', to: '/constancias' },
      { label: 'Excepciones', to: '/constancias' },
      { label },
    ];
  }

  if (location.pathname === '/aprobaciones/excepciones-por-reclamo') {
    return [{ label: 'Aprobaciones', to: '/aprobaciones' }, { label: 'Excepciones por reclamo' }];
  }

  if (location.pathname === '/aprobaciones/facturacion') {
    return [{ label: 'Aprobaciones', to: '/aprobaciones' }, { label: 'Operaciones de facturación' }];
  }

  if (enNotaDeCredito) {
    const alumno = searchParams.get('alumno');
    return [
      { label: 'Estados de cuenta', to: `/facturacion${alumno ? `?alumno=${alumno}` : ''}` },
      { label: 'Nota de crédito' },
    ];
  }

  if (location.pathname === '/alumno/pagos/notas-de-credito') {
    return [{ label: 'Mis pagos', to: '/alumno/pagos' }, { label: 'Mis notas de crédito' }];
  }

  const enPagos = location.pathname === '/alumno/pagos';
  if (enPagos) {
    return [{ label: 'Mis pagos' }];
  }

  if (enMatriculaAnticipada) {
    const found = carreras?.find((m) => m.id === +params.enrollmentId);
    return [
      { label: 'Mis pagos', to: '/alumno/pagos' },
      { label: found ? (found.programName ?? `Carrera #${found.programId}`) : <Skeleton className="h-4 w-32" />, to: `/alumno/pagos/carrera/${params.enrollmentId}` },
      { label: 'Pagar la matrícula anticipada' },
    ];
  }

  if (enDetallePagos) {
    let productName;
    const id = +params.enrollmentId;
    if (enDetallePagosCurso) {
      const found = cursos?.find((c) => c.id === id);
      productName = found ? (found.courseName ?? `Curso #${found.courseId}`) : <Skeleton className="h-4 w-32" />;
    } else {
      const found = carreras?.find((m) => m.id === id);
      productName = found ? (found.programName ?? `Carrera #${found.programId}`) : <Skeleton className="h-4 w-32" />;
    }
    return [
      { label: 'Mis pagos', to: '/alumno/pagos' },
      { label: productName },
    ];
  }

  if (enPedirReembolso) {
    return [
      { label: 'Padrón de alumnos', to: `/alumnos` },
      {
        label: legajoReembolso ? `${legajoReembolso.apellido}, ${legajoReembolso.nombre}` : <Skeleton className="h-4 w-24" />,
        to: `/alumnos/${params.id}?view=financiero`,
      },
      { label: 'Pedir reembolso' },
    ];
  }

  if (enLegajoPersonal) {
    const tabOrigen = searchParams.get('tab');
    const items = [{ label: 'Gestión de personal', to: `/personal` }];
    if (tabOrigen === 'bajas') {
      items.push({ label: 'Bajas', to: `/personal?tab=bajas` });
    }
    items.push({ label: legajoPersonal ? `${legajoPersonal.apellido}, ${legajoPersonal.nombre}` : <Skeleton className="h-4 w-24" /> });
    return items;
  }

  if (enLegajoAlumno) {
    const tabOrigen = searchParams.get('tab');
    const items = [
      { label: 'Padrón de alumnos', to: `/alumnos` },
    ];
    if (tabOrigen && ETIQUETA_TAB_PADRON[tabOrigen]) {
      items.push({ label: ETIQUETA_TAB_PADRON[tabOrigen], to: `/alumnos?tab=${tabOrigen}` });
    }
    items.push({ label: legajo ? `${legajo.apellido}, ${legajo.nombre}` : <Skeleton className="h-4 w-24" /> });
    return items;
  }

  if (enDetalleComision) {
    const enFormulario = enNuevoAviso || enEditarAviso;
    const tabComision = esCursoSuelto || enFormulario ? 'avisos' : (searchParams.get('tab') ?? 'evaluacion');
    const curso = esCursoSuelto
      ? (dictadas ?? []).find((s) => s.type === 'COURSE' && String(s.id) === params.sectionId)
      : null;
    const seccion = esCursoSuelto ? curso : comision;
    const items = [
      { label: 'Mis comisiones', to: '/mis-comisiones' },
      { label: seccion ? `${seccion.subjectName} · ${seccion.sectionName}` : <Skeleton className="h-4 w-24" /> },
    ];
    if (ETIQUETA_TAB_COMISION[tabComision]) {
      if (!esCursoSuelto) {
        items[1] = { ...items[1], to: `/mis-comisiones/${params.sectionId}` };
      }
      const sufijo = esCursoSuelto ? '&type=COURSE' : '';
      items.push(
        enFormulario
          ? { label: 'Avisos', to: `/mis-comisiones/${params.sectionId}?tab=avisos${sufijo}` }
          : { label: ETIQUETA_TAB_COMISION[tabComision] },
      );
      if (enFormulario) {
        items.push({ label: enNuevoAviso ? 'Nuevo aviso' : 'Editar aviso' });
      }
    }
    return items;
  }

  if (enRevisarConfiguracion) {
    return [
      { label: 'Aprobaciones', to: '/aprobaciones' },
      { label: configRevisar ? `${configRevisar.subjectName} · ${configRevisar.sectionName}` : <Skeleton className="h-4 w-24" /> },
    ];
  }

  if (enDetalleMiCurso) {
    return [
      { label: 'Mis cursos', to: '/alumno/mis-cursos' },
      { label: cursoDetalle ? cursoDetalle.courseName : <Skeleton className="h-4 w-24" /> },
    ];
  }

  if (enDetalleMateria) {
    return [
      { label: 'Mis carreras', to: '/alumno/mis-carreras' },
      { label: 'Materias', to: '/alumno/mis-carreras?tab=materias' },
      { label: inscripcion ? inscripcion.subjectName : <Skeleton className="h-4 w-24" /> },
    ];
  }

  if (location.pathname === '/alumno/mis-carreras') {
    const tab = searchParams.get('tab') ?? 'materias';
    if (tab === 'materias') {
      return [{ label: 'Mis carreras' }];
    }
    const openProcedure = searchParams.get('tramite');
    const procedureLabel = openProcedure === 'egreso' ? 'Solicitud de egreso' : procedureOf(openProcedure)?.title;
    if (procedureLabel && ETIQUETA_TAB[tab] === 'Trámites') {
      const proceduresParams = new URLSearchParams(searchParams);
      proceduresParams.set('tab', 'tramites');
      proceduresParams.delete('tramite');
      return [
        { label: 'Mis carreras', to: '/alumno/mis-carreras' },
        { label: 'Trámites', to: `/alumno/mis-carreras?${proceduresParams}` },
        { label: procedureLabel },
      ];
    }
    return [{ label: 'Mis carreras', to: '/alumno/mis-carreras' }, { label: ETIQUETA_TAB[tab] ?? tab }];
  }

  return declaredTrail(location.pathname, roleBase);
}
