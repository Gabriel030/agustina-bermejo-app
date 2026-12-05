import { StatusPill } from '@/components/StatusPill';
import { GlassCard } from '@/components/GlassCard';

export function CatalogItemList({ heading, items }) {
  return (
    <GlassCard className="flex flex-col p-1">
      {heading && <h3 className="px-4 pt-3 text-size-12-5 font-bold uppercase tracking-wide text-ink-faint">{heading}</h3>}
      {items.map((item) => (
        <div key={item.id} className="flex items-center justify-between gap-3 border-b border-border px-4 py-3 last:border-b-0">
          <span className="flex flex-wrap items-center gap-2">
            <span className="text-size-13-5 font-semibold text-ink">{item.title}</span>
            {item.tag && <StatusPill tone="neutral">{item.tag}</StatusPill>}
          </span>
          {item.detail && <span className="shrink-0 text-size-12 text-ink-faint">{item.detail}</span>}
        </div>
      ))}
    </GlassCard>
  );
}
