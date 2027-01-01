import { describe, expect, it } from 'vitest';
import { canManageStaffRoles, manageableStaffRoles } from '@/features/identity/staffRoles';

const catalog = [
  { code: 'ALUMNO', displayOrder: 6, system: true, staff: false },
  { code: 'DIRECTOR', displayOrder: 1, system: true, staff: true },
  { code: 'DOCENTE', displayOrder: 5, system: false, staff: true },
  { code: 'TREASURER', displayOrder: 9, system: false, staff: true },
  { code: 'LIBRARIAN', displayOrder: 8, system: false, staff: true },
];

describe('staff roles with roles created from the roles screen', () => {
  it('offers them to the Director after the built-in roles', () => {
    expect(manageableStaffRoles(['DIRECTOR'], catalog)).toEqual(['DOCENTE', 'PRECEPTOR', 'ADMINISTRATIVO', 'SUBDIRECTOR', 'LIBRARIAN', 'TREASURER']);
  });

  it('does not offer them to other actors', () => {
    expect(manageableStaffRoles(['SUBDIRECTOR'], catalog)).toEqual(['DOCENTE', 'PRECEPTOR']);
    expect(manageableStaffRoles(['ADMINISTRATIVO'], catalog)).toEqual(['DOCENTE', 'PRECEPTOR']);
  });

  it('lets only the Director manage a person who holds one', () => {
    expect(canManageStaffRoles(['DIRECTOR'], ['LIBRARIAN', 'DOCENTE'])).toBe(true);
    expect(canManageStaffRoles(['SUBDIRECTOR'], ['LIBRARIAN'])).toBe(false);
    expect(canManageStaffRoles(['DIRECTOR'], ['DIRECTOR'])).toBe(false);
  });
});
