import { describe, expect, it } from 'vitest';
import { canSeeReleaseNotes } from '@/features/release-notes/lib/releaseNotesAccess';

describe('canSeeReleaseNotes', () => {
  it.each(['docente', 'preceptor', 'administrativo', 'subdirector', 'director'])('given %s, when asking, then can see', (role) => {
    expect(canSeeReleaseNotes(role)).toBe(true);
  });

  it.each(['alumno', 'platform_admin', undefined, null])('given %s, when asking, then cannot see', (role) => {
    expect(canSeeReleaseNotes(role)).toBe(false);
  });
});
