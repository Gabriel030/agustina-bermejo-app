import { useCallback, useMemo } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { useActiveRole } from '@/hooks/useActiveRole';
import { MY_PERMISSIONS_KEY, useMyPermissions } from '@/hooks/useMyPermissions';
import { useReleaseNotesSeen } from '@/features/release-notes/hooks/useReleaseNotesSeen';
import { RELEASES } from '@/features/release-notes/lib/releaseNotesSource';
import { unseenReleases, visibleReleasesFor } from '@/features/release-notes/lib/visibleReleases';

export function useReleaseNotes({ releases = RELEASES, enabled = true } = {}) {
  const queryClient = useQueryClient();
  const { activeRole } = useActiveRole();
  const { permissionCodes, isLoading: permissionsLoading, isError: permissionsError } = useMyPermissions({ enabled });
  const { lastSeenRelease, isLoaded: seenLoaded, isError: seenError, markSeen } = useReleaseNotesSeen(enabled ? activeRole : null);

  const visible = useMemo(
    () => (enabled && activeRole ? visibleReleasesFor(releases, { role: activeRole, permissionCodes }) : []),
    [releases, enabled, activeRole, permissionCodes],
  );
  const isLoaded = seenLoaded && !permissionsLoading && !permissionsError;
  const unseen = useMemo(() => (isLoaded ? unseenReleases(visible, lastSeenRelease) : []), [isLoaded, visible, lastSeenRelease]);

  const retry = useCallback(() => {
    queryClient.invalidateQueries({ queryKey: ['release-notes', 'seen'] });
    queryClient.invalidateQueries({ queryKey: MY_PERMISSIONS_KEY });
  }, [queryClient]);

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
    retry,
  };
}
