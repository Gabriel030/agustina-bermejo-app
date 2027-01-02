import { isCustomStaffRoleBase } from '@/lib/appPaths';
import { NOTE_ROLES } from '@/features/release-notes/lib/releaseNoteFormat';

function addressesRole(note, roleBase) {
  if (!isCustomStaffRoleBase(roleBase)) return note.roles.includes(roleBase);
  return Boolean(note.permission) || NOTE_ROLES.every((staffRole) => note.roles.includes(staffRole));
}

export function noteIsVisible(note, { role, permissionCodes }) {
  const permissionMatches = !note.permission || (permissionCodes?.has(note.permission) ?? false);
  return addressesRole(note, role.toLowerCase()) && permissionMatches;
}

export function visibleReleasesFor(releases, viewer) {
  return releases
    .map((release) => ({ ...release, notes: release.notes.filter((note) => noteIsVisible(note, viewer)) }))
    .filter((release) => release.notes.length > 0);
}

export function unseenReleases(visibleReleases, lastSeenRelease) {
  const newestFirst = [...visibleReleases].sort((a, b) => b.release - a.release);
  if (lastSeenRelease == null) return newestFirst.slice(0, 1);
  return newestFirst.filter((release) => release.release > lastSeenRelease);
}
