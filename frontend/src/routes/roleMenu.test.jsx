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

const sectionsOf = (role, groupId) => groupMenuItems(role, menuItemsFor(role)).find((group) => group.id === groupId).sections;
const labelsOf = (items) => items.map((item) => item.label);
const sectionView = (sections) => sections.map((section) => [section.label, labelsOf(section.items)]);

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
    expect(label('administrativo')).toBe('Carreras y materias');
    expect(label('director')).toBe('Carreras y materias');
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
    const withoutCoursework = menuItemsFor('director').filter(
      (item) => !['solicitudes-de-asistencia', 'asistencia/en-riesgo', 'mesas-de-examen', 'cierres-de-comision', 'analitica/retencion-por-cohorte', 'analitica/riesgo-combinado', 'reportes'].some((slug) => item.to.endsWith(slug)),
    );
    expect(groupMenuItems('director', withoutCoursework).map((group) => group.id)).not.toContain('coursework');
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
    expect(groups.map((group) => group.label)).toEqual([null, 'Mis estudios', null, null, null]);
    expect(groups.flatMap((group) => group.items.map((item) => item.label))).toEqual([
      'Inicio',
      'Calendario',
      'Mis comisiones y notas',
      'Mis carreras y notas',
      'Mesas de examen (finales)',
      'Mis certificados',
      'Pagos',
      'Carreras y cursos disponibles',
      'Reuniones informativas',
    ]);
  });

  it('points the student exam boards shortcut at the exam boards tab of the careers screen', () => {
    const items = menuItemsFor('alumno');
    const shortcut = items.find((item) => item.label === 'Mesas de examen (finales)');
    expect(shortcut.to).toBe('/alumno/mis-carreras?tab=mesas-de-examen');
    expect(pagesFor('alumno')).not.toContain('mesas-de-examen');
    expect(groupMenuItems('alumno', items).find((group) => group.id === 'studies').items).toContain(shortcut);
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

  it('orders the director groups by daily use with the approvals entry outside the bar', () => {
    const groups = groupMenuItems('director', menuItemsFor('director'));
    expect(groups.map((group) => group.id)).toEqual(['main', 'people', 'intake', 'coursework', 'billing', 'offering', 'graduation', 'institute', 'approvals']);
    expect(groups.map((group) => group.label)).toEqual([null, 'Personas', 'Ingreso', 'Cursada', 'Cobranza', 'Oferta y calendario', 'Títulos', 'Instituto', null]);
  });

  it('builds the director people grid with roster, team and communication sections in order', () => {
    expect(sectionView(sectionsOf('director', 'people'))).toEqual([
      ['Padrón', ['Alumnos', 'Invitaciones para activar la cuenta', 'Importar alumnos']],
      ['Equipo', ['Personal', 'Cobertura de preceptores']],
      ['Comunicación', ['Comunicaciones', 'Novedades para alumnos']],
    ]);
  });

  it('builds the director intake grid with the CRM tasks before the summary', () => {
    expect(sectionView(sectionsOf('director', 'intake'))).toEqual([
      ['Solicitudes y espera', ['Listas de espera', 'Bajas de curso', 'Reuniones informativas']],
      ['Interesados (CRM)', ['Mis tareas', 'Interesados', 'Resumen', 'Tablero', 'Contactos', 'Ofertas', 'Campañas', 'Presupuesto de descuentos', 'Cobranza']],
    ]);
  });

  it('builds the director coursework grid starting with attendance', () => {
    expect(sectionView(sectionsOf('director', 'coursework'))).toEqual([
      ['Asistencia', ['Solicitudes de asistencia', 'Alumnos en riesgo']],
      ['Exámenes y cierres', ['Mesas de examen (finales)', 'Cierres de comisión']],
      ['Seguimiento', ['Retención por cohorte', 'Riesgo combinado', 'Reportes']],
    ]);
  });

  it('builds the director offering grid with the curriculum and the calendar', () => {
    expect(sectionView(sectionsOf('director', 'offering'))).toEqual([
      ['Qué se dicta', ['Ciclos y comisiones', 'Carreras y materias', 'Aulas', 'Esquemas de evaluación', 'Reglas de aprobación']],
      ['Calendario', ['Períodos', 'Feriados', 'Turnos de cursada', 'Calendario']],
    ]);
  });

  it('builds the director billing grid with the monthly issuance inside collection', () => {
    expect(sectionView(sectionsOf('director', 'billing'))).toEqual([
      ['Cobrar', ['Estados de cuenta', 'Emisión mensual', 'Recordatorios de pago', 'Bloqueo por deuda', 'Medios de pago']],
      ['Precios y descuentos', ['Simulador de cuota', 'Precios', 'Descuentos', 'Términos del pago anual']],
      ['Balance', ['Balance financiero']],
    ]);
  });

  it('builds the director titles and institute grids in order', () => {
    expect(sectionView(sectionsOf('director', 'graduation'))).toEqual([
      ['Constancias', ['Constancias', 'Constancia por excepción de deuda']],
      ['Egresos', ['Egresos', 'Plantilla de certificados', 'Firmantes']],
    ]);
    expect(sectionView(sectionsOf('director', 'institute'))).toEqual([
      ['Ajustes', ['Ajustes del instituto', 'WhatsApp', 'Configuración de asistencia', 'Roles y permisos']],
      ['Seguridad y datos', ['Backups', 'Auditoría']],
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

  it('lists the exam boards of the director under the coursework group', () => {
    const coursework = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'coursework');
    expect(coursework.items.map((item) => item.to)).toContain('/director/mesas-de-examen');
  });

  it.each(['administrativo', 'director'])('exposes the commission closures list to %s with its route', (role) => {
    expect(pagesFor(role)).toContain('cierres-de-comision');
    expect(roleRoutesFor(role).map((route) => route.path)).toContain('cierres-de-comision');
  });

  it.each(['docente', 'preceptor', 'alumno', 'platform_admin'])('keeps the commission closures list away from %s', (role) => {
    expect(pagesFor(role)).not.toContain('cierres-de-comision');
  });

  it('lists the commission closures of the director under the coursework group', () => {
    const coursework = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'coursework');
    expect(coursework.items.map((item) => item.to)).toContain('/director/cierres-de-comision');
  });

  it('lists the attendance requests of the director under the coursework group', () => {
    const coursework = groupMenuItems('director', menuItemsFor('director')).find((group) => group.id === 'coursework');
    expect(coursework.items.map((item) => item.to)).toContain('/director/solicitudes-de-asistencia');
  });

  it('groups the waitlists and the informative sessions under Ingreso for the director', () => {
    const enrollment = sectionsOf('director', 'intake').find((section) => section.id === 'requests');
    expect(enrollment.label).toBe('Solicitudes y espera');
    expect(enrollment.items.map((item) => item.to)).toEqual(['/director/inscripciones/listas-de-espera', '/director/inscripciones/bajas-de-curso', '/director/reuniones-informativas']);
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

  it('orders the administrative groups with the approvals entry outside the billing group', () => {
    const groups = groupMenuItems('administrativo', menuItemsFor('administrativo'));
    expect(groups.map((group) => group.id)).toEqual(['main', 'people', 'intake', 'coursework', 'billing', 'offering', 'graduation', 'approvals']);
    expect(groups.find((group) => group.id === 'billing').label).toBe('Cobranza');
    expect(groups.find((group) => group.id === 'billing').items).toHaveLength(8);
    expect(groups.find((group) => group.id === 'approvals').items.map((item) => item.label)).toEqual(['Aprobaciones']);
  });

  it('builds the administrative intake grid with requests and the CRM tasks', () => {
    expect(sectionView(sectionsOf('administrativo', 'intake'))).toEqual([
      ['Solicitudes y espera', ['Solicitudes de ingreso', 'Listas de espera', 'Bajas de curso']],
      ['Interesados (CRM)', ['Mis tareas', 'Interesados', 'Resumen', 'Tablero', 'Contactos', 'Ofertas', 'Campañas', 'Presupuesto de descuentos', 'Cobranza']],
    ]);
  });

  it('builds the administrative coursework sections and splits the offering into curriculum and calendar sections', () => {
    expect(sectionView(sectionsOf('administrativo', 'coursework'))).toEqual([
      ['Asistencia', ['Solicitudes de asistencia', 'Alumnos en riesgo']],
      ['Exámenes y cierres', ['Mesas de examen (finales)', 'Cierres de comisión']],
      ['Seguimiento', ['Reportes', 'Retención por cohorte']],
    ]);
    const offering = groupMenuItems('administrativo', menuItemsFor('administrativo')).find((group) => group.id === 'offering');
    expect(sectionView(offering.sections)).toEqual([
      ['Qué se dicta', ['Carreras y materias', 'Aulas']],
      ['Calendario', ['Períodos', 'Feriados', 'Calendario']],
    ]);
  });

  it('groups the graduation screens under Títulos and the staff screens under Personas for the administrative role', () => {
    expect(sectionView(sectionsOf('administrativo', 'graduation'))).toEqual([
      ['Constancias', ['Constancias', 'Constancia por excepción de deuda']],
      ['Egresos', ['Egresos por verificar', 'Egresos', 'Plantilla de certificados', 'Firmantes']],
    ]);
    expect(sectionView(sectionsOf('administrativo', 'people'))).toEqual([
      ['Padrón', ['Alumnos', 'Invitaciones para activar la cuenta']],
      ['Equipo', ['Personal', 'Cobertura de preceptores']],
      ['Comunicación', ['Comunicaciones', 'Novedades para alumnos']],
    ]);
  });

  it('keeps the exception certificates out of the subdirector and leaves the permissions as a loose link last', () => {
    const groups = groupMenuItems('subdirector', menuItemsFor('subdirector'));
    const coursework = groups.find((group) => group.id === 'coursework');
    expect(coursework.items).toHaveLength(7);
    expect(coursework.items.map((item) => item.to)).not.toContain('/subdirector/constancias-por-excepcion');
    expect(groups.at(-1).label).toBeNull();
    expect(groups.at(-1).items.map((item) => item.to)).toEqual(['/subdirector/permisos']);
  });

  it('builds the subdirector offering in sections and the billing grid without the approvals entry', () => {
    const offering = groupMenuItems('subdirector', menuItemsFor('subdirector')).find((group) => group.id === 'offering');
    expect(sectionView(offering.sections)).toEqual([
      ['Qué se dicta', ['Carreras y materias', 'Aulas', 'Reglas de aprobación']],
      ['Calendario', ['Períodos', 'Feriados', 'Calendario']],
    ]);
    expect(sectionView(sectionsOf('subdirector', 'billing'))).toEqual([
      ['Cobrar', ['Estados de cuenta', 'Emisión mensual', 'Recordatorios de pago', 'Medios de pago']],
      ['Precios y descuentos', ['Simulador de cuota', 'Precios', 'Descuentos']],
      ['Balance', ['Balance financiero']],
    ]);
  });

  it('drops the sections left without visible items and the group when none remain', () => {
    const without = (slugs) => menuItemsFor('administrativo').filter((item) => !slugs.some((slug) => item.to.endsWith(`/${slug}`)));
    const noClosures = groupMenuItems('administrativo', without(['mesas-de-examen', 'cierres-de-comision']));
    expect(noClosures.find((group) => group.id === 'coursework').sections).toBeUndefined();
    expect(labelsOf(noClosures.find((group) => group.id === 'coursework').items)).toEqual(['Solicitudes de asistencia', 'Alumnos en riesgo', 'Reportes', 'Retención por cohorte']);

    const noCoursework = groupMenuItems('administrativo', without(menuGroupSlugs('administrativo').filter((slug) => ['solicitudes-de-asistencia', 'mesas-de-examen', 'cierres-de-comision', 'asistencia/en-riesgo', 'reportes', 'analitica/retencion-por-cohorte'].includes(slug))));
    expect(noCoursework.map((group) => group.id)).not.toContain('coursework');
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
      'Bajas de curso',
      'Resumen',
      'Tablero',
      'Interesados',
      'Mis tareas',
      'Contactos',
      'Ofertas',
      'Presupuesto de descuentos',
      'Reuniones informativas',
      'Ciclos y comisiones',
      'Mesas de examen (finales)',
      'Solicitudes de asistencia',
      'Alumnos en riesgo',
      'Aulas',
      'Períodos',
    ]);
  });

  it.each(Object.keys(ROLE_MENU))('keeps the %s top bar narrow enough to fit without the approvals shortcut', (role) => {
    const items = menuItemsFor(role);
    const entries = buildTopNavEntries(items, groupMenuItems(role, items)).filter((entry) => !entry.item?.to?.endsWith('/aprobaciones'));
    const labels = entries.map((entry) => entry.label ?? entry.item.label);

    expect(labels.length).toBeLessThanOrEqual(MAX_BAR_ENTRIES);
    expect(labels.join('').length).toBeLessThanOrEqual(MAX_BAR_LABEL_CHARACTERS);
  });

  it('shows the preceptor alumnos screen as a loose link and the Ingreso group with its sections', () => {
    const groups = groupMenuItems('preceptor', menuItemsFor('preceptor'));
    expect(groups.map((group) => group.id)).toEqual(['main', 'people', 'intake', 'coursework', 'offering']);
    expect(groups.find((group) => group.id === 'people').label).toBeNull();
    expect(labelsOf(groups.find((group) => group.id === 'people').items)).toEqual(['Alumnos']);
    expect(sectionView(sectionsOf('preceptor', 'intake'))).toEqual([
      ['Solicitudes y espera', ['Solicitudes de ingreso', 'Listas de espera', 'Bajas de curso', 'Reuniones informativas']],
      ['Interesados (CRM)', ['Mis tareas', 'Interesados', 'Resumen', 'Tablero', 'Contactos', 'Ofertas', 'Presupuesto de descuentos']],
    ]);
  });

  it('shows up to four screens of a group without section labels', () => {
    const coursework = groupMenuItems('preceptor', menuItemsFor('preceptor')).find((group) => group.id === 'coursework');
    const offering = groupMenuItems('preceptor', menuItemsFor('preceptor')).find((group) => group.id === 'offering');
    expect(coursework.sections).toBeUndefined();
    expect(labelsOf(coursework.items)).toEqual(['Solicitudes de asistencia', 'Alumnos en riesgo', 'Mesas de examen (finales)']);
    expect(offering.sections).toBeUndefined();
    expect(labelsOf(offering.items)).toEqual(['Ciclos y comisiones', 'Aulas', 'Períodos', 'Calendario']);
  });

  it('hides the platform admin home from the menu', () => {
    expect(menuItemsFor('platform_admin').map((item) => item.label)).toEqual(['Institutos', 'Módulos', 'Feedback', 'Auditoría', 'Backups']);
  });
});
