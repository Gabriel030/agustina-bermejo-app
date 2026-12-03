import { StatusPill } from '@/components/StatusPill';
import { CLOSURE_LIST_STATUS } from '../lib/closureList';

export function ClosureStatusPill({ status }) {
  const config = CLOSURE_LIST_STATUS[status];
  return (
    <StatusPill tone={config.tone} icon={config.icon} className="text-size-12">
      {config.label}
    </StatusPill>
  );
}
