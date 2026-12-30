export function noteIsVisible(note, { role, permissionCodes }) {
  const roleMatches = note.roles.includes(role.toLowerCase());
  const permissionMatches = !note.permission || (permissionCodes?.has(note.permission) ?? false);
  return roleMatches && permissionMatches;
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
