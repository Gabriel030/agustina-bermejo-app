import { Link } from 'react-router-dom';
import { StatusPill } from '@/components/StatusPill';
import { TOP_NAV_BUTTON } from '@/components/TopNavMenu';
import { usePendingApprovalsCount } from '@/features/workspace/hooks/usePendingApprovalsCount';

export function ApprovalsShortcut({ to }) {
  const pending = usePendingApprovalsCount();
  const label = pending > 0 ? `Aprobaciones, ${pending} pendientes` : 'Aprobaciones';
  return (
    <Link
      to={to}
      aria-label={label}
      className={TOP_NAV_BUTTON}
    >
      Aprobaciones
      {pending > 0 && (
        <StatusPill tone="warning" icon={null} className="px-2 py-0.5">
          {pending} pendientes
        </StatusPill>
      )}
    </Link>
  );
}
