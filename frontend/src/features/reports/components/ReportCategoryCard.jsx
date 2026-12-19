import { Card } from '@/components/Card';
import { TabCount } from '@/components/TabCount';
import { ReportEntryRow } from '@/features/reports/components/ReportEntryRow';
import { sortedReportsOf } from '@/features/reports/lib/reportCatalog';

export function ReportCategoryCard({ category }) {
  return (
    <Card className="flex min-w-0 flex-col gap-3 p-4">
      <div className="flex items-center gap-2">
        <h2 className="font-heading text-size-15 font-bold">{category.label}</h2>
        <TabCount count={category.reports.length} />
      </div>
      <ul className="flex flex-col gap-2">
        {sortedReportsOf(category).map((entry) => (
          <ReportEntryRow key={entry.type} entry={entry} />
        ))}
      </ul>
    </Card>
  );
}
