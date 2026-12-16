import { Link } from 'react-router-dom';
import { TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';

export function StudentRegularityNotice({ notice }) {
  if (!notice) return null;
  return (
    <Notice tone="warning" role="status" className="flex flex-wrap items-center gap-x-2 gap-y-1 text-size-13">
      <TriangleAlert className="size-4 shrink-0 text-warning-ink" aria-hidden="true" />
      <span className="font-semibold">{notice.message}</span>
      {notice.attendanceTo && (
        <Link to={notice.attendanceTo} className="inline-flex min-h-11 items-center font-bold text-primary hover:underline">
          Ver asistencia
        </Link>
      )}
    </Notice>
  );
}
