import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { useClassSessionTeacherAttendance } from '@/features/attendance/hooks/useTeacherAttendance';
import { formatArrivalTime, teacherAttendanceStatus } from '@/features/attendance/lib/teacherAttendance';

function RecordSummary({ record, withName }) {
  const status = teacherAttendanceStatus(record.status);
  const arrival = formatArrivalTime(record.arrivalTime);
  return (
    <span className="flex flex-col items-start gap-0.5">
      {withName && <span className="text-size-12 text-ink-faint">{record.instructorName}</span>}
      <StatusPill tone={status.tone} dot>{status.label}</StatusPill>
      {arrival && <span className="text-size-12 tabular-nums text-ink-faint">Llegó {arrival}</span>}
    </span>
  );
}

export function TeacherAttendanceCell({ entry }) {
  const query = useClassSessionTeacherAttendance(entry.classSessionId, { enabled: !entry.canceled });
  if (entry.canceled) return <span className="text-ink-faint">—</span>;
  if (query.isLoading) return <Skeleton className="h-6 w-20" />;
  if (query.isError) return <span className="text-ink-faint">No disponible</span>;
  const records = query.data ?? [];
  if (records.length === 0) return <span className="italic text-ink-faint">Sin registrar</span>;
  return (
    <span className="flex flex-col gap-1.5">
      {records.map((record) => (
        <RecordSummary key={record.instructorId} record={record} withName={records.length > 1} />
      ))}
    </span>
  );
}
