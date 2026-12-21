import { describe, expect, it } from 'vitest';
import { hasRealScreen, visibleMenuItems } from '@/routes/menuAccess';
import { buildDrawerEntries, buildNavModel, isPathWithin } from '@/routes/navModel';
import { ROLE_MENU, groupMenuItems, menuItemsFor } from '@/routes/roleMenu';

const EXPECTED_TOP_ENTRIES = {
  alumno: [
    "link|/alumno/inicio|Inicio|/alumno/inicio",
    "group|studies|Estudios|/alumno/calendario,/alumno/mis-cursos,/alumno/mis-carreras,/alumno/mis-certificados",
    "link|/alumno/pagos|Pagos|/alumno/pagos",
    "catalog|catalog|Oferta académica|/catalogo",
    "link|/alumno/reuniones-informativas|Reuniones informativas|/alumno/reuniones-informativas",
  ],
  docente: [
    "link|/docente/inicio|Inicio|/docente/inicio",
    "link|/docente/calendario|Calendario|/docente/calendario",
    "link|/docente/mis-comisiones|Mis comisiones|/docente/mis-comisiones",
    "link|/docente/tomar-asistencia|Tomar asistencia|/docente/tomar-asistencia",
    "link|/docente/mesas-de-examen|Mesas de examen|/docente/mesas-de-examen",
  ],
  preceptor: [
    "link|/preceptor/inicio|Inicio|/preceptor/inicio",
    "link|/preceptor/calendario|Calendario|/preceptor/calendario",
    "link|/preceptor/alumnos|Alumnos|/preceptor/alumnos",
    "group|enrollment|Inscripciones|/preceptor/solicitudes-de-ingreso,/preceptor/inscripciones/listas-de-espera,/preceptor/reuniones-informativas",
    "group|crm|CRM|wide|follow-up=/preceptor/crm/resumen,/preceptor/crm/tablero,/preceptor/crm/interesados;daily=/preceptor/crm/mis-tareas,/preceptor/crm/contactos;discounts=/preceptor/crm/presupuesto",
    "group|academic|Académico|wide|offering=/preceptor/oferta-academica,/preceptor/aulas,/preceptor/periodos;coursework=/preceptor/mesas-de-examen,/preceptor/solicitudes-de-asistencia,/preceptor/asistencia/en-riesgo",
  ],
  administrativo: [
    "link|/administrativo/inicio|Inicio|/administrativo/inicio",
    "group|people|Personas|/administrativo/alumnos,/administrativo/personal,/administrativo/preceptores,/administrativo/invitaciones,/administrativo/comunicaciones,/administrativo/novedades",
    "group|enrollment|Inscripciones|/administrativo/solicitudes-de-ingreso,/administrativo/inscripciones/listas-de-espera",
    "group|crm|CRM|wide|follow-up=/administrativo/crm/resumen,/administrativo/crm/tablero,/administrativo/crm/interesados;daily=/administrativo/crm/mis-tareas,/administrativo/crm/contactos;discounts=/administrativo/crm/presupuesto;students=/administrativo/crm/cobranza",
    "group|academic|Académico|wide|offering=/administrativo/gestion-academica,/administrativo/aulas,/administrativo/periodos,/administrativo/feriados,/administrativo/calendario;coursework=/administrativo/mesas-de-examen,/administrativo/cierres-de-comision,/administrativo/solicitudes-de-asistencia,/administrativo/asistencia/en-riesgo;reports=/administrativo/reportes,/administrativo/analitica/retencion-por-cohorte",
    "group|billing|Facturación|/administrativo/facturacion,/administrativo/simulador-de-cuota,/administrativo/emision-mensual,/administrativo/recordatorios-de-pago,/administrativo/medios-de-pago,/administrativo/precios,/administrativo/descuentos,/administrativo/financiero,/administrativo/aprobaciones",
    "group|graduation|Titulaciones|/administrativo/egresos-por-verificar,/administrativo/egresos,/administrativo/constancias,/administrativo/constancias-por-excepcion,/administrativo/plantilla-de-certificados,/administrativo/firmantes",
  ],
  subdirector: [
    "link|/subdirector/inicio|Inicio|/subdirector/inicio",
    "group|people|Personas|/subdirector/alumnos,/subdirector/personal,/subdirector/invitaciones,/subdirector/comunicaciones,/subdirector/novedades",
    "group|enrollment|Inscripciones|/subdirector/solicitudes-de-ingreso,/subdirector/inscripciones/listas-de-espera",
    "group|crm|CRM|wide|follow-up=/subdirector/crm/resumen,/subdirector/crm/tablero,/subdirector/crm/interesados;daily=/subdirector/crm/mis-tareas,/subdirector/crm/contactos;discounts=/subdirector/crm/presupuesto;students=/subdirector/crm/cobranza",
    "group|academic|Académico|wide|offering=/subdirector/gestion-academica,/subdirector/aulas,/subdirector/periodos,/subdirector/feriados,/subdirector/calendario;coursework=/subdirector/mesas-de-examen,/subdirector/cierres-de-comision,/subdirector/solicitudes-de-asistencia,/subdirector/asistencia/en-riesgo;graduation=/subdirector/egresos-por-verificar,/subdirector/egresos,/subdirector/plantilla-de-certificados,/subdirector/firmantes,/subdirector/constancias;reports=/subdirector/reportes,/subdirector/analitica/retencion-por-cohorte,/subdirector/analitica/riesgo-combinado",
    "group|billing|Facturación|/subdirector/facturacion,/subdirector/simulador-de-cuota,/subdirector/emision-mensual,/subdirector/recordatorios-de-pago,/subdirector/medios-de-pago,/subdirector/precios,/subdirector/descuentos,/subdirector/financiero",
    "link|/subdirector/aprobaciones|Aprobaciones|/subdirector/aprobaciones",
    "link|/subdirector/permisos|Roles y permisos|/subdirector/permisos",
  ],
  director: [
    "link|/director/inicio|Inicio|/director/inicio",
    "group|people|Personas|/director/alumnos,/director/personal,/director/preceptores,/director/invitaciones",
    "group|admission|Admisión|wide|enrollment=/director/inscripciones/listas-de-espera,/director/reuniones-informativas;communication=/director/comunicaciones;crm=/director/crm/resumen,/director/crm/tablero,/director/crm/interesados,/director/crm/mis-tareas,/director/crm/contactos,/director/crm/presupuesto,/director/crm/cobranza",
    "group|academic|Académico|wide|offering=/director/oferta-academica,/director/gestion-academica,/director/aulas,/director/periodos,/director/turnos,/director/feriados,/director/calendario;evaluation=/director/esquemas-evaluacion,/director/mesas-de-examen,/director/cierres-de-comision,/director/solicitudes-de-asistencia;follow-up=/director/asistencia/en-riesgo,/director/analitica/retencion-por-cohorte,/director/analitica/riesgo-combinado,/director/reportes",
    "group|billing|Facturación|wide|collection=/director/facturacion,/director/recordatorios-de-pago,/director/bloqueo-por-deuda,/director/simulador-de-cuota,/director/medios-de-pago;pricing=/director/precios,/director/descuentos,/director/terminos-del-pago-anual;issuance=/director/emision-mensual,/director/financiero",
    "group|graduation|Titulación|/director/constancias,/director/constancias-por-excepcion,/director/egresos,/director/plantilla-de-certificados,/director/firmantes",
    "group|institute|Instituto|/director/ajustes-del-instituto,/director/configuracion-de-asistencia,/director/whatsapp,/director/novedades,/director/importacion-inicial,/director/backups,/director/auditoria,/director/permisos",
    "link|/director/aprobaciones|Aprobaciones|/director/aprobaciones",
  ],
  platform_admin: [
    "link|/platform_admin/institutos|Institutos|/platform_admin/institutos",
    "link|/platform_admin/modulos|Módulos|/platform_admin/modulos",
    "link|/platform_admin/auditoria|Auditoría|/platform_admin/auditoria",
    "link|/platform_admin/backups|Backups|/platform_admin/backups",
  ],
};

