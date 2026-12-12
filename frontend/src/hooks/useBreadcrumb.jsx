import { generatePath, matchRoutes, useLocation, useParams, useSearchParams } from 'react-router-dom';
import { useMiInscripcion, useMisCursos, useMisMatriculaciones, useMyCourseEnrollment } from '@/features/enrollment/hooks/useStudentEnrollment';
import { useComisionesDictadas } from '@/features/academic-structure/hooks/useTeachingSections';
import { useConfiguracionComision, useConfiguracionComisionStaff } from '@/features/evaluation/hooks/useEvaluationConfig';
import { useLegajoAlumno } from '@/features/identity/hooks/useLegajoAlumno';
import { useLegajoPersonal } from '@/features/identity/hooks/useLegajoPersonal';
import { Skeleton } from '@/components/Skeleton';
import { ROLE_ROUTES, SHARED_ROUTES } from '@/routes/featureRoutes';
import { procedureOf } from '@/features/graduation/procedures/lib/procedures';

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

function declaredTrail(pathname) {
  const routes = [
    ...ROLE_ROUTES.flatMap((route) => route.roles.map((role) => ({ path: `/${role}/${route.path}`, trail: route.trail, base: `/${role}/` }))),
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

  const enLegajoAlumno = /^\/(preceptor|administrativo|subdirector|director)\/alumnos\/(?!nuevo$)[^/]+$/.test(location.pathname);
  const { data: legajo } = useLegajoAlumno(params.id, enLegajoAlumno);

  const enPedirReembolso = /^\/(administrativo|subdirector|director)\/alumnos\/[^/]+\/reembolsos\/nuevo$/.test(location.pathname);
  const { data: legajoReembolso } = useLegajoAlumno(params.id, enPedirReembolso);

  const enLegajoPersonal = /^\/(administrativo|subdirector|director)\/personal\/[^/]+$/.test(location.pathname);
  const { data: legajoPersonal } = useLegajoPersonal(params.id, enLegajoPersonal);

  const enNuevoAviso = /^\/docente\/mis-comisiones\/[^/]+\/avisos\/nuevo$/.test(location.pathname);
  const enEditarAviso = /^\/docente\/mis-comisiones\/[^/]+\/avisos\/[^/]+\/editar$/.test(location.pathname);
  const enDetalleComision = /^\/docente\/mis-comisiones\/[^/]+$/.test(location.pathname) || enNuevoAviso || enEditarAviso;
  const esCursoSuelto = searchParams.get('type') === 'COURSE';
  const { data: comision } = useConfiguracionComision(enDetalleComision && !esCursoSuelto ? params.sectionId : undefined);
  const { data: dictadas } = useComisionesDictadas(enDetalleComision && esCursoSuelto);

  const enRevisarConfiguracion = /^\/director\/revisar-configuracion\/[^/]+$/.test(location.pathname);
  const { data: configRevisar } = useConfiguracionComisionStaff(enRevisarConfiguracion ? params.sectionId : undefined);

  const enNotaDeCredito = /^\/(administrativo|subdirector|director)\/facturacion\/cuotas\/[^/]+\/nota-de-credito$/.test(location.pathname);
  const billingInboxDetail = /^\/(director\/aprobaciones\/facturacion|(?:administrativo|subdirector)\/aprobaciones)\/(\d+)$/.exec(location.pathname);
  if (billingInboxDetail) {
    const rolBase = location.pathname.split('/')[1];
    const requestLabel = `Pedido N.º ${billingInboxDetail[2]}`;
    if (rolBase === 'director') {
      return [
        { label: 'Aprobaciones', to: '/director/aprobaciones' },
        { label: 'Operaciones de facturación', to: '/director/aprobaciones/facturacion' },
        { label: requestLabel },
      ];
    }
    return [{ label: 'Aprobaciones', to: `/${rolBase}/aprobaciones` }, { label: requestLabel }];
  }

  const exceptionDetail = /^\/(director|administrativo)\/(?:aprobaciones\/excepciones-por-reclamo|constancias\/excepciones)\/(\d+)$/.exec(location.pathname);
  if (exceptionDetail) {
    const label = `Pedido ${exceptionDetail[2]}`;
    if (exceptionDetail[1] === 'director') {
      return [
        { label: 'Aprobaciones', to: '/director/aprobaciones' },
        { label: 'Excepciones por reclamo', to: '/director/aprobaciones/excepciones-por-reclamo' },
        { label },
      ];
    }
    return [
      { label: 'Constancias', to: '/administrativo/constancias' },
      { label: 'Excepciones', to: '/administrativo/constancias' },
      { label },
    ];
  }

  if (/^\/(director|administrativo)\/preceptores$/.test(location.pathname)) {
    return [{ label: 'Académico' }, { label: 'Preceptores' }];
  }

  if (location.pathname === '/director/aprobaciones/excepciones-por-reclamo') {
    return [{ label: 'Aprobaciones', to: '/director/aprobaciones' }, { label: 'Excepciones por reclamo' }];
  }

  if (location.pathname === '/director/aprobaciones/facturacion') {
    return [{ label: 'Aprobaciones', to: '/director/aprobaciones' }, { label: 'Operaciones de facturación' }];
  }

  if (enNotaDeCredito) {
    const rolBase = location.pathname.split('/')[1];
    const alumno = searchParams.get('alumno');
    return [
      { label: 'Facturación', to: `/${rolBase}/facturacion${alumno ? `?alumno=${alumno}` : ''}` },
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
    const rolBase = location.pathname.split('/')[1];
    return [
      { label: 'Padrón de alumnos', to: `/${rolBase}/alumnos` },
      {
        label: legajoReembolso ? `${legajoReembolso.apellido}, ${legajoReembolso.nombre}` : <Skeleton className="h-4 w-24" />,
        to: `/${rolBase}/alumnos/${params.id}?view=financiero`,
      },
      { label: 'Pedir reembolso' },
    ];
  }

  if (enLegajoPersonal) {
    const rolBase = location.pathname.split('/')[1];
    const tabOrigen = searchParams.get('tab');
    const items = [{ label: 'Gestión de personal', to: `/${rolBase}/personal` }];
    if (tabOrigen === 'bajas') {
      items.push({ label: 'Bajas', to: `/${rolBase}/personal?tab=bajas` });
    }
    items.push({ label: legajoPersonal ? `${legajoPersonal.apellido}, ${legajoPersonal.nombre}` : <Skeleton className="h-4 w-24" /> });
    return items;
  }

  if (enLegajoAlumno) {
    const rolBase = location.pathname.split('/')[1];
    const tabOrigen = searchParams.get('tab');
    const items = [
      { label: 'Padrón de alumnos', to: `/${rolBase}/alumnos` },
    ];
    if (tabOrigen && ETIQUETA_TAB_PADRON[tabOrigen]) {
      items.push({ label: ETIQUETA_TAB_PADRON[tabOrigen], to: `/${rolBase}/alumnos?tab=${tabOrigen}` });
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
      { label: 'Mis comisiones', to: '/docente/mis-comisiones' },
      { label: seccion ? `${seccion.subjectName} · ${seccion.sectionName}` : <Skeleton className="h-4 w-24" /> },
    ];
    if (ETIQUETA_TAB_COMISION[tabComision]) {
      if (!esCursoSuelto) {
        items[1] = { ...items[1], to: `/docente/mis-comisiones/${params.sectionId}` };
      }
      const sufijo = esCursoSuelto ? '&type=COURSE' : '';
      items.push(
        enFormulario
          ? { label: 'Avisos', to: `/docente/mis-comisiones/${params.sectionId}?tab=avisos${sufijo}` }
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
      { label: 'Aprobaciones', to: '/director/aprobaciones' },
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

  return declaredTrail(location.pathname);
}
