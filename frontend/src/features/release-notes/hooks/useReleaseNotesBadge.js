import { useActiveRole } from '@/hooks/useActiveRole';
import { useReleaseNotes } from '@/features/release-notes/hooks/useReleaseNotes';
import { canSeeReleaseNotes } from '@/features/release-notes/lib/releaseNotesAccess';

export function useReleaseNotesBadge({ releases } = {}) {
  const { roleBase } = useActiveRole();
  const canSee = canSeeReleaseNotes(roleBase);
  const { hasUnseen } = useReleaseNotes({ releases, enabled: canSee });
  return { canSee, hasUnseen };
}
