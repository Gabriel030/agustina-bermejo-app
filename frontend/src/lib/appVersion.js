export function formatVersionLabel(version, sha, builtAt) {
  if (!version) return '';
  const parts = [`Versión ${version}`];
  if (sha) parts.push(sha);
  if (builtAt) parts.push(builtAt.slice(0, 10));
  return parts.join(' · ');
}
