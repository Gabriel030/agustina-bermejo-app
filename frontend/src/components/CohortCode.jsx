import { StatusPill } from '@/components/StatusPill';

export function CohortCode({ code, missingLabel = null }) {
  if (code) {
    return (
      <StatusPill tone="neutral">
        <span className="sr-only">Cohorte </span>
        <span className="tabular-nums">{code}</span>
      </StatusPill>
    );
  }
  if (missingLabel) return <StatusPill tone="neutral">{missingLabel}</StatusPill>;
  return <span className="text-ink-faint" aria-label="Sin cohorte">—</span>;
}
