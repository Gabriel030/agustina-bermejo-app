import { describe, expect, it } from 'vitest';
import { rolePrefix } from '@/lib/appPaths';
import { hasRealScreen, visibleMenuItems } from '@/routes/menuAccess';
import { buildDrawerEntries, buildNavModel, isPathWithin } from '@/routes/navModel';
import { effectiveMenuItems } from '@/test/effectiveMenuItems';
import { groupMenuItems, menuItemsFor } from '@/routes/roleMenu';
import { ROLE_CONFIG } from '@/routes/roleConfig';

const EXPECTED_TOP_ENTRIES = {
  alumno: [
    "link|/alumno/inicio|Inicio|/alumno/inicio",
    "group|studies|Mis estudios|/alumno/calendario,/alumno/mis-cursos,/alumno/mis-carreras,/alumno/mis-carreras?tab=mesas-de-examen,/alumno/mis-certificados",
    "link|/alumno/pagos|Pagos|/alumno/pagos",
    "catalog|catalog|Carreras y cursos disponibles|/catalogo",
    "link|/alumno/reuniones-informativas|Reuniones informativas|/alumno/reuniones-informativas",
  ],
  docente: [
    "link|/inicio|Inicio|/inicio",
    "link|/calendario|Calendario|/calendario",
    "link|/mis-comisiones|Mis comisiones|/mis-comisiones",
    "link|/tomar-asistencia|Tomar asistencia|/tomar-asistencia",
    "link|/mesas-de-examen|Mesas de examen (finales)|/mesas-de-examen",
  ],
  preceptor: [
    "link|/inicio|Inicio|/inicio",
    "link|/alumnos|Alumnos|/alumnos",
    "group|intake|Ingreso|wide|requests=/solicitudes-de-ingreso,/inscripciones/listas-de-espera,/inscripciones/bajas-de-curso,/reuniones-informativas;crm=/crm/mis-tareas,/crm/interesados,/crm/resumen,/crm/tablero,/crm/contactos,/crm/ofertas,/crm/presupuesto",
    "group|coursework|Cursada|/solicitudes-de-asistencia,/asistencia/en-riesgo,/mesas-de-examen",
    "group|offering|Oferta y calendario|/oferta-academica,/aulas,/periodos,/calendario",
  ],
  administrativo: [
    "link|/inicio|Inicio|/inicio",
    "group|people|Personas|wide|roster=/alumnos,/invitaciones;team=/personal,/preceptores;communication=/comunicaciones,/gestion-de-novedades",
    "group|intake|Ingreso|wide|requests=/solicitudes-de-ingreso,/inscripciones/listas-de-espera,/inscripciones/bajas-de-curso;crm=/crm/mis-tareas,/crm/interesados,/crm/resumen,/crm/tablero,/crm/contactos,/crm/ofertas,/crm/campanias,/crm/presupuesto,/crm/cobranza",
    "group|coursework|Cursada|wide|attendance=/solicitudes-de-asistencia,/asistencia/en-riesgo;exams=/mesas-de-examen,/cierres-de-comision;follow-up=/reportes,/analitica/retencion-por-cohorte",
    "group|billing|Cobranza|wide|collection=/facturacion,/emision-mensual,/recordatorios-de-pago,/medios-de-pago;pricing=/simulador-de-cuota,/precios,/descuentos;balance=/financiero",
    "group|offering|Oferta y calendario|wide|curriculum=/gestion-academica,/aulas;calendar=/periodos,/feriados,/calendario",
    "group|graduation|Títulos|wide|certificates=/constancias,/constancias-por-excepcion;graduations=/egresos-por-verificar,/egresos,/plantilla-de-certificados,/firmantes",
    "link|/aprobaciones|Aprobaciones|/aprobaciones",
  ],
  subdirector: [
    "link|/inicio|Inicio|/inicio",
    "group|people|Personas|wide|roster=/alumnos,/invitaciones;team=/personal;communication=/comunicaciones,/gestion-de-novedades",
    "group|intake|Ingreso|wide|requests=/solicitudes-de-ingreso,/inscripciones/listas-de-espera,/inscripciones/bajas-de-curso;crm=/crm/mis-tareas,/crm/interesados,/crm/resumen,/crm/tablero,/crm/contactos,/crm/ofertas,/crm/campanias,/crm/presupuesto,/crm/cobranza",
    "group|coursework|Cursada|wide|attendance=/solicitudes-de-asistencia,/asistencia/en-riesgo;exams=/mesas-de-examen,/cierres-de-comision;follow-up=/reportes,/analitica/retencion-por-cohorte,/analitica/riesgo-combinado",
    "group|billing|Cobranza|wide|collection=/facturacion,/emision-mensual,/recordatorios-de-pago,/medios-de-pago;pricing=/simulador-de-cuota,/precios,/descuentos;balance=/financiero",
    "group|offering|Oferta y calendario|wide|curriculum=/gestion-academica,/aulas,/reglas-de-aprobacion;calendar=/periodos,/feriados,/calendario",
    "group|graduation|Títulos|wide|certificates=/constancias;graduations=/egresos-por-verificar,/egresos,/plantilla-de-certificados,/firmantes",
    "link|/aprobaciones|Aprobaciones|/aprobaciones",
    "link|/permisos|Roles y permisos|/permisos",
  ],
  director: [
    "link|/inicio|Inicio|/inicio",
    "group|people|Personas|wide|roster=/alumnos,/invitaciones,/importacion-inicial;team=/personal,/preceptores;communication=/comunicaciones,/gestion-de-novedades",
    "group|intake|Ingreso|wide|requests=/inscripciones/listas-de-espera,/inscripciones/bajas-de-curso,/reuniones-informativas;crm=/crm/mis-tareas,/crm/interesados,/crm/resumen,/crm/tablero,/crm/contactos,/crm/ofertas,/crm/campanias,/crm/presupuesto,/crm/cobranza",
    "group|coursework|Cursada|wide|attendance=/solicitudes-de-asistencia,/asistencia/en-riesgo;exams=/mesas-de-examen,/cierres-de-comision;follow-up=/analitica/retencion-por-cohorte,/analitica/riesgo-combinado,/reportes",
    "group|billing|Cobranza|wide|collection=/facturacion,/emision-mensual,/recordatorios-de-pago,/bloqueo-por-deuda,/medios-de-pago;pricing=/simulador-de-cuota,/precios,/descuentos,/terminos-del-pago-anual;balance=/financiero",
    "group|offering|Oferta y calendario|wide|curriculum=/oferta-academica,/gestion-academica,/aulas,/esquemas-evaluacion,/reglas-de-aprobacion;calendar=/periodos,/feriados,/turnos,/calendario",
    "group|graduation|Títulos|wide|certificates=/constancias,/constancias-por-excepcion;graduations=/egresos,/plantilla-de-certificados,/firmantes",
    "group|institute|Instituto|wide|settings=/ajustes-del-instituto,/whatsapp,/configuracion-de-asistencia,/permisos;security=/backups,/auditoria",
    "link|/aprobaciones|Aprobaciones|/aprobaciones",
  ],
  platform_admin: [
    "link|/platform_admin/institutos|Institutos|/platform_admin/institutos",
    "link|/platform_admin/modulos|Módulos|/platform_admin/modulos",
    "link|/platform_admin/feedback|Feedback|/platform_admin/feedback",
    "link|/platform_admin/auditoria|Auditoría|/platform_admin/auditoria",
    "link|/platform_admin/backups|Backups|/platform_admin/backups",
  ],
};

