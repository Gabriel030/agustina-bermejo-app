import { Card } from '@/components/Card';
import { ReportEntryRow } from '@/features/reports/components/ReportEntryRow';
import { categorySummaryOf, sortedReportsOf } from '@/features/reports/lib/reportCatalog';

export function ReportCategoryCard({ category }) {
  return (
    <Card className="flex min-w-0 flex-col gap-2 p-4">
      <div className="flex items-baseline justify-between gap-3">
        <h2 className="font-heading text-size-15 font-bold">{category.label}</h2>
        <span className="shrink-0 text-size-12-5 text-ink-faint">{categorySummaryOf(category)}</span>
      </div>
      <ul className="flex flex-col">
        {sortedReportsOf(category).map((entry) => (
          <ReportEntryRow key={entry.type} entry={entry} />
        ))}
      </ul>
    </Card>
  );
}
