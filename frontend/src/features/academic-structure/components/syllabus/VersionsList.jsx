import { History } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { formatSyllabusDate, SYLLABUS_VERSION_STATUS_LABELS } from '@/features/academic-structure/lib/syllabus';

function versionStatusPill(version, currentNumber) {
  if (version.status === 'DRAFT') return <StatusPill tone="warning">{SYLLABUS_VERSION_STATUS_LABELS.DRAFT}</StatusPill>;
  if (version.number === currentNumber) return <StatusPill tone="success">Vigente</StatusPill>;
  return <StatusPill tone="neutral">{SYLLABUS_VERSION_STATUS_LABELS.PUBLISHED}</StatusPill>;
}

export function VersionsList({ versions, currentNumber, selectedNumber, onSelect }) {
  return (
    <Card as="section" aria-label="Historial de versiones" className="flex flex-col gap-3 p-4">
      <h2 className="flex items-center gap-2 text-size-15 font-bold text-ink">
        <History aria-hidden="true" className="size-4 text-ink-faint" />
        Historial
      </h2>
      {versions.length === 0 ? (
        <EmptyState variant="initial" title="Sin versiones todavía" />
      ) : (
        <ul className="flex flex-col gap-1">
          {versions.map((version) => (
            <li key={version.number}>
              <Button
                type="button"
                variant="row"
                size="row"
                aria-pressed={selectedNumber === version.number}
                className="items-center"
                onClick={() => onSelect(version.number)}
              >
                <span className="flex min-w-0 flex-col gap-0.5 text-left">
                  <span className="font-medium text-ink tabular-nums">Versión {version.number}</span>
                  <span className="text-size-12 text-ink-faint">{formatSyllabusDate(version.publishedAt)}</span>
                </span>
                {versionStatusPill(version, currentNumber)}
              </Button>
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}