const EXPECTED_DRAWER_ENTRIES = {
  alumno: [
    "link|/alumno/inicio|Inicio",
    "group|studies|Mis estudios{link|/alumno/calendario|Calendario;link|/alumno/mis-cursos|Mis comisiones y notas;link|/alumno/mis-carreras|Mis carreras y notas;link|/alumno/mis-carreras?tab=mesas-de-examen|Mesas de examen (finales);link|/alumno/mis-certificados|Mis certificados}",
    "link|/alumno/pagos|Pagos",
    "link|/catalogo|Carreras y cursos disponibles",
    "link|/alumno/reuniones-informativas|Reuniones informativas",
  ],
  docente: [
    "link|/inicio|Inicio",
    "link|/calendario|Calendario",
    "link|/mis-comisiones|Mis comisiones",
    "link|/tomar-asistencia|Tomar asistencia",
    "link|/mesas-de-examen|Mesas de examen (finales)",
  ],
  preceptor: [
    "link|/inicio|Inicio",
    "link|/alumnos|Alumnos",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/solicitudes-de-ingreso|Solicitudes de ingreso;link|/inscripciones/listas-de-espera|Listas de espera;link|/inscripciones/bajas-de-curso|Bajas de curso;link|/reuniones-informativas|Reuniones informativas};group|intake/crm|Interesados (CRM)|count{link|/crm/mis-tareas|Mis tareas;link|/crm/interesados|Interesados;link|/crm/resumen|Resumen;link|/crm/tablero|Tablero;link|/crm/contactos|Contactos;link|/crm/ofertas|Ofertas;link|/crm/presupuesto|Presupuesto de descuentos}}",
    "group|coursework|Cursada{link|/solicitudes-de-asistencia|Solicitudes de asistencia;link|/asistencia/en-riesgo|Alumnos en riesgo;link|/mesas-de-examen|Mesas de examen (finales)}",
    "group|offering|Oferta y calendario{link|/oferta-academica|Ciclos y comisiones;link|/aulas|Aulas;link|/periodos|Períodos;link|/calendario|Calendario}",
  ],
  administrativo: [
    "link|/inicio|Inicio",
    "group|people|Personas{group|people/roster|Padrón|count{link|/alumnos|Alumnos;link|/invitaciones|Invitaciones para activar la cuenta};group|people/team|Equipo|count{link|/personal|Personal;link|/preceptores|Cobertura de preceptores};group|people/communication|Comunicación|count{link|/comunicaciones|Comunicaciones;link|/gestion-de-novedades|Novedades para alumnos}}",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/solicitudes-de-ingreso|Solicitudes de ingreso;link|/inscripciones/listas-de-espera|Listas de espera;link|/inscripciones/bajas-de-curso|Bajas de curso};group|intake/crm|Interesados (CRM)|count{link|/crm/mis-tareas|Mis tareas;link|/crm/interesados|Interesados;link|/crm/resumen|Resumen;link|/crm/tablero|Tablero;link|/crm/contactos|Contactos;link|/crm/ofertas|Ofertas;link|/crm/campanias|Campañas;link|/crm/presupuesto|Presupuesto de descuentos;link|/crm/cobranza|Cobranza}}",
    "group|coursework|Cursada{group|coursework/attendance|Asistencia|count{link|/solicitudes-de-asistencia|Solicitudes de asistencia;link|/asistencia/en-riesgo|Alumnos en riesgo};group|coursework/exams|Exámenes y cierres|count{link|/mesas-de-examen|Mesas de examen (finales);link|/cierres-de-comision|Cierres de comisión};group|coursework/follow-up|Seguimiento|count{link|/reportes|Reportes;link|/analitica/retencion-por-cohorte|Retención por cohorte}}",
    "group|billing|Cobranza{group|billing/collection|Cobrar|count{link|/facturacion|Estados de cuenta;link|/emision-mensual|Emisión mensual;link|/recordatorios-de-pago|Recordatorios de pago;link|/medios-de-pago|Medios de pago};group|billing/pricing|Precios y descuentos|count{link|/simulador-de-cuota|Simulador de cuota;link|/precios|Precios;link|/descuentos|Descuentos};group|billing/balance|Balance|count{link|/financiero|Balance financiero}}",
    "group|offering|Oferta y calendario{group|offering/curriculum|Qué se dicta|count{link|/gestion-academica|Carreras y materias;link|/aulas|Aulas};group|offering/calendar|Calendario|count{link|/periodos|Períodos;link|/feriados|Feriados;link|/calendario|Calendario}}",
    "group|graduation|Títulos{group|graduation/certificates|Constancias|count{link|/constancias|Constancias;link|/constancias-por-excepcion|Constancia por excepción de deuda};group|graduation/graduations|Egresos|count{link|/egresos-por-verificar|Egresos por verificar;link|/egresos|Egresos;link|/plantilla-de-certificados|Plantilla de certificados;link|/firmantes|Firmantes}}",
    "link|/aprobaciones|Aprobaciones",
  ],
  subdirector: [
    "link|/inicio|Inicio",
    "group|people|Personas{group|people/roster|Padrón|count{link|/alumnos|Alumnos;link|/invitaciones|Invitaciones para activar la cuenta};group|people/team|Equipo|count{link|/personal|Personal};group|people/communication|Comunicación|count{link|/comunicaciones|Comunicaciones;link|/gestion-de-novedades|Novedades para alumnos}}",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/solicitudes-de-ingreso|Solicitudes de ingreso;link|/inscripciones/listas-de-espera|Listas de espera;link|/inscripciones/bajas-de-curso|Bajas de curso};group|intake/crm|Interesados (CRM)|count{link|/crm/mis-tareas|Mis tareas;link|/crm/interesados|Interesados;link|/crm/resumen|Resumen;link|/crm/tablero|Tablero;link|/crm/contactos|Contactos;link|/crm/ofertas|Ofertas;link|/crm/campanias|Campañas;link|/crm/presupuesto|Presupuesto de descuentos;link|/crm/cobranza|Cobranza}}",
    "group|coursework|Cursada{group|coursework/attendance|Asistencia|count{link|/solicitudes-de-asistencia|Solicitudes de asistencia;link|/asistencia/en-riesgo|Alumnos en riesgo};group|coursework/exams|Exámenes y cierres|count{link|/mesas-de-examen|Mesas de examen (finales);link|/cierres-de-comision|Cierres de comisión};group|coursework/follow-up|Seguimiento|count{link|/reportes|Reportes;link|/analitica/retencion-por-cohorte|Retención por cohorte;link|/analitica/riesgo-combinado|Riesgo combinado}}",
    "group|billing|Cobranza{group|billing/collection|Cobrar|count{link|/facturacion|Estados de cuenta;link|/emision-mensual|Emisión mensual;link|/recordatorios-de-pago|Recordatorios de pago;link|/medios-de-pago|Medios de pago};group|billing/pricing|Precios y descuentos|count{link|/simulador-de-cuota|Simulador de cuota;link|/precios|Precios;link|/descuentos|Descuentos};group|billing/balance|Balance|count{link|/financiero|Balance financiero}}",
    "group|offering|Oferta y calendario{group|offering/curriculum|Qué se dicta|count{link|/gestion-academica|Carreras y materias;link|/aulas|Aulas;link|/reglas-de-aprobacion|Reglas de aprobación};group|offering/calendar|Calendario|count{link|/periodos|Períodos;link|/feriados|Feriados;link|/calendario|Calendario}}",
    "group|graduation|Títulos{group|graduation/certificates|Constancias|count{link|/constancias|Constancias};group|graduation/graduations|Egresos|count{link|/egresos-por-verificar|Egresos por verificar;link|/egresos|Egresos;link|/plantilla-de-certificados|Plantilla de certificados;link|/firmantes|Firmantes}}",
    "link|/aprobaciones|Aprobaciones",
    "link|/permisos|Roles y permisos",
  ],
  director: [
    "link|/inicio|Inicio",
    "group|people|Personas{group|people/roster|Padrón|count{link|/alumnos|Alumnos;link|/invitaciones|Invitaciones para activar la cuenta;link|/importacion-inicial|Importar alumnos};group|people/team|Equipo|count{link|/personal|Personal;link|/preceptores|Cobertura de preceptores};group|people/communication|Comunicación|count{link|/comunicaciones|Comunicaciones;link|/gestion-de-novedades|Novedades para alumnos}}",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/inscripciones/listas-de-espera|Listas de espera;link|/inscripciones/bajas-de-curso|Bajas de curso;link|/reuniones-informativas|Reuniones informativas};group|intake/crm|Interesados (CRM)|count{link|/crm/mis-tareas|Mis tareas;link|/crm/interesados|Interesados;link|/crm/resumen|Resumen;link|/crm/tablero|Tablero;link|/crm/contactos|Contactos;link|/crm/ofertas|Ofertas;link|/crm/campanias|Campañas;link|/crm/presupuesto|Presupuesto de descuentos;link|/crm/cobranza|Cobranza}}",
    "group|coursework|Cursada{group|coursework/attendance|Asistencia|count{link|/solicitudes-de-asistencia|Solicitudes de asistencia;link|/asistencia/en-riesgo|Alumnos en riesgo};group|coursework/exams|Exámenes y cierres|count{link|/mesas-de-examen|Mesas de examen (finales);link|/cierres-de-comision|Cierres de comisión};group|coursework/follow-up|Seguimiento|count{link|/analitica/retencion-por-cohorte|Retención por cohorte;link|/analitica/riesgo-combinado|Riesgo combinado;link|/reportes|Reportes}}",
    "group|billing|Cobranza{group|billing/collection|Cobrar|count{link|/facturacion|Estados de cuenta;link|/emision-mensual|Emisión mensual;link|/recordatorios-de-pago|Recordatorios de pago;link|/bloqueo-por-deuda|Bloqueo por deuda;link|/medios-de-pago|Medios de pago};group|billing/pricing|Precios y descuentos|count{link|/simulador-de-cuota|Simulador de cuota;link|/precios|Precios;link|/descuentos|Descuentos;link|/terminos-del-pago-anual|Términos del pago anual};group|billing/balance|Balance|count{link|/financiero|Balance financiero}}",
    "group|offering|Oferta y calendario{group|offering/curriculum|Qué se dicta|count{link|/oferta-academica|Ciclos y comisiones;link|/gestion-academica|Carreras y materias;link|/aulas|Aulas;link|/esquemas-evaluacion|Esquemas de evaluación;link|/reglas-de-aprobacion|Reglas de aprobación};group|offering/calendar|Calendario|count{link|/periodos|Períodos;link|/feriados|Feriados;link|/turnos|Turnos de cursada;link|/calendario|Calendario}}",
    "group|graduation|Títulos{group|graduation/certificates|Constancias|count{link|/constancias|Constancias;link|/constancias-por-excepcion|Constancia por excepción de deuda};group|graduation/graduations|Egresos|count{link|/egresos|Egresos;link|/plantilla-de-certificados|Plantilla de certificados;link|/firmantes|Firmantes}}",
    "group|institute|Instituto{group|institute/settings|Ajustes|count{link|/ajustes-del-instituto|Ajustes del instituto;link|/whatsapp|WhatsApp;link|/configuracion-de-asistencia|Configuración de asistencia;link|/permisos|Roles y permisos};group|institute/security|Seguridad y datos|count{link|/backups|Backups;link|/auditoria|Auditoría}}",
    "link|/aprobaciones|Aprobaciones",
  ],
  platform_admin: [
    "link|/platform_admin/institutos|Institutos",
    "link|/platform_admin/modulos|Módulos",
    "link|/platform_admin/feedback|Feedback",
    "link|/platform_admin/auditoria|Auditoría",
    "link|/platform_admin/backups|Backups",
  ],
};

