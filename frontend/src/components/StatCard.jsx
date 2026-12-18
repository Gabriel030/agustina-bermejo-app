import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { Card } from '@/components/Card';
import { cn } from '@/lib/utils';

export function StatCard({ label, children, hint, icon: Icon, to, className }) {
  const title = (
    <>
      {Icon && <Icon aria-hidden="true" className="size-4 shrink-0" />}
      {label}
    </>
  );
  return (
    <Card
      data-slot="stat-card"
      className={cn(
        'relative min-w-0 p-5',
        to && 'transition-colors duration-(--dur-fast) focus-within:border-primary hover:border-primary',
        className,
      )}
    >
      <div className="flex items-center gap-2 text-size-11 font-bold uppercase tracking-wide text-ink-faint">
        {to ? (
          <Link to={to} className="flex min-w-0 items-center gap-2 after:absolute after:inset-0 after:rounded-card focus-visible:underline focus-visible:outline-none">
            {title}
          </Link>
        ) : (
          title
        )}
        {to && <ChevronRight aria-hidden="true" className="ml-auto size-4 shrink-0" />}
      </div>
      <div className="mt-1 min-w-0 overflow-hidden tabular-nums">{children}</div>
      {hint && <p className="mt-1 text-size-12 text-ink-soft">{hint}</p>}
    </Card>
  );
}
