import { describe, expect, it } from 'vitest';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { ROLE_MENU, groupMenuItems, menuGroupSlugs, menuItemsFor, pagesFor } from '@/routes/roleMenu';
import { roleRoutesFor } from '@/routes/featureRoutes';
import { buildTopNavEntries } from '@/routes/navModel';
import { hasRealScreen } from '@/routes/menuAccess';

const LEGACY_REDIRECT_PATHS = ['listas-de-espera', 'opciones'];
const PENDING_SCREENS = { alumno: [], administrativo: [], director: [] };
const MAX_BAR_ENTRIES = 8;
const MAX_BAR_LABEL_CHARACTERS = 80;

describe('role menu manifest', () => {
  it('defines a manifest entry for every configured role', () => {
    expect(Object.keys(ROLE_MENU).sort()).toEqual(Object.keys(ROLE_CONFIG).sort());
  });

  it.each(Object.keys(ROLE_MENU))('derives the pages of %s from the manifest', (role) => {
    expect(ROLE_CONFIG[role].pages).toEqual(pagesFor(role));
  });

  it.each(Object.keys(ROLE_MENU))('gives every top level route of %s a manifest entry', (role) => {
    const slugs = pagesFor(role);
    const topLevel = roleRoutesFor(role).map((route) => route.path).filter((path) => !path.includes('/') && !LEGACY_REDIRECT_PATHS.includes(path));
    const orphans = topLevel.filter((path) => !slugs.includes(path));
    expect(orphans).toEqual([]);
  });

  it.each(Object.keys(ROLE_MENU))('gives every menu item of %s a real screen except the declared pending ones', (role) => {
    const pending = PENDING_SCREENS[role] ?? [];
    const missing = pagesFor(role).filter((slug) => !hasRealScreen(role, slug));
    expect(missing.filter((slug) => !pending.includes(slug) && slug !== 'inicio')).toEqual([]);
  });

  it.each(Object.keys(ROLE_MENU))('does not repeat destinations in the menu of %s', (role) => {
    const targets = menuItemsFor(role).map((item) => item.to);
    expect(new Set(targets).size).toBe(targets.length);
  });

  it('keeps the billing corridas screen reachable without a menu entry', () => {
    expect(pagesFor('administrativo')).toContain('corridas-de-facturacion');
    expect(menuItemsFor('administrativo').map((item) => item.to)).not.toContain('/administrativo/corridas-de-facturacion');
  });

  it('labels the academic management entry with the same name for administrative and director', () => {
    const label = (role) => menuItemsFor(role).find((item) => item.to.endsWith('/gestion-academica')).label;
    expect(label('administrativo')).toBe('Gestión académica');
    expect(label('director')).toBe('Gestión académica');
  });

  it('gives the director the academic offering and keeps the administrative out of it', () => {
    expect(pagesFor('director')).toContain('oferta-academica');
    expect(pagesFor('administrativo')).not.toContain('oferta-academica');
  });
  it('maps every visible director menu entry to a group', () => {
    const slugs = ROLE_MENU.director.filter((entry) => entry.slug && !entry.hidden).map((entry) => entry.slug);
    expect(slugs.filter((slug) => !menuGroupSlugs('director').includes(slug))).toEqual([]);
  });

  it('keeps every director item once and only in its group', () => {
    const items = menuItemsFor('director');
    const groups = groupMenuItems('director', items);
    expect(groups.flatMap((group) => group.items.map((item) => item.to)).sort()).toEqual(items.map((item) => item.to).sort());
    expect(groups.find((group) => group.id === 'billing').items.map((item) => item.label)).toContain('Emisión mensual');
  });

  it('drops groups left without visible items', () => {
    const withoutAcademic = menuItemsFor('director').filter(
      (item) => !['oferta-academica', 'gestion-academica', 'esquemas-evaluacion', 'mesas-de-examen', 'cierres-de-comision', 'solicitudes-de-asistencia', 'asistencia/en-riesgo', 'preceptores', 'aulas', 'calendario', 'periodos', 'turnos', 'feriados', 'constancias', 'constancias-por-excepcion', 'egresos', 'plantilla-de-certificados', 'firmantes', 'reportes', 'analitica/retencion-por-cohorte', 'analitica/riesgo-combinado'].some((slug) => item.to.endsWith(slug)),
    );
    expect(groupMenuItems('director', withoutAcademic).map((group) => group.id)).not.toContain('academic');
  });

  it('keeps unmapped items in the headless first group instead of losing them', () => {
    const extra = { to: '/director/nuevo', label: 'Nuevo', icon: null };
    const groups = groupMenuItems('director', [...menuItemsFor('director'), extra]);
    expect(groups[0].label).toBeNull();
    expect(groups[0].items).toContain(extra);
  });

  it('has no grouping for roles without a definition', () => {
    expect(groupMenuItems('docente', menuItemsFor('docente'))).toBeNull();
  });

  it.each(Object.keys(ROLE_MENU))('never lists an options entry in the menu of %s', (role) => {
    const items = menuItemsFor(role);
    const groups = groupMenuItems(role, items) ?? [];
    const labels = [...items, ...groups.flatMap((group) => group.items)].map((item) => item.label);
    expect(labels).not.toContain('Opciones');
    expect([...items, ...groups.flatMap((group) => group.items)].map((item) => item.to)).not.toContain(`/${role}/opciones`);
    expect(pagesFor(role)).not.toContain('opciones');
  });

  it('groups the student menu keeping order and the catalog link without any options entry', () => {
    const groups = groupMenuItems('alumno', menuItemsFor('alumno'));
    expect(groups.map((group) => group.label)).toEqual([null, 'Estudios', null, null, null]);
    expect(groups.flatMap((group) => group.items.map((item) => item.label))).toEqual([
      'Inicio', 'Calendario', 'Mis cursos', 'Mis carreras', 'Mis certificados', 'Pagos', 'Oferta académica', 'Reuniones informativas',
    ]);
  });

  it('marksTheStudentOfferingEntryAsAPanelPointingAtTheCatalog', () => {
    const groups = groupMenuItems('alumno', menuItemsFor('alumno'));
    const catalog = groups.find((group) => group.id === 'catalog');
    expect(catalog.panel).toBe('catalog');
    expect(catalog.items.map((item) => item.to)).toEqual(['/catalogo']);
    expect(groups.filter((group) => group.panel)).toHaveLength(1);
  });

  it('gives the informative sessions entry its own group right after the catalog and as the last group', () => {
    const groups = groupMenuItems('alumno', menuItemsFor('alumno'));
    const ids = groups.map((group) => group.id);
    const own = groups.find((group) => group.id === 'informative-sessions');
    expect(own.items.map((item) => item.to)).toEqual(['/alumno/reuniones-informativas']);
    expect(ids.indexOf('informative-sessions')).toBe(ids.indexOf('catalog') + 1);
    expect(ids).not.toContain('account');
    expect(ids.at(-1)).toBe('informative-sessions');
  });

  it('orders the director groups as defined with the approvals entry after the institution group', () => {
    const groups = groupMenuItems('director', menuItemsFor('director'));
    expect(groups.map((group) => group.id)).toEqual(['main', 'people', 'admission', 'academic', 'billing', 'graduation', 'institute', 'approvals']);
    expect(groups.map((group) => group.label)).toEqual([null, 'Personas', 'Admisión', 'Académico', 'Facturación', 'Titulación', 'Instituto', null]);
    expect(groups.find((group) => group.id === 'people').items.map((item) => item.label)).toEqual(['Alumnos', 'Personal', 'Preceptores', 'Invitaciones']);
  });

  it('builds the director admission grid with enrollment, communication and CRM sections in order', () => {
    const admission = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'admission');
    expect(admission.sections.map((section) => [section.label, section.items.map((item) => item.label)])).toEqual([
      ['Inscripciones', ['Listas de espera', 'Reuniones informativas']],
      ['Comunicación', ['Comunicaciones']],
      ['CRM', ['Resumen', 'Tablero', 'Interesados', 'Mis tareas', 'Contactos', 'Presupuesto', 'Cobranza']],
    ]);
  });

  it('builds the director academic grid with its sections in order and the at-risk students inside it', () => {
    const academic = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'academic');
    expect(academic.sections.map((section) => [section.label, section.items.map((item) => item.label)])).toEqual([
      ['Oferta', ['Oferta académica', 'Gestión académica', 'Aulas', 'Períodos', 'Turnos', 'Feriados', 'Calendario']],
      ['Evaluación', ['Esquemas de evaluación', 'Mesas de examen', 'Cierres de comisión', 'Solicitudes de asistencia']],
      ['Seguimiento', ['Alumnos en riesgo', 'Retención por cohorte', 'Riesgo combinado', 'Reportes']],
    ]);
  });

  it('builds the director billing grid with collection, pricing and issuance sections in order', () => {
    const billing = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'billing');
    expect(billing.sections.map((section) => [section.label, section.items.map((item) => item.to.replace('/director/', ''))])).toEqual([
      ['Cobranza', ['facturacion', 'recordatorios-de-pago', 'bloqueo-por-deuda', 'simulador-de-cuota', 'medios-de-pago']],
      ['Precios', ['precios', 'descuentos', 'terminos-del-pago-anual']],
      ['Emisión y balance', ['emision-mensual', 'financiero']],
    ]);
  });

  it('keeps the director graduation and institute menus as plain ordered lists', () => {
    const groups = groupMenuItems('director', menuItemsFor('director'));
    const graduation = groups.find((group) => group.id === 'graduation');
    expect(graduation.sections).toBeUndefined();
    expect(graduation.items.map((item) => item.label)).toEqual(['Constancias', 'Emitir por excepción', 'Egresos', 'Plantilla de certificados', 'Firmantes']);
    const institute = groups.find((group) => group.id === 'institute');
    expect(institute.sections).toBeUndefined();
    expect(institute.items.map((item) => item.to.replace('/director/', ''))).toEqual([
      'ajustes-del-instituto', 'configuracion-de-asistencia', 'whatsapp', 'novedades', 'importacion-inicial', 'backups', 'auditoria', 'permisos',
    ]);
  });

  it('lists every visible director slug exactly once in the menu groups', () => {
    const visible = ROLE_MENU.director.filter((entry) => entry.slug && !entry.hidden).map((entry) => entry.slug);
    const grouped = groupMenuItems('director', menuItemsFor('director')).flatMap((group) => group.items.map((item) => item.to.replace('/director/', '')));
    expect([...grouped].sort()).toEqual([...visible].sort());
    expect(new Set(grouped).size).toBe(grouped.length);
    expect(menuGroupSlugs('director').filter((slug) => !visible.includes(slug))).toEqual([]);
  });

  it.each(['docente', 'preceptor', 'administrativo', 'director'])('exposes the exam boards screen to %s with its route', (role) => {
    expect(pagesFor(role)).toContain('mesas-de-examen');
    expect(roleRoutesFor(role).map((route) => route.path)).toContain('mesas-de-examen');
  });

  it.each(['alumno', 'platform_admin'])('keeps the exam boards screen away from %s', (role) => {
    expect(pagesFor(role)).not.toContain('mesas-de-examen');
  });

  it('lists the exam boards of the director under the academic group', () => {
    const academic = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'academic');
    expect(academic.items.map((item) => item.to)).toContain('/director/mesas-de-examen');
  });

  it.each(['administrativo', 'director'])('exposes the commission closures list to %s with its route', (role) => {
    expect(pagesFor(role)).toContain('cierres-de-comision');
    expect(roleRoutesFor(role).map((route) => route.path)).toContain('cierres-de-comision');
  });

  it.each(['docente', 'preceptor', 'alumno', 'platform_admin'])('keeps the commission closures list away from %s', (role) => {
    expect(pagesFor(role)).not.toContain('cierres-de-comision');
  });

  it('lists the commission closures of the director under the academic group', () => {
    const academic = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'academic');
    expect(academic.items.map((item) => item.to)).toContain('/director/cierres-de-comision');
  });

  it('lists the attendance requests of the director under the academic group', () => {
    const academic = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'academic');
    expect(academic.items.map((item) => item.to)).toContain('/director/solicitudes-de-asistencia');
  });

  it('groups the waitlists and the informative sessions under Admisión for the director', () => {
    const enrollment = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'admission').sections.find((section) => section.id === 'enrollment');
    expect(enrollment.label).toBe('Inscripciones');
    expect(enrollment.items.map((item) => item.to)).toEqual(['/director/inscripciones/listas-de-espera', '/director/reuniones-informativas']);
    expect(roleRoutesFor('director').map((route) => route.path)).toContain('inscripciones/listas-de-espera');
    expect(pagesFor('director')).not.toContain('listas-de-espera');
  });

  it.each(['administrativo', 'subdirector'])('lists every visible %s slug exactly once in the menu groups', (role) => {
    const visible = ROLE_MENU[role].filter((entry) => entry.slug && !entry.hidden).map((entry) => entry.slug);
    const grouped = groupMenuItems(role, menuItemsFor(role)).flatMap((group) => group.items.map((item) => item.to.replace(`/${role}/`, '')));
    expect([...grouped].sort()).toEqual([...visible].sort());
    expect(new Set(grouped).size).toBe(grouped.length);
    expect(menuGroupSlugs(role).filter((slug) => !visible.includes(slug))).toEqual([]);
  });

  it('orders the administrative groups with the academic grid in the middle', () => {
    const groups = groupMenuItems('administrativo', menuItemsFor('administrativo'));
    expect(groups.map((group) => group.id)).toEqual(['main', 'people', 'enrollment', 'crm', 'academic', 'billing', 'graduation']);
    expect(groups.find((group) => group.id === 'billing').items).toHaveLength(9);
    expect(groups.find((group) => group.id === 'billing').items.at(-1).label).toBe('Aprobaciones');
    expect(groups.find((group) => group.id === 'billing').sections).toBeUndefined();
    expect(groups.find((group) => group.id === 'enrollment').items.map((item) => item.label)).toEqual(['Solicitudes de ingreso', 'Listas de espera']);
  });

  it('builds the academic sections of the administrative role', () => {
    const academic = groupMenuItems('administrativo', menuItemsFor('administrativo')).find((group) => group.id === 'academic');
    expect(academic.sections.map((section) => [section.label, section.items.length])).toEqual([
      ['Oferta y períodos', 5],
      ['Cursada', 4],
      ['Reportes', 2],
    ]);
    expect(academic.items).toHaveLength(11);
    expect(academic.items.map((item) => item.to)).toEqual(academic.sections.flatMap((section) => section.items.map((item) => item.to)));
  });

  it('groups the graduation screens under Titulaciones and the preceptors under Personas for the administrative role', () => {
    const groups = groupMenuItems('administrativo', menuItemsFor('administrativo'));
    expect(groups.find((group) => group.id === 'graduation').label).toBe('Titulaciones');
    expect(groups.find((group) => group.id === 'graduation').items.map((item) => item.label)).toEqual([
      'Egresos por verificar',
      'Egresos',
      'Constancias',
      'Emitir por excepción',
      'Plantilla de certificados',
      'Firmantes',
    ]);
    expect(groups.find((group) => group.id === 'people').items.map((item) => item.label)).toEqual(['Alumnos', 'Personal', 'Preceptores', 'Invitaciones', 'Comunicaciones', 'Novedades']);
  });

  it('keeps the exception certificates out of the subdirector and adds the permissions link last', () => {
    const groups = groupMenuItems('subdirector', menuItemsFor('subdirector'));
    const academic = groups.find((group) => group.id === 'academic');
    expect(academic.items).toHaveLength(17);
    expect(academic.items.map((item) => item.to)).not.toContain('/subdirector/constancias-por-excepcion');
    expect(groups.at(-1).items.map((item) => item.to)).toEqual(['/subdirector/permisos']);
  });

  it('drops academic sections left without visible items and the group when none remain', () => {
    const without = (slugs) => menuItemsFor('administrativo').filter((item) => !slugs.some((slug) => item.to.endsWith(`/${slug}`)));
    const noCoursework = groupMenuItems('administrativo', without(['mesas-de-examen', 'cierres-de-comision', 'solicitudes-de-asistencia', 'asistencia/en-riesgo']));
    expect(noCoursework.find((group) => group.id === 'academic').sections.map((section) => section.label)).toEqual(['Oferta y períodos', 'Reportes']);

    const allAcademic = menuGroupSlugs('administrativo').filter((slug) => !['inicio', 'aprobaciones'].includes(slug));
    const noAcademic = groupMenuItems('administrativo', without(allAcademic));
    expect(noAcademic.map((group) => group.id)).toEqual(['main', 'billing']);
  });

  it.each(['docente', 'platform_admin'])('keeps %s as a flat list without groups and with unique entries', (role) => {
    const items = menuItemsFor(role);

    expect(groupMenuItems(role, items)).toBeNull();
    expect(new Set(items.map((item) => item.to)).size).toBe(items.length);
  });

  it('keeps the preceptor entries in the agreed order', () => {
    expect(menuItemsFor('preceptor').map((item) => item.label)).toEqual([
      'Inicio',
      'Calendario',
      'Alumnos',
      'Solicitudes de ingreso',
      'Listas de espera',
      'Resumen',
      'Tablero',
      'Interesados',
      'Mis tareas',
      'Contactos',
      'Presupuesto',
      'Reuniones informativas',
      'Oferta académica',
      'Mesas de examen',
      'Solicitudes de asistencia',
      'Alumnos en riesgo',
      'Aulas',
      'Períodos',
    ]);
  });

  it.each(Object.keys(ROLE_MENU))('keeps the %s top bar narrow enough to fit', (role) => {
    const items = menuItemsFor(role);
    const entries = buildTopNavEntries(items, groupMenuItems(role, items));
    const labels = entries.map((entry) => entry.label ?? entry.item.label);

    expect(labels.length).toBeLessThanOrEqual(MAX_BAR_ENTRIES);
    expect(labels.join('').length).toBeLessThanOrEqual(MAX_BAR_LABEL_CHARACTERS);
  });

  it('groups the preceptor academic screens in two sections', () => {
    const groups = groupMenuItems('preceptor', menuItemsFor('preceptor'));
    expect(groups.map((group) => group.id)).toEqual(['main', 'enrollment', 'crm', 'academic']);
    const academic = groups.find((group) => group.id === 'academic');
    expect(academic.label).toBe('Académico');
    expect(academic.sections.map((section) => [section.label, section.items.map((item) => item.label)])).toEqual([
      ['Oferta y períodos', ['Oferta académica', 'Aulas', 'Períodos']],
      ['Cursada', ['Mesas de examen', 'Solicitudes de asistencia', 'Alumnos en riesgo']],
    ]);
  });

  it('hides the platform admin home from the menu', () => {
    expect(menuItemsFor('platform_admin').map((item) => item.label)).toEqual(['Institutos', 'Módulos', 'Auditoría', 'Backups']);
  });
});
