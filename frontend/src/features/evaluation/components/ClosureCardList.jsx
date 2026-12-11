import { SectionCode } from '@/components/SectionCode';
import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import {
  CLOSURE_PENDING_NOTE,
  CLOSURE_STATUS_FACT,
  closureSheetLinkLabel,
  closureSheetPath,
  firstInstructorLabel,
  relativeStatusDate,
  reportLabel,
} from '../lib/closureList';
import { ClosureStatusPill } from './ClosureStatusPill';

function StatValue({ value }) {
  return value == null ? <span className="text-ink-faint">—</span> : value;
}

function ClosureCard({ item, role, from }) {
  const news = relativeStatusDate(item.statusDate);
  const report = reportLabel(item);
  const incomplete = item.promoteCount == null || item.toReviewCount == null;
  return (
    <article className="relative flex flex-col gap-3 rounded-(--r-card) border border-border bg-surface p-4 transition-colors duration-(--dur-fast) ease-(--ease-out) focus-within:border-primary has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-(--focus-ring) hover:border-primary hover:bg-(--row-hover)">
      <div className="flex items-start justify-between gap-2">
        <div className="flex min-w-0 flex-col">
          <Link
            to={closureSheetPath(role, item)}
            state={{ from }}
            aria-label={closureSheetLinkLabel(item)}
            className="text-size-16 font-bold text-ink after:absolute after:inset-0 after:rounded-(--r-card) after:content-[''] focus-visible:underline focus-visible:outline-none"
          >
            {item.subjectName}
          </Link>
          <span className="text-size-12 text-ink-soft">
            {item.sectionName}
            {item.termLabel && ` · ${item.termLabel}`}
          </span>
          <SectionCode code={item.code} className="text-size-12" />
        </div>
        <ChevronRight aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-ink-faint" />
      </div>
      <ClosureStatusPill status={item.status} />
      <span className="text-size-13 text-ink-soft">{firstInstructorLabel(item.instructorNames)}</span>
      <dl className="grid grid-cols-3 gap-2 border-y border-border py-2.5">
        <div className="flex flex-col gap-0.5">
          <dt className="text-size-12 font-semibold text-ink-faint">Alumnos</dt>
          <dd className="font-heading text-size-20 font-bold tabular-nums">{item.studentCount}</dd>
        </div>
        <div className="flex flex-col gap-0.5">
          <dt className="text-size-12 font-semibold text-ink-faint">Promocionan</dt>
          <dd className="font-heading text-size-20 font-bold tabular-nums">
            <StatValue value={item.promoteCount} />
          </dd>
        </div>
        <div className="flex flex-col gap-0.5">
          <dt className="text-size-12 font-semibold text-ink-faint">A revisar</dt>
          <dd className="font-heading text-size-20 font-bold tabular-nums">
            <StatValue value={item.toReviewCount} />
          </dd>
        </div>
      </dl>
      {incomplete && <p className="text-size-12 text-ink-faint">{CLOSURE_PENDING_NOTE}</p>}
      <div className="flex flex-wrap justify-between gap-x-3 gap-y-1 text-size-13 text-ink-soft">
        <span>
          {news && (
            <>
              <time dateTime={item.statusDate} title={news.fullDate} className="font-semibold text-ink">
                {news.text}
              </time>
              {' · '}
            </>
          )}
          {CLOSURE_STATUS_FACT[item.statusFact]}
        </span>
        {report && (
          <span>
            Acta {report.number} · {report.location}
          </span>
        )}
      </div>
    </article>
  );
}

export function ClosureCardList({ items, role, from }) {
  return (
    <div className="flex flex-col gap-3">
      {items.map((item) => (
        <ClosureCard key={`${item.sectionKind}-${item.sectionId}`} item={item} role={role} from={from} />
      ))}
    </div>
  );
}
