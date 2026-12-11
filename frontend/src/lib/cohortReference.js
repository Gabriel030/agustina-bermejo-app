export function referenceCohort(entries) {
  const counts = new Map();
  (entries ?? []).forEach((entry) => {
    if (entry?.cohortCode) counts.set(entry.cohortCode, (counts.get(entry.cohortCode) ?? 0) + 1);
  });
  const ranked = [...counts.entries()].sort((a, b) => b[1] - a[1]);
  if (ranked.length === 0) return null;
  if (ranked.length > 1 && ranked[0][1] === ranked[1][1]) return null;
  return ranked[0][0];
}

export function otherCohortCode(entry, reference) {
  if (!reference || !entry?.cohortCode || entry.cohortCode === reference) return null;
  return entry.cohortCode;
}
