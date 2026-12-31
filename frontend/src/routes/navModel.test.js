import { describe, expect, it } from 'vitest';
import { hasRealScreen, visibleMenuItems } from '@/routes/menuAccess';
import { buildDrawerEntries, buildNavModel, isPathWithin } from '@/routes/navModel';
import { ROLE_MENU, groupMenuItems, menuItemsFor } from '@/routes/roleMenu';

const EXPECTED_TOP_ENTRIES = {
  alumno: [
    "link|/alumno/inicio|Inicio|/alumno/inicio",
    "group|studies|Mis estudios|/alumno/calendario,/alumno/mis-cursos,/alumno/mis-carreras,/alumno/mis-carreras?tab=mesas-de-examen,/alumno/mis-certificados",
    "link|/alumno/pagos|Pagos|/alumno/pagos",
    "catalog|catalog|Carreras y cursos disponibles|/catalogo",
    "link|/alumno/reuniones-informativas|Reuniones informativas|/alumno/reuniones-informativas",
  ],
  docente: [
    "link|/docente/inicio|Inicio|/docente/inicio",
    "link|/docente/calendario|Calendario|/docente/calendario",
    "link|/docente/mis-comisiones|Mis comisiones|/docente/mis-comisiones",
    "link|/docente/tomar-asistencia|Tomar asistencia|/docente/tomar-asistencia",
    "link|/docente/mesas-de-examen|Mesas de examen (finales)|/docente/mesas-de-examen",
  ],
  preceptor: [
    "link|/preceptor/inicio|Inicio|/preceptor/inicio",
    "link|/preceptor/alumnos|Alumnos|/preceptor/alumnos",
    "group|intake|Ingreso|wide|requests=/preceptor/solicitudes-de-ingreso,/preceptor/inscripciones/listas-de-espera,/preceptor/inscripciones/bajas-de-curso,/preceptor/reuniones-informativas;crm=/preceptor/crm/mis-tareas,/preceptor/crm/interesados,/preceptor/crm/resumen,/preceptor/crm/tablero,/preceptor/crm/contactos,/preceptor/crm/ofertas,/preceptor/crm/presupuesto",
    "group|coursework|Cursada|/preceptor/solicitudes-de-asistencia,/preceptor/asistencia/en-riesgo,/preceptor/mesas-de-examen",
    "group|offering|Oferta y calendario|/preceptor/oferta-academica,/preceptor/aulas,/preceptor/periodos,/preceptor/calendario",
  ],
  administrativo: [
    "link|/administrativo/inicio|Inicio|/administrativo/inicio",
    "group|people|Personas|wide|roster=/administrativo/alumnos,/administrativo/invitaciones;team=/administrativo/personal,/administrativo/preceptores;communication=/administrativo/comunicaciones,/administrativo/novedades",
    "group|intake|Ingreso|wide|requests=/administrativo/solicitudes-de-ingreso,/administrativo/inscripciones/listas-de-espera,/administrativo/inscripciones/bajas-de-curso;crm=/administrativo/crm/mis-tareas,/administrativo/crm/interesados,/administrativo/crm/resumen,/administrativo/crm/tablero,/administrativo/crm/contactos,/administrativo/crm/ofertas,/administrativo/crm/campanias,/administrativo/crm/presupuesto,/administrativo/crm/cobranza",
    "group|coursework|Cursada|wide|attendance=/administrativo/solicitudes-de-asistencia,/administrativo/asistencia/en-riesgo;exams=/administrativo/mesas-de-examen,/administrativo/cierres-de-comision;follow-up=/administrativo/reportes,/administrativo/analitica/retencion-por-cohorte",
    "group|billing|Cobranza|wide|collection=/administrativo/facturacion,/administrativo/emision-mensual,/administrativo/recordatorios-de-pago,/administrativo/medios-de-pago;pricing=/administrativo/simulador-de-cuota,/administrativo/precios,/administrativo/descuentos;balance=/administrativo/financiero",
    "group|offering|Oferta y calendario|wide|curriculum=/administrativo/gestion-academica,/administrativo/aulas;calendar=/administrativo/periodos,/administrativo/feriados,/administrativo/calendario",
    "group|graduation|Títulos|wide|certificates=/administrativo/constancias,/administrativo/constancias-por-excepcion;graduations=/administrativo/egresos-por-verificar,/administrativo/egresos,/administrativo/plantilla-de-certificados,/administrativo/firmantes",
    "link|/administrativo/aprobaciones|Aprobaciones|/administrativo/aprobaciones",
  ],
  subdirector: [
    "link|/subdirector/inicio|Inicio|/subdirector/inicio",
    "group|people|Personas|wide|roster=/subdirector/alumnos,/subdirector/invitaciones;team=/subdirector/personal;communication=/subdirector/comunicaciones,/subdirector/novedades",
    "group|intake|Ingreso|wide|requests=/subdirector/solicitudes-de-ingreso,/subdirector/inscripciones/listas-de-espera,/subdirector/inscripciones/bajas-de-curso;crm=/subdirector/crm/mis-tareas,/subdirector/crm/interesados,/subdirector/crm/resumen,/subdirector/crm/tablero,/subdirector/crm/contactos,/subdirector/crm/ofertas,/subdirector/crm/campanias,/subdirector/crm/presupuesto,/subdirector/crm/cobranza",
    "group|coursework|Cursada|wide|attendance=/subdirector/solicitudes-de-asistencia,/subdirector/asistencia/en-riesgo;exams=/subdirector/mesas-de-examen,/subdirector/cierres-de-comision;follow-up=/subdirector/reportes,/subdirector/analitica/retencion-por-cohorte,/subdirector/analitica/riesgo-combinado",
    "group|billing|Cobranza|wide|collection=/subdirector/facturacion,/subdirector/emision-mensual,/subdirector/recordatorios-de-pago,/subdirector/medios-de-pago;pricing=/subdirector/simulador-de-cuota,/subdirector/precios,/subdirector/descuentos;balance=/subdirector/financiero",
    "group|offering|Oferta y calendario|wide|curriculum=/subdirector/gestion-academica,/subdirector/aulas,/subdirector/reglas-de-aprobacion;calendar=/subdirector/periodos,/subdirector/feriados,/subdirector/calendario",
    "group|graduation|Títulos|wide|certificates=/subdirector/constancias;graduations=/subdirector/egresos-por-verificar,/subdirector/egresos,/subdirector/plantilla-de-certificados,/subdirector/firmantes",
    "link|/subdirector/aprobaciones|Aprobaciones|/subdirector/aprobaciones",
    "link|/subdirector/permisos|Roles y permisos|/subdirector/permisos",
  ],
  director: [
    "link|/director/inicio|Inicio|/director/inicio",
    "group|people|Personas|wide|roster=/director/alumnos,/director/invitaciones,/director/importacion-inicial;team=/director/personal,/director/preceptores;communication=/director/comunicaciones,/director/novedades",
    "group|intake|Ingreso|wide|requests=/director/inscripciones/listas-de-espera,/director/inscripciones/bajas-de-curso,/director/reuniones-informativas;crm=/director/crm/mis-tareas,/director/crm/interesados,/director/crm/resumen,/director/crm/tablero,/director/crm/contactos,/director/crm/ofertas,/director/crm/campanias,/director/crm/presupuesto,/director/crm/cobranza",
    "group|coursework|Cursada|wide|attendance=/director/solicitudes-de-asistencia,/director/asistencia/en-riesgo;exams=/director/mesas-de-examen,/director/cierres-de-comision;follow-up=/director/analitica/retencion-por-cohorte,/director/analitica/riesgo-combinado,/director/reportes",
    "group|billing|Cobranza|wide|collection=/director/facturacion,/director/emision-mensual,/director/recordatorios-de-pago,/director/bloqueo-por-deuda,/director/medios-de-pago;pricing=/director/simulador-de-cuota,/director/precios,/director/descuentos,/director/terminos-del-pago-anual;balance=/director/financiero",
    "group|offering|Oferta y calendario|wide|curriculum=/director/oferta-academica,/director/gestion-academica,/director/aulas,/director/esquemas-evaluacion,/director/reglas-de-aprobacion;calendar=/director/periodos,/director/feriados,/director/turnos,/director/calendario",
    "group|graduation|Títulos|wide|certificates=/director/constancias,/director/constancias-por-excepcion;graduations=/director/egresos,/director/plantilla-de-certificados,/director/firmantes",
    "group|institute|Instituto|wide|settings=/director/ajustes-del-instituto,/director/whatsapp,/director/configuracion-de-asistencia,/director/permisos;security=/director/backups,/director/auditoria",
    "link|/director/aprobaciones|Aprobaciones|/director/aprobaciones",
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
    "link|/docente/inicio|Inicio",
    "link|/docente/calendario|Calendario",
    "link|/docente/mis-comisiones|Mis comisiones",
    "link|/docente/tomar-asistencia|Tomar asistencia",
    "link|/docente/mesas-de-examen|Mesas de examen (finales)",
  ],
  preceptor: [
    "link|/preceptor/inicio|Inicio",
    "link|/preceptor/alumnos|Alumnos",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/preceptor/solicitudes-de-ingreso|Solicitudes de ingreso;link|/preceptor/inscripciones/listas-de-espera|Listas de espera;link|/preceptor/inscripciones/bajas-de-curso|Bajas de curso;link|/preceptor/reuniones-informativas|Reuniones informativas};group|intake/crm|Interesados (CRM)|count{link|/preceptor/crm/mis-tareas|Mis tareas;link|/preceptor/crm/interesados|Interesados;link|/preceptor/crm/resumen|Resumen;link|/preceptor/crm/tablero|Tablero;link|/preceptor/crm/contactos|Contactos;link|/preceptor/crm/ofertas|Ofertas;link|/preceptor/crm/presupuesto|Presupuesto de descuentos}}",
    "group|coursework|Cursada{link|/preceptor/solicitudes-de-asistencia|Solicitudes de asistencia;link|/preceptor/asistencia/en-riesgo|Alumnos en riesgo;link|/preceptor/mesas-de-examen|Mesas de examen (finales)}",
    "group|offering|Oferta y calendario{link|/preceptor/oferta-academica|Ciclos y comisiones;link|/preceptor/aulas|Aulas;link|/preceptor/periodos|Períodos;link|/preceptor/calendario|Calendario}",
  ],
  administrativo: [
    "link|/administrativo/inicio|Inicio",
    "group|people|Personas{group|people/roster|Padrón|count{link|/administrativo/alumnos|Alumnos;link|/administrativo/invitaciones|Invitaciones para activar la cuenta};group|people/team|Equipo|count{link|/administrativo/personal|Personal;link|/administrativo/preceptores|Cobertura de preceptores};group|people/communication|Comunicación|count{link|/administrativo/comunicaciones|Comunicaciones;link|/administrativo/novedades|Novedades para alumnos}}",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/administrativo/solicitudes-de-ingreso|Solicitudes de ingreso;link|/administrativo/inscripciones/listas-de-espera|Listas de espera;link|/administrativo/inscripciones/bajas-de-curso|Bajas de curso};group|intake/crm|Interesados (CRM)|count{link|/administrativo/crm/mis-tareas|Mis tareas;link|/administrativo/crm/interesados|Interesados;link|/administrativo/crm/resumen|Resumen;link|/administrativo/crm/tablero|Tablero;link|/administrativo/crm/contactos|Contactos;link|/administrativo/crm/ofertas|Ofertas;link|/administrativo/crm/campanias|Campañas;link|/administrativo/crm/presupuesto|Presupuesto de descuentos;link|/administrativo/crm/cobranza|Cobranza}}",
    "group|coursework|Cursada{group|coursework/attendance|Asistencia|count{link|/administrativo/solicitudes-de-asistencia|Solicitudes de asistencia;link|/administrativo/asistencia/en-riesgo|Alumnos en riesgo};group|coursework/exams|Exámenes y cierres|count{link|/administrativo/mesas-de-examen|Mesas de examen (finales);link|/administrativo/cierres-de-comision|Cierres de comisión};group|coursework/follow-up|Seguimiento|count{link|/administrativo/reportes|Reportes;link|/administrativo/analitica/retencion-por-cohorte|Retención por cohorte}}",
    "group|billing|Cobranza{group|billing/collection|Cobrar|count{link|/administrativo/facturacion|Estados de cuenta;link|/administrativo/emision-mensual|Emisión mensual;link|/administrativo/recordatorios-de-pago|Recordatorios de pago;link|/administrativo/medios-de-pago|Medios de pago};group|billing/pricing|Precios y descuentos|count{link|/administrativo/simulador-de-cuota|Simulador de cuota;link|/administrativo/precios|Precios;link|/administrativo/descuentos|Descuentos};group|billing/balance|Balance|count{link|/administrativo/financiero|Balance financiero}}",
    "group|offering|Oferta y calendario{group|offering/curriculum|Qué se dicta|count{link|/administrativo/gestion-academica|Carreras y materias;link|/administrativo/aulas|Aulas};group|offering/calendar|Calendario|count{link|/administrativo/periodos|Períodos;link|/administrativo/feriados|Feriados;link|/administrativo/calendario|Calendario}}",
    "group|graduation|Títulos{group|graduation/certificates|Constancias|count{link|/administrativo/constancias|Constancias;link|/administrativo/constancias-por-excepcion|Constancia por excepción de deuda};group|graduation/graduations|Egresos|count{link|/administrativo/egresos-por-verificar|Egresos por verificar;link|/administrativo/egresos|Egresos;link|/administrativo/plantilla-de-certificados|Plantilla de certificados;link|/administrativo/firmantes|Firmantes}}",
    "link|/administrativo/aprobaciones|Aprobaciones",
  ],
  subdirector: [
    "link|/subdirector/inicio|Inicio",
    "group|people|Personas{group|people/roster|Padrón|count{link|/subdirector/alumnos|Alumnos;link|/subdirector/invitaciones|Invitaciones para activar la cuenta};group|people/team|Equipo|count{link|/subdirector/personal|Personal};group|people/communication|Comunicación|count{link|/subdirector/comunicaciones|Comunicaciones;link|/subdirector/novedades|Novedades para alumnos}}",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/subdirector/solicitudes-de-ingreso|Solicitudes de ingreso;link|/subdirector/inscripciones/listas-de-espera|Listas de espera;link|/subdirector/inscripciones/bajas-de-curso|Bajas de curso};group|intake/crm|Interesados (CRM)|count{link|/subdirector/crm/mis-tareas|Mis tareas;link|/subdirector/crm/interesados|Interesados;link|/subdirector/crm/resumen|Resumen;link|/subdirector/crm/tablero|Tablero;link|/subdirector/crm/contactos|Contactos;link|/subdirector/crm/ofertas|Ofertas;link|/subdirector/crm/campanias|Campañas;link|/subdirector/crm/presupuesto|Presupuesto de descuentos;link|/subdirector/crm/cobranza|Cobranza}}",
    "group|coursework|Cursada{group|coursework/attendance|Asistencia|count{link|/subdirector/solicitudes-de-asistencia|Solicitudes de asistencia;link|/subdirector/asistencia/en-riesgo|Alumnos en riesgo};group|coursework/exams|Exámenes y cierres|count{link|/subdirector/mesas-de-examen|Mesas de examen (finales);link|/subdirector/cierres-de-comision|Cierres de comisión};group|coursework/follow-up|Seguimiento|count{link|/subdirector/reportes|Reportes;link|/subdirector/analitica/retencion-por-cohorte|Retención por cohorte;link|/subdirector/analitica/riesgo-combinado|Riesgo combinado}}",
    "group|billing|Cobranza{group|billing/collection|Cobrar|count{link|/subdirector/facturacion|Estados de cuenta;link|/subdirector/emision-mensual|Emisión mensual;link|/subdirector/recordatorios-de-pago|Recordatorios de pago;link|/subdirector/medios-de-pago|Medios de pago};group|billing/pricing|Precios y descuentos|count{link|/subdirector/simulador-de-cuota|Simulador de cuota;link|/subdirector/precios|Precios;link|/subdirector/descuentos|Descuentos};group|billing/balance|Balance|count{link|/subdirector/financiero|Balance financiero}}",
    "group|offering|Oferta y calendario{group|offering/curriculum|Qué se dicta|count{link|/subdirector/gestion-academica|Carreras y materias;link|/subdirector/aulas|Aulas;link|/subdirector/reglas-de-aprobacion|Reglas de aprobación};group|offering/calendar|Calendario|count{link|/subdirector/periodos|Períodos;link|/subdirector/feriados|Feriados;link|/subdirector/calendario|Calendario}}",
    "group|graduation|Títulos{group|graduation/certificates|Constancias|count{link|/subdirector/constancias|Constancias};group|graduation/graduations|Egresos|count{link|/subdirector/egresos-por-verificar|Egresos por verificar;link|/subdirector/egresos|Egresos;link|/subdirector/plantilla-de-certificados|Plantilla de certificados;link|/subdirector/firmantes|Firmantes}}",
    "link|/subdirector/aprobaciones|Aprobaciones",
    "link|/subdirector/permisos|Roles y permisos",
  ],
  director: [
    "link|/director/inicio|Inicio",
    "group|people|Personas{group|people/roster|Padrón|count{link|/director/alumnos|Alumnos;link|/director/invitaciones|Invitaciones para activar la cuenta;link|/director/importacion-inicial|Importar alumnos};group|people/team|Equipo|count{link|/director/personal|Personal;link|/director/preceptores|Cobertura de preceptores};group|people/communication|Comunicación|count{link|/director/comunicaciones|Comunicaciones;link|/director/novedades|Novedades para alumnos}}",
    "group|intake|Ingreso{group|intake/requests|Solicitudes y espera|count{link|/director/inscripciones/listas-de-espera|Listas de espera;link|/director/inscripciones/bajas-de-curso|Bajas de curso;link|/director/reuniones-informativas|Reuniones informativas};group|intake/crm|Interesados (CRM)|count{link|/director/crm/mis-tareas|Mis tareas;link|/director/crm/interesados|Interesados;link|/director/crm/resumen|Resumen;link|/director/crm/tablero|Tablero;link|/director/crm/contactos|Contactos;link|/director/crm/ofertas|Ofertas;link|/director/crm/campanias|Campañas;link|/director/crm/presupuesto|Presupuesto de descuentos;link|/director/crm/cobranza|Cobranza}}",
    "group|coursework|Cursada{group|coursework/attendance|Asistencia|count{link|/director/solicitudes-de-asistencia|Solicitudes de asistencia;link|/director/asistencia/en-riesgo|Alumnos en riesgo};group|coursework/exams|Exámenes y cierres|count{link|/director/mesas-de-examen|Mesas de examen (finales);link|/director/cierres-de-comision|Cierres de comisión};group|coursework/follow-up|Seguimiento|count{link|/director/analitica/retencion-por-cohorte|Retención por cohorte;link|/director/analitica/riesgo-combinado|Riesgo combinado;link|/director/reportes|Reportes}}",
    "group|billing|Cobranza{group|billing/collection|Cobrar|count{link|/director/facturacion|Estados de cuenta;link|/director/emision-mensual|Emisión mensual;link|/director/recordatorios-de-pago|Recordatorios de pago;link|/director/bloqueo-por-deuda|Bloqueo por deuda;link|/director/medios-de-pago|Medios de pago};group|billing/pricing|Precios y descuentos|count{link|/director/simulador-de-cuota|Simulador de cuota;link|/director/precios|Precios;link|/director/descuentos|Descuentos;link|/director/terminos-del-pago-anual|Términos del pago anual};group|billing/balance|Balance|count{link|/director/financiero|Balance financiero}}",
    "group|offering|Oferta y calendario{group|offering/curriculum|Qué se dicta|count{link|/director/oferta-academica|Ciclos y comisiones;link|/director/gestion-academica|Carreras y materias;link|/director/aulas|Aulas;link|/director/esquemas-evaluacion|Esquemas de evaluación;link|/director/reglas-de-aprobacion|Reglas de aprobación};group|offering/calendar|Calendario|count{link|/director/periodos|Períodos;link|/director/feriados|Feriados;link|/director/turnos|Turnos de cursada;link|/director/calendario|Calendario}}",
    "group|graduation|Títulos{group|graduation/certificates|Constancias|count{link|/director/constancias|Constancias;link|/director/constancias-por-excepcion|Constancia por excepción de deuda};group|graduation/graduations|Egresos|count{link|/director/egresos|Egresos;link|/director/plantilla-de-certificados|Plantilla de certificados;link|/director/firmantes|Firmantes}}",
    "group|institute|Instituto{group|institute/settings|Ajustes|count{link|/director/ajustes-del-instituto|Ajustes del instituto;link|/director/whatsapp|WhatsApp;link|/director/configuracion-de-asistencia|Configuración de asistencia;link|/director/permisos|Roles y permisos};group|institute/security|Seguridad y datos|count{link|/director/backups|Backups;link|/director/auditoria|Auditoría}}",
    "link|/director/aprobaciones|Aprobaciones",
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
  return visibleMenuItems(role, menuItemsFor(role));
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

const roles = Object.keys(ROLE_MENU);

describe.each(roles)('buildNavModel for %s', (role) => {
  const items = visibleItemsOf(role);
  const model = buildNavModel(role, items);

  it('keeps only items with a real screen', () => {
    model.items.forEach((item) => {
      const slug = item.to.startsWith(`/${role}/`) ? item.to.slice(`/${role}/`.length).split('?')[0] : null;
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
    expect(isPathWithin('/director/alumnos', '/director/alumnos')).toBe(true);
  });

  it('matches nested paths', () => {
    expect(isPathWithin('/director/alumnos', '/director/alumnos/42/detalle')).toBe(true);
  });

  it('does not match a sibling that only shares a prefix', () => {
    expect(isPathWithin('/director/alumnos', '/director/alumnos-baja')).toBe(false);
  });

  it('does not match a parent of the link', () => {
    expect(isPathWithin('/director/alumnos', '/director')).toBe(false);
  });

  it('matches a path with a trailing slash', () => {
    expect(isPathWithin('/director/alumnos', '/director/alumnos/')).toBe(true);
  });
});
