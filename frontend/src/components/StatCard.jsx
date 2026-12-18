import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { Card } from '@/components/Card';
import { cn } from '@/lib/utils';

export function StatCard({ label, children, hint, icon: Icon, to, className }) {
  const card = (
    <Card className={cn('relative min-w-0 p-5', to && 'h-full transition-colors hover:bg-row-hover', className)}>
      <div className="flex items-center gap-2 text-size-11 font-bold uppercase tracking-wide text-ink-faint">
        {Icon && <Icon aria-hidden="true" className="size-4 shrink-0" />}
        {label}
      </div>
      <div className="mt-1 min-w-0 overflow-hidden tabular-nums">{children}</div>
      {hint && <p className="mt-1 text-size-12 text-ink-soft">{hint}</p>}
      {to && <ChevronRight className="absolute right-3 bottom-3 size-4 text-ink-faint" aria-hidden="true" />}
    </Card>
  );
  if (!to) return card;
  return (
    <Link
      to={to}
      className="block min-w-0 rounded-card focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
    >
      {card}
    </Link>
  );
}
