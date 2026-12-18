import { Card } from '@/components/Card';
import { cn } from '@/lib/utils';

export function StatCard({ label, children, hint, icon: Icon, className }) {
  return (
    <Card className={cn('min-w-0 p-5', className)}>
      <div className="flex items-center gap-2 text-size-11 font-bold uppercase tracking-wide text-ink-faint">
        {Icon && <Icon aria-hidden="true" className="size-4 shrink-0" />}
        {label}
      </div>
      <div className="mt-1 min-w-0 overflow-hidden tabular-nums">{children}</div>
      {hint && <p className="mt-1 text-size-12 text-ink-soft">{hint}</p>}
    </Card>
  );
}
