import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';

export function SyllabusBlock({ block, showEmptyTag, children }) {
  return (
    <Card as="section" aria-label={block.label} className="flex min-w-0 flex-col gap-3 p-4 md:p-5">
      <header className="flex flex-wrap items-start justify-between gap-2">
        <div className="flex min-w-0 flex-col gap-0.5">
          <h2 className="text-size-15 font-bold text-ink">{block.label}</h2>
          <p className="text-size-12 text-ink-faint">{block.help}</p>
        </div>
        {showEmptyTag && <StatusPill tone="neutral">Sin completar</StatusPill>}
      </header>
      {children}
    </Card>
  );
}
