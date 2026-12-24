import { describe, expect, it } from 'vitest';
import { composeMenuTrail } from '@/routes/menuTrail';
import { groupMenuItems, menuItemsFor } from '@/routes/roleMenu';

const ROLES_WITH_GROUPS = ['alumno', 'preceptor', 'administrativo', 'subdirector', 'director'];

function groupsOf(role) {
  return groupMenuItems(role, menuItemsFor(role));
}

const screens = ROLES_WITH_GROUPS.flatMap((role) =>
  groupsOf(role)
    .filter((group) => group.label)
    .flatMap((group) => group.items.filter((item) => !item.to.includes('?')).map((item) => [role, group.label, item.label, item.to, group.items[0].to])),
);

describe('composeMenuTrail', () => {
  it.each(screens)('%s: %s > %s', (role, groupLabel, screenLabel, to, firstScreenPath) => {
    expect(composeMenuTrail(groupsOf(role), to, [])).toEqual([{ label: groupLabel, to: firstScreenPath }, { label: screenLabel }]);
  });

  it('keeps the same single source for every role with groups', () => {
    for (const role of ROLES_WITH_GROUPS) expect(groupsOf(role).some((group) => group.label)).toBe(true);
  });

  it.each(ROLES_WITH_GROUPS)('%s: Inicio has no breadcrumb', (role) => {
    expect(composeMenuTrail(groupsOf(role), `/${role}/inicio`, [])).toEqual([]);
  });

  it('links the group to its first screen', () => {
    const trail = composeMenuTrail(groupsOf('administrativo'), '/administrativo/crm/presupuesto', []);
    expect(trail[0]).toEqual({ label: 'Ingreso', to: '/administrativo/solicitudes-de-ingreso' });
  });

  it('adds one level for a detail screen and links the screen', () => {
    const detail = [{ label: 'Padrón de alumnos', to: '/director/alumnos' }, { label: 'Pérez, Ana' }];
    expect(composeMenuTrail(groupsOf('director'), '/director/alumnos/7', detail)).toEqual([
      { label: 'Personas', to: '/director/alumnos' },
      { label: 'Alumnos', to: '/director/alumnos' },
      { label: 'Pérez, Ana' },
    ]);
  });

  it('keeps origin tabs between the screen and the detail', () => {
    const detail = [
      { label: 'Gestión de personal', to: '/director/personal' },
      { label: 'Bajas', to: '/director/personal?tab=bajas' },
      { label: 'Gómez, Luis' },
    ];
    const labels = composeMenuTrail(groupsOf('director'), '/director/personal/9', detail).map((crumb) => crumb.label);
    expect(labels).toEqual(['Personas', 'Personal', 'Bajas', 'Gómez, Luis']);
  });

  it('does not add a group to a screen outside a labeled group', () => {
    const detail = [{ label: 'Mis pagos', to: '/alumno/pagos' }, { label: 'Estado del pago' }];
    expect(composeMenuTrail(groupsOf('alumno'), '/alumno/pagos/estado', detail)).toEqual(detail);
  });

  it('leaves screens that own their header untouched', () => {
    expect(composeMenuTrail(groupsOf('director'), '/director/alumnos/7/inscribir', [])).toEqual([]);
  });

  it('returns the detail trail when the role has no menu groups', () => {
    const detail = [{ label: 'Mis comisiones', to: '/docente/mis-comisiones' }, { label: 'Álgebra' }];
    expect(composeMenuTrail(groupsOf('docente'), '/docente/mis-comisiones/3', detail)).toEqual(detail);
  });

  it.each([
    ['/director/preceptores', ['Personas', 'Cobertura de preceptores']],
    ['/director/inscripciones/listas-de-espera', ['Ingreso', 'Listas de espera']],
    ['/director/comunicaciones', ['Personas', 'Comunicaciones']],
    ['/director/crm/presupuesto', ['Ingreso', 'Presupuesto de descuentos']],
    ['/director/asistencia/en-riesgo', ['Cursada', 'Alumnos en riesgo']],
    ['/director/bloqueo-por-deuda', ['Cobranza', 'Bloqueo por deuda']],
    ['/director/egresos', ['Títulos', 'Egresos']],
    ['/director/constancias-por-excepcion', ['Títulos', 'Constancia por excepción de deuda']],
    ['/director/backups', ['Instituto', 'Backups']],
    ['/director/cierres-de-comision', ['Cursada', 'Cierres de comisión']],
  ])('puts the director screen %s under its new group', (path, labels) => {
    expect(composeMenuTrail(groupsOf('director'), path, []).map((crumb) => crumb.label)).toEqual(labels);
  });

  it('puts the administrative closures screen under Cursada', () => {
    const crumbs = composeMenuTrail(groupsOf('administrativo'), '/administrativo/cierres-de-comision', []);
    expect(crumbs.map((crumb) => crumb.label)).toEqual(['Cursada', 'Cierres de comisión']);
  });

  it('names the renamed screens', () => {
    const billing = composeMenuTrail(groupsOf('administrativo'), '/administrativo/facturacion', []);
    expect(billing.map((crumb) => crumb.label)).toEqual(['Cobranza', 'Estados de cuenta']);
    const terms = composeMenuTrail(groupsOf('director'), '/director/periodos', []);
    expect(terms.map((crumb) => crumb.label)).toEqual(['Oferta y calendario', 'Períodos']);
  });
});
