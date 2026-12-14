import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';
import { cn } from '@/lib/utils';
import { isReportReady, reportStatusOf } from '@/features/reports/lib/reportCatalog';
import { reportScreenSlugOf } from '@/features/reports/lib/reportScreens';

export function ReportEntryRow({ entry }) {
  const status = reportStatusOf(entry);
  const screenSlug = reportScreenSlugOf(entry.type);
  const content = (
    <>
      <span className={cn('min-w-0', !isReportReady(entry) && 'text-ink-faint')}>{entry.label}</span>
      <span className="flex shrink-0 items-center gap-2">
        <StatusPill tone={status.tone}>{status.label}</StatusPill>
        {screenSlug && <ChevronRight aria-hidden="true" className="size-4 text-primary" />}
      </span>
    </>
  );

  return (
    <li className="border-t border-border first:border-t-0">
      {screenSlug ? (
        <Link
          to={screenSlug}
          className="flex min-h-11 items-center justify-between gap-3 rounded-control px-2 py-2 transition-colors hover:bg-row-hover"
        >
          {content}
        </Link>
      ) : (
        <div className="flex min-h-11 items-center justify-between gap-3 px-2 py-2">{content}</div>
      )}
    </li>
  );
}