const EXPECTED_DRAWER_ENTRIES = {
  alumno: [
    "link|/alumno/inicio|Inicio",
    "group|studies|Estudios{link|/alumno/calendario|Calendario;link|/alumno/mis-cursos|Mis cursos;link|/alumno/mis-carreras|Mis carreras;link|/alumno/mis-certificados|Mis certificados}",
    "link|/alumno/pagos|Pagos",
    "link|/catalogo|Oferta académica",
    "link|/alumno/reuniones-informativas|Reuniones informativas",
  ],
  docente: [
    "link|/docente/inicio|Inicio",
    "link|/docente/calendario|Calendario",
    "link|/docente/mis-comisiones|Mis comisiones",
    "link|/docente/tomar-asistencia|Tomar asistencia",
    "link|/docente/mesas-de-examen|Mesas de examen",
  ],
  preceptor: [
    "link|/preceptor/inicio|Inicio",
    "link|/preceptor/calendario|Calendario",
    "link|/preceptor/alumnos|Alumnos",
    "group|enrollment|Inscripciones{link|/preceptor/solicitudes-de-ingreso|Solicitudes de ingreso;link|/preceptor/inscripciones/listas-de-espera|Listas de espera;link|/preceptor/reuniones-informativas|Reuniones informativas}",
    "group|crm|CRM{group|crm/follow-up|Seguimiento|count{link|/preceptor/crm/resumen|Resumen;link|/preceptor/crm/tablero|Tablero;link|/preceptor/crm/interesados|Interesados};group|crm/daily|Trabajo diario|count{link|/preceptor/crm/mis-tareas|Mis tareas;link|/preceptor/crm/contactos|Contactos};group|crm/discounts|Descuentos|count{link|/preceptor/crm/presupuesto|Presupuesto}}",
    "group|academic|Académico{group|academic/offering|Oferta y períodos|count{link|/preceptor/oferta-academica|Oferta académica;link|/preceptor/aulas|Aulas;link|/preceptor/periodos|Períodos};group|academic/coursework|Cursada|count{link|/preceptor/mesas-de-examen|Mesas de examen;link|/preceptor/solicitudes-de-asistencia|Solicitudes de asistencia;link|/preceptor/asistencia/en-riesgo|Alumnos en riesgo}}",
  ],
  administrativo: [
    "link|/administrativo/inicio|Inicio",
    "group|people|Personas{link|/administrativo/alumnos|Alumnos;link|/administrativo/personal|Personal;link|/administrativo/preceptores|Preceptores;link|/administrativo/invitaciones|Invitaciones;link|/administrativo/comunicaciones|Comunicaciones;link|/administrativo/novedades|Novedades}",
    "group|enrollment|Inscripciones{link|/administrativo/solicitudes-de-ingreso|Solicitudes de ingreso;link|/administrativo/inscripciones/listas-de-espera|Listas de espera}",
    "group|crm|CRM{group|crm/follow-up|Seguimiento|count{link|/administrativo/crm/resumen|Resumen;link|/administrativo/crm/tablero|Tablero;link|/administrativo/crm/interesados|Interesados};group|crm/daily|Trabajo diario|count{link|/administrativo/crm/mis-tareas|Mis tareas;link|/administrativo/crm/contactos|Contactos};group|crm/discounts|Descuentos|count{link|/administrativo/crm/presupuesto|Presupuesto};group|crm/students|Alumnos|count{link|/administrativo/crm/cobranza|Cobranza}}",
    "group|academic|Académico{group|academic/offering|Oferta y períodos|count{link|/administrativo/gestion-academica|Gestión académica;link|/administrativo/aulas|Aulas;link|/administrativo/periodos|Períodos;link|/administrativo/feriados|Feriados;link|/administrativo/calendario|Calendario};group|academic/coursework|Cursada|count{link|/administrativo/mesas-de-examen|Mesas de examen;link|/administrativo/cierres-de-comision|Cierres de comisión;link|/administrativo/solicitudes-de-asistencia|Solicitudes de asistencia;link|/administrativo/asistencia/en-riesgo|Alumnos en riesgo};group|academic/reports|Reportes|count{link|/administrativo/reportes|Reportes;link|/administrativo/analitica/retencion-por-cohorte|Retención por cohorte}}",
    "group|billing|Facturación{link|/administrativo/facturacion|Estados de cuenta;link|/administrativo/simulador-de-cuota|Simulador de cuota;link|/administrativo/emision-mensual|Emisión mensual;link|/administrativo/recordatorios-de-pago|Recordatorios de pago;link|/administrativo/medios-de-pago|Medios de pago;link|/administrativo/precios|Precios;link|/administrativo/descuentos|Descuentos;link|/administrativo/financiero|Financiero;link|/administrativo/aprobaciones|Aprobaciones}",
    "group|graduation|Titulaciones{link|/administrativo/egresos-por-verificar|Egresos por verificar;link|/administrativo/egresos|Egresos;link|/administrativo/constancias|Constancias;link|/administrativo/constancias-por-excepcion|Emitir por excepción;link|/administrativo/plantilla-de-certificados|Plantilla de certificados;link|/administrativo/firmantes|Firmantes}",
  ],
  subdirector: [
    "link|/subdirector/inicio|Inicio",
    "group|people|Personas{link|/subdirector/alumnos|Alumnos;link|/subdirector/personal|Personal;link|/subdirector/invitaciones|Invitaciones;link|/subdirector/comunicaciones|Comunicaciones;link|/subdirector/novedades|Novedades}",
    "group|enrollment|Inscripciones{link|/subdirector/solicitudes-de-ingreso|Solicitudes de ingreso;link|/subdirector/inscripciones/listas-de-espera|Listas de espera}",
    "group|crm|CRM{group|crm/follow-up|Seguimiento|count{link|/subdirector/crm/resumen|Resumen;link|/subdirector/crm/tablero|Tablero;link|/subdirector/crm/interesados|Interesados};group|crm/daily|Trabajo diario|count{link|/subdirector/crm/mis-tareas|Mis tareas;link|/subdirector/crm/contactos|Contactos};group|crm/discounts|Descuentos|count{link|/subdirector/crm/presupuesto|Presupuesto};group|crm/students|Alumnos|count{link|/subdirector/crm/cobranza|Cobranza}}",
    "group|academic|Académico{group|academic/offering|Oferta y períodos|count{link|/subdirector/gestion-academica|Gestión académica;link|/subdirector/aulas|Aulas;link|/subdirector/periodos|Períodos;link|/subdirector/feriados|Feriados;link|/subdirector/calendario|Calendario};group|academic/coursework|Cursada|count{link|/subdirector/mesas-de-examen|Mesas de examen;link|/subdirector/cierres-de-comision|Cierres de comisión;link|/subdirector/solicitudes-de-asistencia|Solicitudes de asistencia;link|/subdirector/asistencia/en-riesgo|Alumnos en riesgo};group|academic/graduation|Egresos y certificados|count{link|/subdirector/egresos-por-verificar|Egresos por verificar;link|/subdirector/egresos|Egresos;link|/subdirector/plantilla-de-certificados|Plantilla de certificados;link|/subdirector/firmantes|Firmantes;link|/subdirector/constancias|Constancias};group|academic/reports|Reportes|count{link|/subdirector/reportes|Reportes;link|/subdirector/analitica/retencion-por-cohorte|Retención por cohorte;link|/subdirector/analitica/riesgo-combinado|Riesgo combinado}}",
    "group|billing|Facturación{link|/subdirector/facturacion|Estados de cuenta;link|/subdirector/simulador-de-cuota|Simulador de cuota;link|/subdirector/emision-mensual|Emisión mensual;link|/subdirector/recordatorios-de-pago|Recordatorios de pago;link|/subdirector/medios-de-pago|Medios de pago;link|/subdirector/precios|Precios;link|/subdirector/descuentos|Descuentos;link|/subdirector/financiero|Financiero}",
    "link|/subdirector/aprobaciones|Aprobaciones",
    "link|/subdirector/permisos|Roles y permisos",
  ],
  director: [
    "link|/director/inicio|Inicio",
    "group|people|Personas{link|/director/alumnos|Alumnos;link|/director/personal|Personal;link|/director/preceptores|Preceptores;link|/director/invitaciones|Invitaciones}",
    "group|admission|Admisión{group|admission/enrollment|Inscripciones|count{link|/director/inscripciones/listas-de-espera|Listas de espera;link|/director/reuniones-informativas|Reuniones informativas};group|admission/communication|Comunicación|count{link|/director/comunicaciones|Comunicaciones};group|admission/crm|CRM|count{link|/director/crm/resumen|Resumen;link|/director/crm/tablero|Tablero;link|/director/crm/interesados|Interesados;link|/director/crm/mis-tareas|Mis tareas;link|/director/crm/contactos|Contactos;link|/director/crm/presupuesto|Presupuesto;link|/director/crm/cobranza|Cobranza}}",
    "group|academic|Académico{group|academic/offering|Oferta|count{link|/director/oferta-academica|Oferta académica;link|/director/gestion-academica|Gestión académica;link|/director/aulas|Aulas;link|/director/periodos|Períodos;link|/director/turnos|Turnos;link|/director/feriados|Feriados;link|/director/calendario|Calendario};group|academic/evaluation|Evaluación|count{link|/director/esquemas-evaluacion|Esquemas de evaluación;link|/director/mesas-de-examen|Mesas de examen;link|/director/cierres-de-comision|Cierres de comisión;link|/director/solicitudes-de-asistencia|Solicitudes de asistencia};group|academic/follow-up|Seguimiento|count{link|/director/asistencia/en-riesgo|Alumnos en riesgo;link|/director/analitica/retencion-por-cohorte|Retención por cohorte;link|/director/analitica/riesgo-combinado|Riesgo combinado;link|/director/reportes|Reportes}}",
    "group|billing|Facturación{group|billing/collection|Cobranza|count{link|/director/facturacion|Estados de cuenta;link|/director/recordatorios-de-pago|Recordatorios de pago;link|/director/bloqueo-por-deuda|Bloqueo por deuda;link|/director/simulador-de-cuota|Simulador de cuota;link|/director/medios-de-pago|Medios de pago};group|billing/pricing|Precios|count{link|/director/precios|Precios;link|/director/descuentos|Descuentos;link|/director/terminos-del-pago-anual|Términos del pago anual};group|billing/issuance|Emisión y balance|count{link|/director/emision-mensual|Emisión mensual;link|/director/financiero|Financiero}}",
    "group|graduation|Titulación{link|/director/constancias|Constancias;link|/director/constancias-por-excepcion|Emitir por excepción;link|/director/egresos|Egresos;link|/director/plantilla-de-certificados|Plantilla de certificados;link|/director/firmantes|Firmantes}",
    "group|institute|Instituto{link|/director/ajustes-del-instituto|Ajustes del instituto;link|/director/configuracion-de-asistencia|Configuración de asistencia;link|/director/whatsapp|WhatsApp;link|/director/novedades|Novedades;link|/director/importacion-inicial|Importación inicial;link|/director/backups|Backups;link|/director/auditoria|Auditoría;link|/director/permisos|Roles y permisos}",
    "link|/director/aprobaciones|Aprobaciones",
  ],
  platform_admin: [
    "link|/platform_admin/institutos|Institutos",
    "link|/platform_admin/modulos|Módulos",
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
      const slug = item.to.startsWith(`/${role}/`) ? item.to.slice(`/${role}/`.length) : null;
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