function visibleItemsOf(role) {
  return role === 'preceptor' ? effectiveMenuItems(role) : visibleMenuItems(role, menuItemsFor(role));
}

function describeTopEntry(entry) {
  const base = `${entry.type}|${entry.id}|${entry.label ?? entry.item.label}`;
  if (entry.sections) {
    return `${base}|wide|${entry.sections.map((section) => `${section.id}=${section.items.map((item) => item.to).join(',')}`).join(';')}`;
  }
  return `${base}|${entry.item ? entry.item.to : entry.items.map((item) => item.to).join(',')}`;
}

function describeDrawerEntry(entry) {
  if (entry.type === 'link') return `link|${entry.id}|${entry.item.label}`;
  const count = entry.showCount ? '|count' : '';
  return `group|${entry.id}|${entry.label}${count}{${entry.children.map(describeDrawerEntry).join(';')}}`;
}

const roles = Object.keys(ROLE_CONFIG);

describe.each(roles)('buildNavModel for %s', (role) => {
  const items = visibleItemsOf(role);
  const model = buildNavModel(role, items);

  it('keeps only items with a real screen', () => {
    model.items.forEach((item) => {
      const slug = item.to.startsWith(`${rolePrefix(role)}/`) ? item.to.slice(rolePrefix(role).length + 1).split('?')[0] : null;
      if (slug !== null) expect(hasRealScreen(role, slug)).toBe(true);
    });
  });

  it('has no empty groups', () => {
    (model.groups ?? []).forEach((group) => expect(group.items.length).toBeGreaterThan(0));
  });

  it('exposes the same groups as groupMenuItems', () => {
    expect(model.groups).toEqual(groupMenuItems(role, items));
    expect(model.items).toBe(items);
  });

  it('keeps the top bar structure', () => {
    expect(model.entries.map(describeTopEntry)).toEqual(EXPECTED_TOP_ENTRIES[role]);
  });

  it('keeps the drawer structure', () => {
    expect(buildDrawerEntries(model.items, model.groups).map(describeDrawerEntry)).toEqual(EXPECTED_DRAWER_ENTRIES[role]);
  });

  it('tags every top bar entry with a kind', () => {
    model.entries.forEach((entry) => expect(['link', 'menu', 'panel']).toContain(entry.kind));
  });
});

