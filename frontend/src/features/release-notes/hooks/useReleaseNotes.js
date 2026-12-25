import { useMemo } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useReleaseNotesSeen } from '@/features/release-notes/hooks/useReleaseNotesSeen';
import { RELEASES } from '@/features/release-notes/lib/releaseNotesSource';
import { unseenReleases, visibleReleasesFor } from '@/features/release-notes/lib/visibleReleases';

export function useReleaseNotes({ releases = RELEASES } = {}) {
  const { activeRole } = useActiveRole();
  const { permissionCodes, isLoading: permissionsLoading, isError: permissionsError } = useMyPermissions();
  const { lastSeenRelease, isLoaded: seenLoaded, isError: seenError, markSeen } = useReleaseNotesSeen(activeRole);

  const visible = useMemo(
    () => (activeRole ? visibleReleasesFor(releases, { role: activeRole, permissionCodes }) : []),
    [releases, activeRole, permissionCodes],
  );
  const isLoaded = seenLoaded && !permissionsLoading && !permissionsError;
  const unseen = useMemo(() => (isLoaded ? unseenReleases(visible, lastSeenRelease) : []), [isLoaded, visible, lastSeenRelease]);

  return {
    activeRole,
    visible,
    unseen,
    hasUnseen: unseen.length > 0,
    latestVisibleRelease: visible[0]?.release ?? null,
    lastSeenRelease,
    isLoaded,
    isError: seenError || permissionsError,
    markSeen,
  };
}
