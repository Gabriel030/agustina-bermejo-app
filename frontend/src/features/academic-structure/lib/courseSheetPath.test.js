import { describe, expect, it } from 'vitest';
import { courseSheetPath } from '@/features/academic-structure/lib/courseSheetPath';

const OFFER = '/oferta-academica/cursos/10';
const MANAGEMENT = '/gestion-academica/cursos/10';

describe('courseSheetPath', () => {
  it.each([
    ['director', OFFER],
    ['preceptor', OFFER],
    ['subdirector', MANAGEMENT],
    ['administrativo', MANAGEMENT],
    ['docente', MANAGEMENT],
    ['alumno', MANAGEMENT],
    ['platform_admin', MANAGEMENT],
    [undefined, OFFER],
  ])('keeps the current destination of %s whatever the permissions', (roleBase, expected) => {
    expect(courseSheetPath(10, roleBase, new Set())).toBe(expected);
  });

  it('sends a new role without the management sheet to the offer sheet', () => {
    const codes = new Set(['academicstructure.manage_offering_cycle']);
    expect(courseSheetPath(10, 'secretaria', codes)).toBe(OFFER);
  });

  it('sends a new role that manages courses to the management sheet', () => {
    const codes = new Set(['academicstructure.manage_offering_cycle', 'academicstructure.manage_courses']);
    expect(courseSheetPath(10, 'secretaria', codes)).toBe(MANAGEMENT);
  });
});
