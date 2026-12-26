import { Card } from '@/components/Card';
import { DescriptionList } from '@/components/DescriptionList';

export function LastReportSection({ title, items, children }) {
  return (
    <Card as="section" aria-label={title} className="flex flex-col gap-3 p-5">
      <h3 className="font-heading text-size-16 font-semibold text-ink">{title}</h3>
      <DescriptionList items={items} labelWidth="9rem" className="tabular-nums" />
      {children}
    </Card>
  );
}
