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

export function CohortCodeList({ codes = [], missingLabel = null }) {
  if (codes.length === 0) return <CohortCode code={null} missingLabel={missingLabel} />;
  if (codes.length === 1) return <CohortCode code={codes[0]} />;
  const [first, ...rest] = codes;
  return (
    <>
      <span className="hidden flex-wrap items-center gap-1.5 sm:flex">
        {codes.map((code) => (
          <CohortCode key={code} code={code} />
        ))}
      </span>
      <span className="flex items-center gap-1.5 sm:hidden">
        <CohortCode code={first} />
        <StatusPill tone="neutral">
          <span aria-hidden="true">+{rest.length}</span>
          <span className="sr-only">{rest.length === 1 ? ' cohorte más: ' : ' cohortes más: '}{rest.join(', ')}</span>
        </StatusPill>
      </span>
    </>
  );
}
