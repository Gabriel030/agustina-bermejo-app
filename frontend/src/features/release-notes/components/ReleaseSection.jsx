import { ChevronDown } from 'lucide-react';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { ReleaseNoteItem } from '@/features/release-notes/components/ReleaseNoteItem';
import { formatReleaseDate, manualLinkFor } from '@/features/release-notes/lib/releaseNotesView';
import { cn } from '@/lib/utils';

function countLabel(count, isSearching) {
  const [one, many] = isSearching ? ['coincidencia', 'coincidencias'] : ['cambio', 'cambios'];
  return `${count} ${count === 1 ? one : many}`;
}

export function ReleaseSection({ entry, isNew, open, onToggle, query, publishedManualIds }) {
  const listId = `release-${entry.release}-notes`;
  return (
    <Card as="section" aria-label={`Versión ${entry.release}`} className="overflow-hidden">
      <h2>
        <Button type="button" variant="ghost" size="row" aria-expanded={open} aria-controls={listId} onClick={onToggle} className="gap-3 rounded-none px-4 py-3.5">
          <span className="flex flex-wrap items-center gap-x-2.5 gap-y-1">
            <span className="font-heading text-size-16 font-semibold text-ink">Versión {entry.release}</span>
            {entry.date && <time dateTime={entry.date} className="text-size-13 font-normal text-ink-faint">{formatReleaseDate(entry.date)}</time>}
            {isNew && (
              <StatusPill tone="highlight" icon={null}>
                Nueva
              </StatusPill>
            )}
            <span className="text-size-13 font-normal text-ink-faint">· {countLabel(entry.notes.length, query !== '')}</span>
          </span>
          <ChevronDown className={cn('size-4 shrink-0 text-ink-faint transition-transform', open && 'rotate-180')} aria-hidden="true" />
        </Button>
      </h2>
      {open && (
        <ul id={listId} className="border-t border-border">
          {entry.notes.map((note) => (
            <ReleaseNoteItem key={note.slug} note={note} query={query} manualLink={manualLinkFor(note, publishedManualIds)} />
          ))}
        </ul>
      )}
    </Card>
  );
}
