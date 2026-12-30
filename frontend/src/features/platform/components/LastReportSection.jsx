import { ChevronDown } from 'lucide-react';
import { Card } from '@/components/Card';
import { DescriptionList } from '@/components/DescriptionList';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';

export function LastReportSection({ title, items, children }) {
  return (
    <Card as="section" aria-label={title} className="flex flex-col gap-3 p-5">
      <h3 className="font-heading text-size-16 font-semibold text-ink">{title}</h3>
      <DescriptionList items={items} labelWidth="9rem" className="tabular-nums" />
      {children}
    </Card>
  );
}

export function CollapsibleReportSection({ title, items, defaultOpen }) {
  return (
    <Collapsible defaultOpen={defaultOpen} asChild>
      <Card as="section" aria-label={title} className="overflow-hidden">
        <h3 className="font-heading text-size-16 font-semibold text-ink">
          <CollapsibleTrigger className="group flex w-full items-center justify-between gap-3 px-5 py-4 text-left focus-visible:outline-2 focus-visible:-outline-offset-3 focus-visible:outline-(--focus-ring)">
            {title}
            <ChevronDown className="size-4 shrink-0 transition-transform group-data-[state=open]:rotate-180 motion-reduce:transition-none" aria-hidden="true" />
          </CollapsibleTrigger>
        </h3>
        <CollapsibleContent className="px-5 pb-5">
          <DescriptionList items={items} labelWidth="9rem" className="tabular-nums" />
        </CollapsibleContent>
      </Card>
    </Collapsible>
  );
}
