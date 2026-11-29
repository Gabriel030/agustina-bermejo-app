export function formatVersionLabel(version, sha, builtAt) {
  if (!version) return '';
  const parts = [`Versión ${version}`];
  if (sha) parts.push(sha);
  if (builtAt) parts.push(builtAt.slice(0, 10));
  return parts.join(' · ');
}

export function VersionLabel({
  version = import.meta.env.VITE_BUILD_VERSION,
  sha = import.meta.env.VITE_BUILD_SHA,
  builtAt = import.meta.env.VITE_BUILD_TIME,
}) {
  const label = formatVersionLabel(version, sha, builtAt);
  if (!label) return null;
  return (
    <p className="shrink-0 px-4 pb-1 text-center text-xs text-ink-soft" data-testid="version-label">
      {label}
    </p>
  );
}
