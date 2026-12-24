import { Link } from 'react-router-dom';
import { Inbox } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';
import { cn } from '@/lib/utils';
import { TOP_NAV_BUTTON, TOP_NAV_BUTTON_COMPACT } from '@/components/TopNavMenu';
import { usePendingApprovalsCount } from '@/features/workspace/hooks/usePendingApprovalsCount';

export function ApprovalsShortcut({ to, compact = false }) {
  const pending = usePendingApprovalsCount();
  const label = pending > 0 ? `Aprobaciones, ${pending} pendientes` : 'Aprobaciones';
  const pillText = compact ? `${pending}` : `${pending} pendientes`;
  return (
    <Link
      to={to}
      aria-label={label}
      title={compact && pending > 0 ? `${pending} pendientes` : undefined}
      className={cn(TOP_NAV_BUTTON, compact && TOP_NAV_BUTTON_COMPACT)}
    >
      <Inbox aria-hidden="true" className="size-4" />
      Aprobaciones
      {pending > 0 && (
        <StatusPill tone="warning" icon={null} className="px-2 py-0.5 tabular-nums">
          {pillText}
        </StatusPill>
      )}
    </Link>
  );
}
