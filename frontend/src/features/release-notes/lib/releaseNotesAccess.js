import { NOTE_ROLES } from '@/features/release-notes/lib/releaseNoteFormat';

export function canSeeReleaseNotes(roleBase) {
  return NOTE_ROLES.includes(roleBase);
}
