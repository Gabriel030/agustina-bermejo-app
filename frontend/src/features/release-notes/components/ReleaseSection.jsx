import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { ReleaseNoteItem } from '@/features/release-notes/components/ReleaseNoteItem';
import { formatReleaseDate, manualLinkFor } from '@/features/release-notes/lib/releaseNotesView';

export function ReleaseSection({ entry, isNew, publishedManualIds }) {
  return (
    <Card as="section" aria-label={`Versión ${entry.release}`} className="overflow-hidden">
      <div className="flex flex-wrap items-center gap-2.5 border-b border-border px-4 py-3.5">
        <h2 className="font-heading text-size-16 font-semibold text-ink">Versión {entry.release}</h2>
        {entry.date && <time dateTime={entry.date} className="text-size-13 text-ink-faint">{formatReleaseDate(entry.date)}</time>}
        {isNew && (
          <StatusPill tone="highlight" icon={null}>
            Nueva
          </StatusPill>
        )}
      </div>
      <ul>
        {entry.notes.map((note) => (
          <ReleaseNoteItem key={note.slug} note={note} manualLink={manualLinkFor(note, publishedManualIds)} />
        ))}
      </ul>
    </Card>
  );
}
