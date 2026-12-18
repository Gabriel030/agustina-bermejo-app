import { Link } from 'react-router-dom';
import { Inbox } from 'lucide-react';
import { usePendingApprovalsCount } from '@/features/workspace';

export function ApprovalsShortcut({ to }) {
  const pending = usePendingApprovalsCount();
  const label = pending > 0 ? `Aprobaciones, ${pending} pendientes` : 'Aprobaciones';
  return (
    <Link
      to={to}
      aria-label={label}
      className="relative inline-flex h-11 shrink-0 items-center gap-1.5 rounded-card border border-border bg-surface px-2.5 text-ink transition-colors hover:bg-muted focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
    >
      <Inbox aria-hidden="true" className="size-[17px]" />
      {pending > 0 && (
        <span
          aria-hidden="true"
          className="flex h-5 min-w-5 items-center justify-center rounded-full bg-danger px-1 text-size-12 font-bold leading-none text-on-accent"
        >
          {pending}
        </span>
      )}
    </Link>
  );
}
