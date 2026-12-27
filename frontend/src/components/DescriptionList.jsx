import { cn } from '@/lib/utils';

export function DescriptionList({ items, labelWidth = '7rem', className }) {
  return (
    <dl className={cn('grid gap-x-3 gap-y-2 text-size-14', className)} style={{ gridTemplateColumns: `${labelWidth} minmax(0, 1fr)` }}>
      {items.map((item) => (
        <div key={item.label} className="col-span-2 grid grid-cols-subgrid">
          <dt className="text-ink-faint">{item.label}</dt>
          <dd className={cn('[overflow-wrap:anywhere]', item.className)}>{item.value}</dd>
        </div>
      ))}
    </dl>
  );
}
