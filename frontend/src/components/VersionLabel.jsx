import { Link } from 'react-router-dom';
import { formatVersionLabel } from '@/lib/appVersion';

export function VersionLabel({
  version = import.meta.env.VITE_BUILD_VERSION,
  sha = import.meta.env.VITE_BUILD_SHA,
  builtAt = import.meta.env.VITE_BUILD_TIME,
}) {
  const label = formatVersionLabel(version, sha, builtAt);
  if (!label) return null;
  return (
    <p className="shrink-0 px-4 pb-1 text-center text-xs text-ink-soft" data-testid="version-label">
      <Link
        to="/novedades"
        className="inline-flex min-h-11 items-center rounded-control px-3 underline underline-offset-2 hover:no-underline focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
      >
        {label}
        <span className="sr-only">, ver novedades</span>
      </Link>
    </p>
  );
}
