import { StatusPill } from '@/components/StatusPill';
import { CELL_STATUS } from '@/features/reports/lib/statusMatrix';

export function StatusMatrixCell({ status }) {
  const cell = CELL_STATUS[status];
  if (!cell) return <span className="text-ink-faint">—</span>;
  return <StatusPill tone={cell.tone}>{cell.label}</StatusPill>;
}
