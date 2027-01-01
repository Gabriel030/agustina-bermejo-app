import { describe, expect, it } from 'vitest';
import { canSeeReleaseNotes } from '@/features/release-notes/lib/releaseNotesAccess';
import { noteIsVisible } from '@/features/release-notes/lib/visibleReleases';

describe('canSeeReleaseNotes', () => {
  it.each(['docente', 'preceptor', 'administrativo', 'subdirector', 'director'])('given %s, when asking, then can see', (role) => {
    expect(canSeeReleaseNotes(role)).toBe(true);
  });

  it.each(['alumno', 'platform_admin', undefined, null])('given %s, when asking, then cannot see', (role) => {
    expect(canSeeReleaseNotes(role)).toBe(false);
  });
});

describe('release notes of a new role', () => {
  const codes = new Set(['crm.read_budget']);
  const viewer = { role: 'SECRETARIA', permissionCodes: codes };
  const everyStaffRole = ['docente', 'preceptor', 'administrativo', 'subdirector', 'director'];

  it('can see the release notes', () => {
    expect(canSeeReleaseNotes('secretaria')).toBe(true);
  });

  it('shows a note of a permission it holds even if no base role is the new one', () => {
    expect(noteIsVisible({ roles: ['director'], permission: 'crm.read_budget' }, viewer)).toBe(true);
  });

  it('hides a note of a permission it does not hold', () => {
    expect(noteIsVisible({ roles: everyStaffRole, permission: 'crm.read_campaign' }, viewer)).toBe(false);
  });

  it('shows a note without permission only when it addresses all the staff', () => {
    expect(noteIsVisible({ roles: everyStaffRole }, viewer)).toBe(true);
    expect(noteIsVisible({ roles: ['administrativo', 'director'] }, viewer)).toBe(false);
  });

  it('keeps base roles filtered by the role list even when they hold the permission', () => {
    expect(noteIsVisible({ roles: ['director'], permission: 'crm.read_budget' }, { role: 'PRECEPTOR', permissionCodes: codes })).toBe(false);
  });
});
