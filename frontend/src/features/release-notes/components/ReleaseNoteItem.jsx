import { Link } from 'react-router-dom';
import { ChevronRight, Sparkles, Wrench } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';
import { highlightSegments } from '@/features/release-notes/lib/releaseNotesView';
import { cn } from '@/lib/utils';

const TYPES = {
  new: { label: 'Nuevo', tone: 'accent', icon: Sparkles },
  fix: { label: 'Arreglado', tone: 'success', icon: Wrench },
};

function Highlighted({ text, query }) {
  return highlightSegments(text, query).map((segment, index) =>
    segment.match ? (
      <mark key={index} className="rounded bg-accent-soft font-bold text-primary">
        {segment.text}
      </mark>
    ) : (
      segment.text
    ),
  );
}

export function ReleaseNoteItem({ note, query = '', manualLink = null, onNavigate, className }) {
  const type = TYPES[note.type] ?? TYPES.new;
  return (
    <li className={cn('flex flex-col gap-1 border-t border-border px-4 py-3.5 first:border-t-0', className)}>
      <h3 className="flex flex-wrap items-center gap-2 text-size-14 font-semibold text-ink">
        <StatusPill tone={type.tone} icon={type.icon}>
          {type.label}
        </StatusPill>
        <span>
          <Highlighted text={note.title} query={query} />
        </span>
      </h3>
      <p className="text-size-13-5 text-ink-soft">
        <Highlighted text={note.body} query={query} />
      </p>
      {manualLink && (
        <Link to={manualLink} onClick={onNavigate} className="inline-flex min-h-11 w-fit items-center gap-1 text-size-13-5 font-semibold text-accent-ink hover:underline md:min-h-8">
          Ver en el manual
          <ChevronRight aria-hidden="true" className="size-4" />
        </Link>
      )}
    </li>
  );
}
