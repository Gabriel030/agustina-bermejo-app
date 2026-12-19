import { Link } from 'react-router-dom';
import { cn } from '@/lib/utils';
import { StatusPill } from '@/components/StatusPill';
import { isReportReady } from '@/features/reports/lib/reportCatalog';
import { reportScreenSlugOf } from '@/features/reports/lib/reportScreens';

const ROW_CLASS = 'flex min-h-11 items-center justify-between gap-3 rounded-control border border-border px-3 py-2';

export function ReportEntryRow({ entry }) {
  const screenSlug = reportScreenSlugOf(entry.type);

  if (isReportReady(entry) && screenSlug) {
    return (
      <li>
        <Link to={screenSlug} className={cn(ROW_CLASS, 'transition-colors hover:bg-row-hover')}>
          <span className="min-w-0">{entry.label}</span>
          <StatusPill tone="success" className="shrink-0">
            Disponible
          </StatusPill>
        </Link>
      </li>
    );
  }

  return (
    <li className={ROW_CLASS}>
      <span className="min-w-0 text-ink-faint">{entry.label}</span>
      <span className="shrink-0 text-size-12-5 text-ink-faint">Próximamente</span>
    </li>
  );
}
