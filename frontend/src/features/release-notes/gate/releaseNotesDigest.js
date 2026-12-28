export const GATE_MAX_RELEASES = 3;
export const GATE_MAX_ITEMS = 4;

export function buildDigest(unseen) {
  if (unseen.length === 0) return null;
  const candidates = unseen.slice(0, GATE_MAX_RELEASES);
  let remaining = GATE_MAX_ITEMS;
  const groups = [];
  candidates.forEach((entry) => {
    const notes = entry.notes.slice(0, remaining);
    remaining -= notes.length;
    if (notes.length > 0) groups.push({ ...entry, notes });
  });
  const totalNotes = unseen.reduce((sum, entry) => sum + entry.notes.length, 0);
  const shownNotes = groups.reduce((sum, group) => sum + group.notes.length, 0);
  return {
    groups,
    hiddenCount: totalNotes - shownNotes,
    versionCount: unseen.length,
    single: unseen.length === 1,
    latestRelease: unseen[0].release,
  };
}