describe('buildNavModel kinds', () => {
  it('marks the catalog as panel and grouped menus as menu for alumno', () => {
    const kinds = buildNavModel('alumno', visibleItemsOf('alumno')).entries.map((entry) => `${entry.id}:${entry.kind}`);
    expect(kinds).toEqual(['/alumno/inicio:link', 'studies:menu', '/alumno/pagos:link', 'catalog:panel', '/alumno/reuniones-informativas:link']);
  });

  it('returns only links and null groups for roles without groups', () => {
    const model = buildNavModel('docente', visibleItemsOf('docente'));
    expect(model.groups).toBeNull();
    expect(model.entries.every((entry) => entry.kind === 'link')).toBe(true);
  });
});

describe('isPathWithin', () => {
  it('matches the exact path', () => {
    expect(isPathWithin('/alumnos', '/alumnos')).toBe(true);
  });

  it('matches nested paths', () => {
    expect(isPathWithin('/alumnos', '/alumnos/42/detalle')).toBe(true);
  });

  it('does not match a sibling that only shares a prefix', () => {
    expect(isPathWithin('/alumnos', '/alumnos-baja')).toBe(false);
  });

  it('does not match a parent of the link', () => {
    expect(isPathWithin('/alumnos', '/director')).toBe(false);
  });

  it('matches a path with a trailing slash', () => {
    expect(isPathWithin('/alumnos', '/alumnos/')).toBe(true);
  });
});
